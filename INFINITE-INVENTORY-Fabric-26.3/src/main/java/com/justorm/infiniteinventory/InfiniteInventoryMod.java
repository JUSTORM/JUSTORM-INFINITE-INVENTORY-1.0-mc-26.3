package com.justorm.infiniteinventory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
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
            var actor = context.player();
            if (payload.action() == 4) {
                // Visor público: cualquier jugador puede consultar el almacén de otro,
                // pero la respuesta es solo una copia y no expone acciones de modificación.
                try {
                    UUID target = UUID.fromString(payload.source());
                    ServerPlayer targetPlayer = actor.level().getServer().getPlayerList().getPlayer(target);
                    if (targetPlayer != null && !target.equals(actor.getUUID())) {
                        sendSnapshot(actor, target, PlayerInventoryData.get(actor.level().getServer()));
                    }
                } catch (IllegalArgumentException ignored) {
                    // UUID inválido: no se envía ningún inventario.
                }
                return;
            }

            if (payload.action() == 0) {
                try {
                    UUID target = UUID.fromString(payload.source());
                    if (target.equals(actor.getUUID())) {
                        sendSnapshot(actor, target, PlayerInventoryData.get(actor.level().getServer()));
                    }
                } catch (IllegalArgumentException ignored) {
                    // Solicitud inválida: no se abre ningún inventario.
                }
                return;
            }

            PlayerInventoryData data = PlayerInventoryData.get(actor.level().getServer());
            if (!payload.source().equals(actor.getUUID().toString())) return;

            boolean success = false;
            if (payload.action() == 1) {
                success = transferVanillaToInfinite(actor, data, payload.slot());
            } else if (payload.action() == 2) {
                success = transferInfiniteToVanilla(actor, data, payload.slot());
            } else if (payload.action() == 3) {
                // Depositar la mochila completa en una sola solicitud y enviar un único snapshot.
                int inventorySize = Math.min(36, actor.getInventory().getContainerSize());
                for (int slot = 0; slot < inventorySize; slot++) {
                    if (transferVanillaToInfinite(actor, data, slot)) success = true;
                }
            }
            if (success) sendSnapshot(actor, actor.getUUID(), data);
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

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                PlayerInventoryData.get(server).ensurePlayer(handler.player.getUUID()));
    }

    private static void sendSnapshot(ServerPlayer recipient, UUID target, PlayerInventoryData data) {
        ServerPlayer targetPlayer = recipient.level().getServer().getPlayerList().getPlayer(target);
        String name = targetPlayer == null ? target.toString() : targetPlayer.getName().getString();
        ServerPlayNetworking.send(recipient, new InventorySnapshotPayload(
                target.toString(), name, data.getContents(target), false));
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