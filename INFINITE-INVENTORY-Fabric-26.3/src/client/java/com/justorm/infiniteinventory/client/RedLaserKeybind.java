package com.justorm.infiniteinventory.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * First client-side step of the Red Laser feature.
 * Print Screen toggles targeting mode. Actual targeting, hitboxes and firing
 * are intentionally handled in later server-authoritative steps.
 */
public final class RedLaserKeybind {
    private static final KeyMapping TOGGLE_TARGETING = KeyBindingHelper.registerKeyBinding(
            new KeyMapping(
                    "key.infinite_inventory.red_laser",
                    InputConstants.Type.KEYSYM,
                    GLFW.GLFW_KEY_PRINT,
                    "key.categories.infinite_inventory"
            )
    );

    private static boolean targeting;

    private RedLaserKeybind() {
    }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(RedLaserKeybind::onClientTick);
    }

    private static void onClientTick(Minecraft client) {
        while (TOGGLE_TARGETING.consumeClick()) {
            targeting = !targeting;
            if (client.player != null) {
                client.player.displayClientMessage(
                        Component.literal(targeting
                                ? "Rayo Rojo: modo de selección activado"
                                : "Rayo Rojo: modo de selección desactivado"),
                        true
                );
            }
        }
    }

    public static boolean isTargeting() {
        return targeting;
    }
}
