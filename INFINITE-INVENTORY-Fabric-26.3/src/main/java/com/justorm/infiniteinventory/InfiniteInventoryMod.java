package com.justorm.infiniteinventory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public final class InfiniteInventoryMod implements ModInitializer {
    public static final String MOD_ID = "infinite_inventory";

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(InventoryActionPayload.TYPE, InventoryActionPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(InventorySnapshotPayload.TYPE, InventorySnapshotPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(InventoryActionPayload.TYPE, (payload, context) -> {
            ServerPlayer actor = context.player();
            boolean success = false;
            UUID source;
            UUID destination;
            try {
                source = UUID.fromString(payload.source());
                destination = UUID.fromString(payload.destination());
            } catch (IllegalArgumentException ignored) {
                actor.sendSystemMessage(Component.literal("INFINITE INVENTORY: solicitud inválida."));
                return;
            }

            PlayerInventoryData data = PlayerInventoryData.get(actor.level().getServer());
            switch (payload.action()) {
                case 0 -> {
                    if (InventoryAuthority.canOpen(actor, source)) {
                        sendSnapshot(actor, source, data);
                        return;
                    }
                }
                case 1 -> {
                    if (source.equals(actor.getUUID())) {
                        success = transferVanillaToInfinite(actor, data, payload.slot());
                    } else {
                        success = InventoryAuthority.hostStealTo(actor, source, destination,
                                payload.slot(), payload.amount());
                    }
                }
                case 2 -> {
                    if (source.equals(actor.getUUID())) {
                        success = transferInfiniteToVanilla(actor, data, payload.slot());
                    } else {
                        success = InventoryAuthority.hostDuplicate(actor, source, destination, payload.slot());
                    }
                }
                default -> { }
            }

            if (success) {
                sendSnapshot(actor, source, data);
                if (!destination.equals(source) && actor.level().getServer().getPlayerList().getPlayer(destination) != null) {
                    sendSnapshot(actor, destination, data);
                }
                if (!source.equals(actor.getUUID())) {
                    sendSnapshot(actor, actor.getUUID(), data);
                }
            }
            actor.sendSystemMessage(Component.literal(success
                    ? "INFINITE INVENTORY: inventario actualizado."
                    : "INFINITE INVENTORY: acción no permitida o ranura inválida."));
        });

        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (!(entity instanceof ServerPlayer player)) return;
            PlayerInventoryData data = PlayerInventoryData.get(player.level().getServer());
            var contents = data.getContents(player.getUUID());
            for (int slot = 0; slot < contents.size(); slot++) {
                ItemStack stack = contents.get(slot);
                if (stack.isEmpty()) continue;
                ItemEntity dropped = new ItemEntity(player.level(), player.getX(),
                        player.getY() + 0.5, player.getZ(), stack.copy());
                dropped.setTarget(player.getUUID());
                dropped.setUnlimitedLifetime();
                dropped.setCustomName(Component.literal("ii_recovery:"
                        + player.getUUID() + ":" + slot));
                dropped.setCustomNameVisible(false);
                player.level().addFreshEntity(dropped);
            }
            data.clearForDeath(player.getUUID());
        });

        ServerPlayerEvents.JOIN.register((handler, sender, server) ->
                PlayerInventoryData.get(server).ensurePlayer(handler.getUUID()));
    }

    private static void sendSnapshot(ServerPlayer recipient, UUID target, PlayerInventoryData data) {
        ServerPlayer targetPlayer = recipient.level().getServer().getPlayerList().getPlayer(target);
        String name = targetPlayer == null ? target.toString() : targetPlayer.getName().getString();
        ServerPlayNetworking.send(recipient, new InventorySnapshotPayload(
                target.toString(), name, data.getContents(target), InventoryAuthority.isHost(recipient)));
    }

    private static boolean transferVanillaToInfinite(ServerPlayer player, PlayerInventoryData data, int slot) {
        if (slot < 0 || slot >= player.getInventory().getContainerSize()) return false;
        ItemStack source = player.getInventory().getItem(slot);
        if (source.isEmpty()) return false;
        ItemStack moved = source.copy();
        player.getInventory().setItem(slot, ItemStack.EMPTY);
        ItemStack remainder = data.insert(player.getUUID(), moved);
        if (!remainder.isEmpty()) player.getInventory().add(remainder);
        return true;
    }

    private static boolean transferInfiniteToVanilla(ServerPlayer player, PlayerInventoryData data, int slot) {
        ItemStack moved = data.take(player.getUUID(), slot, 64);
        if (moved.isEmpty()) return false;
        ItemStack remainder = moved.copy();
        if (player.getInventory().add(remainder)) {
            return true;
        }
        data.insert(player.getUUID(), remainder);
        return false;
    }
}
