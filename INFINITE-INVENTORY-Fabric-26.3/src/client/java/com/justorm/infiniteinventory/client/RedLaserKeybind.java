package com.justorm.infiniteinventory.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;

/**
 * Cosmetic, client-only red-energy style animation.
 * It creates particles around the local player only: no targeting, damage,
 * inventory changes, projectiles, or interaction with other players.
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
    private static boolean effectEnabled;

    private RedLaserKeybind() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(RedLaserKeybind::onClientTick);
    }

    private static void onClientTick(Minecraft client) {
        while (PLAY_EFFECT.consumeClick()) {
            effectEnabled = !effectEnabled;
            animationTick = 0;
        }

        if (animationTick < 0 || client.player == null || client.level == null) {
            return;
        }

        // Three visual phases: charge, recoil-like pulse, then energy flare.
        final int phase = animationTick < 6 ? 0 : animationTick < 12 ? 1 : 2;
        final double radius = phase == 0 ? 0.35 : phase == 1 ? 0.72 : 1.05;
        final double height = client.player.getY() + 1.0;
        final double centerX = client.player.getX();
        final double centerZ = client.player.getZ();

        // A decorative ring around the local player, never aimed at an entity.
        for (int i = 0; i < 8; i++) {
            double angle = (animationTick * 0.42) + (Math.PI * 2.0 * i / 8.0);
            double x = centerX + Math.cos(angle) * radius;
            double z = centerZ + Math.sin(angle) * radius;
            double y = height + Math.sin(angle * 2.0) * 0.18;

            client.level.addParticle(ParticleTypes.FLAME, x, y, z,
                    Math.cos(angle) * 0.015, 0.025, Math.sin(angle) * 0.015);

            if (phase == 2) {
                client.level.addParticle(ParticleTypes.END_ROD, x, y + 0.18, z,
                        0.0, 0.035, 0.0);
            }
        }

        animationTick++;
        if (animationTick >= 18) {
            animationTick = -1;
        }
    }

    public static boolean isEffectEnabled() {
        return effectEnabled;
    }
}
