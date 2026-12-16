package com.justorm.infiniteinventory.mixin;

import com.justorm.infiniteinventory.client.RedLaserKeybind;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cosmetic-only arm pose for the player avatar during the visual effect.
 * It changes the rendered model only and has no gameplay effect.
 */
@Mixin(PlayerModel.class)
public abstract class PlayerModelArmAnimationMixin {
    @Inject(
            method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V",
            at = @At("TAIL")
    )
    private void infiniteInventory$poseArms(AvatarRenderState state, CallbackInfo callback) {
        float progress = RedLaserKeybind.getArmAnimationProgress();
        if (progress <= 0.0F) return;

        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;

        if (RedLaserKeybind.isArmCharging()) {
            float pullBack = 0.85F * progress;
            model.rightArm().xRot -= pullBack;
            model.leftArm().xRot -= pullBack;
            model.rightArm().zRot += 0.18F * progress;
            model.leftArm().zRot -= 0.18F * progress;
        } else if (RedLaserKeybind.isBeamReleasing()) {
            model.rightArm().xRot -= 1.05F;
            model.leftArm().xRot -= 1.05F;
            model.rightArm().zRot *= 0.45F;
            model.leftArm().zRot *= 0.45F;
        } else {
            float recovery = progress;
            model.rightArm().xRot -= 0.12F * recovery;
            model.leftArm().xRot -= 0.12F * recovery;
        }
    }
}
