package com.justorm.infiniteinventory.mixin;

import com.justorm.infiniteinventory.PlayerInventoryData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * Solo intercepta los objetos marcados por INFINITE INVENTORY al morir.
 * Los objetos normales del mundo conservan la recogida vanilla.
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityRecoveryMixin {
    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void infiniteInventory$restoreOriginalSlot(Player player, CallbackInfo callback) {
        ItemEntity itemEntity = (ItemEntity) (Object) this;
        Component customName = itemEntity.getCustomName();
        if (customName == null) return;

        String markerText = customName.getString();
        if (!markerText.startsWith("ii_recovery:")) return;

        String[] marker = markerText.split(":");
        if (marker.length != 3) return;

        final UUID owner;
        final int originalSlot;
        try {
            owner = UUID.fromString(marker[1]);
            originalSlot = Integer.parseInt(marker[2]);
        } catch (IllegalArgumentException ignored) {
            return;
        }

        // Los objetos de recuperación pertenecen a su dueño y no se pueden recoger por otros.
        if (!(player instanceof ServerPlayer serverPlayer)
                || !owner.equals(serverPlayer.getUUID())) {
            callback.cancel();
            return;
        }

        ItemStack stack = itemEntity.getItem();
        if (stack.isEmpty()) {
            itemEntity.discard();
            callback.cancel();
            return;
        }

        PlayerInventoryData.get(serverPlayer.level().getServer())
                .restoreRecovered(owner, originalSlot, stack.copy());
        itemEntity.discard();
        callback.cancel();
    }
}
