package com.justorm.infiniteinventory.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/**
 * Client-side key toggle for the Red Laser feature.
 * This only tracks the selected mode; it does not target or affect other players.
 */
public final class RedLaserKeybind {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("infinite_inventory", "main")
    );

    private static final KeyMapping TOGGLE_TARGETING = KeyMappingHelper.registerKeyMapping(
            new KeyMapping(
                    "key.infinite_inventory.red_laser",
                    InputConstants.Type.KEYBOARD,
                    InputConstants.KEY_PRINTSCREEN,
                    CATEGORY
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
        }
    }

    public static boolean isTargeting() {
        return targeting;
    }
}
