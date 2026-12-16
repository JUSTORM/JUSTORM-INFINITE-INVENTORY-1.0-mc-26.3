package com.justorm.infiniteinventory.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * Client-only visual effect. The beam is made only of particles:
 * it does not target entities, deal damage, launch projectiles, or change blocks.
 */
public final class RedLaserKeybind {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("infinite_inventory", "main")
    );

    private static final KeyMapping PLAY_EFFECT = KeyMappingHelper.registerKeyMapping(
            new KeyMapping(
                    "key.infinite_inventory.red_laser",
                    InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_PRINTSCREEN,
                    CATEGORY
            )
    );

    private static int animationTick = -1;

    private RedLaserKeybind() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(RedLaserKeybind::onClientTick);
    }

    /**
     * Progress used by the client player-model mixin to pose both arms.
     * Returns 0 outside the short charge-and-release animation.
     */
    public static float getArmAnimationProgress() {
        if (animationTick < 0) return 0.0F;
        if (animationTick < 10) return (animationTick + 1) / 10.0F;
        if (animationTick < 16) return 1.0F;
        return Math.max(0.0F, (24.0F - animationTick) / 8.0F);
    }

    public static boolean isArmCharging() {
        return animationTick >= 0 && animationTick < 10;
    }

    public static boolean isBeamReleasing() {
        return animationTick >= 10 && animationTick < 16;
    }

    private static void onClientTick(Minecraft client) {
        while (PLAY_EFFECT.consumeClick()) {
            animationTick = 0;
        }

        if (animationTick < 0 || client.player == null || client.level == null) {
            return;
        }

        Vec3 origin = client.player.getEyePosition();
        Vec3 look = client.player.getLookAngle();

        if (animationTick < 10) {
            double radius = 0.25 + animationTick * 0.045;
            for (int i = 0; i < 12; i++) {
                double angle = (animationTick * 0.32) + (Math.PI * 2.0 * i / 12.0);
                double x = client.player.getX() + Math.cos(angle) * radius;
                double z = client.player.getZ() + Math.sin(angle) * radius;
                double y = client.player.getY() + 1.05 + Math.sin(angle * 2.0) * 0.12;
                client.level.addParticle(ParticleTypes.FLAME, x, y, z,
                        Math.cos(angle) * 0.012, 0.018, Math.sin(angle) * 0.012);
                client.level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0, 0.025, 0.0);
            }
        } else {
            // Decorative beam particles only: no collision, targeting, damage, or block edits.
            for (int i = 1; i <= 18; i++) {
                double distance = i * 0.42;
                Vec3 point = origin.add(look.scale(distance));
                double spread = 0.025 + (i % 3) * 0.012;
                client.level.addParticle(ParticleTypes.FLAME,
                        point.x, point.y, point.z,
                        (Math.random() - 0.5) * spread, (Math.random() - 0.5) * spread,
                        (Math.random() - 0.5) * spread);
                client.level.addParticle(ParticleTypes.END_ROD,
                        point.x, point.y, point.z, 0.0, 0.008, 0.0);
            }
        }

        animationTick++;
        if (animationTick >= 24) {
            animationTick = -1;
        }
    }
}
