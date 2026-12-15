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

@Mixin(ItemEntity.class)
public abstract class ItemEntityRecoveryMixin {
    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void infiniteInventory$restoreOriginalSlot(Player player, CallbackInfo callback) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;

        ItemEntity itemEntity = (ItemEntity) (Object) this;
        Component customName = itemEntity.getCustomName();
        if (customName == null) return;

        String[] marker = customName.getString().split(":");
        if (marker.length != 3 || !marker[0].equals("ii_recovery")) return;

        try {
            UUID owner = UUID.fromString(marker[1]);
            int originalSlot = Integer.parseInt(marker[2]);
            if (!owner.equals(serverPlayer.getUUID())) return;

            ItemStack stack = itemEntity.getItem();
            if (stack.isEmpty()) return;

            PlayerInventoryData.get(serverPlayer.level().getServer())
                    .restoreRecovered(owner, originalSlot, stack.copy());
            itemEntity.discard();
            callback.cancel();
            return;
        } catch (IllegalArgumentException ignored) {
            // Un marcador dañado se deja al comportamiento normal de Minecraft.
        }

        // Recogida automática permanente: los objetos recogidos van al almacenamiento infinito.
        ItemStack pickedUp = itemEntity.getItem();
        if (pickedUp.isEmpty()) return;
        PlayerInventoryData data = PlayerInventoryData.get(serverPlayer.level().getServer());
        data.insert(serverPlayer.getUUID(), pickedUp.copy());
        itemEntity.discard();
        callback.cancel();
    }
}
