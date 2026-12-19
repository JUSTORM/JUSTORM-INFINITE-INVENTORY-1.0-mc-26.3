package com.justorm.infiniteinventory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;

import java.util.UUID;

public final class InfiniteInventoryMod implements ModInitializer {
    public static final String MOD_ID = "infinite_inventory";
    private static final int PAGE_SIZE = 54;
    private static final int MAX_PAGE = 1851;

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(InventoryActionPayload.TYPE, InventoryActionPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(InventoryActionPayload.TYPE, (payload, context) -> {
            ServerPlayer actor = context.player();
            if (!payload.source().equals(actor.getUUID().toString())) return;

            if (payload.action() == 0 || payload.action() == 5) {
                int page = payload.action() == 0 ? 0 : payload.slot();
                if (page < 0 || page > MAX_PAGE) return;
                PlayerInventoryData data = PlayerInventoryData.get(actor.level().getServer());
                data.ensurePlayer(actor.getUUID());
                openStorage(actor, data, page);
                return;
            }

            PlayerInventoryData data = PlayerInventoryData.get(actor.level().getServer());
            if (payload.action() == 1) {
                transferVanillaToInfinite(actor, data, payload.slot());
            } else if (payload.action() == 2) {
                transferInfiniteToVanilla(actor, data, payload.slot());
            } else if (payload.action() == 3) {
                int inventorySize = Math.min(36, actor.getInventory().getContainerSize());
                for (int slot = 0; slot < inventorySize; slot++) {
                    transferVanillaToInfinite(actor, data, slot);
                }
            }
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

    private static void openStorage(ServerPlayer player, PlayerInventoryData data, int page) {
        PersistentPageContainer storage = new PersistentPageContainer(data, player.getUUID(), page);
        player.openMenu(new SimpleMenuProvider(
                (containerId, inventory, openingPlayer) ->
                        ChestMenu.sixRows(containerId, inventory, storage),
                Component.literal("INFINITE INVENTORY")
        ));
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
        if (player.getInventory().add(remainder)) return true;
        data.insert(player.getUUID(), remainder);
        return false;
    }

    /**
     * A 54-slot window into the player's SavedData inventory.
     * Every vanilla slot operation is immediately persisted, including shift-clicks.
     */
    private static final class PersistentPageContainer extends SimpleContainer {
        private final PlayerInventoryData data;
        private final UUID owner;
        private final int firstSlot;
        private boolean loading = true;

        private PersistentPageContainer(PlayerInventoryData data, UUID owner, int page) {
            super(PAGE_SIZE);
            this.data = data;
            this.owner = owner;
            this.firstSlot = page * PAGE_SIZE;
            for (int i = 0; i < PAGE_SIZE; i++) {
                super.setItem(i, data.getStack(owner, firstSlot + i));
            }
            loading = false;
        }

        @Override
        public void setChanged() {
            super.setChanged();
            if (loading) return;
            for (int i = 0; i < PAGE_SIZE; i++) {
                data.setStack(owner, firstSlot + i, getItem(i));
            }
        }
    }
}
