package com.justorm.infiniteinventory.mixin;

import com.justorm.infiniteinventory.client.RedLaserKeybind;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds a short cosmetic arm pose to the local player animation.
 * This only changes the rendered model and has no gameplay effect.
 */
@Mixin(PlayerModel.class)
public abstract class PlayerModelArmAnimationMixin {
    @Inject(method = "setupAnim", at = @At("TAIL"))
    private void infiniteInventory$poseArms(LivingEntity entity, CallbackInfo callback) {
        if (!(entity instanceof AbstractClientPlayer)) return;

        float progress = RedLaserKeybind.getArmAnimationProgress();
        if (progress <= 0.0F) return;

        PlayerModel model = (PlayerModel) (Object) this;

        if (RedLaserKeybind.isArmCharging()) {
            // Pull both arms back while the energy gathers.
            float pullBack = 0.85F * progress;
            model.rightArm.xRot -= pullBack;
            model.leftArm.xRot -= pullBack;
            model.rightArm.zRot += 0.18F * progress;
            model.leftArm.zRot -= 0.18F * progress;
        } else if (RedLaserKeybind.isBeamReleasing()) {
            // Brief forward extension at the visual release, with no hit detection.
            model.rightArm.xRot -= 1.05F;
            model.leftArm.xRot -= 1.05F;
            model.rightArm.zRot *= 0.45F;
            model.leftArm.zRot *= 0.45F;
        } else {
            // Smoothly return toward the normal pose after the beam effect.
            float recovery = progress;
            model.rightArm.xRot -= 0.12F * recovery;
            model.leftArm.xRot -= 0.12F * recovery;
        }
    }
}
