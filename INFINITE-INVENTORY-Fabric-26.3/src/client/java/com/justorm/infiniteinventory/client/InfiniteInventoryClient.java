package com.justorm.infiniteinventory.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTabs;

public final class InfiniteInventoryClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof InfiniteInventoryScreen infiniteScreen) {
                addInfiniteInventoryWidgets(client, infiniteScreen);
                return;
            }

            if (screen instanceof InventoryScreen) {
                // Supervivencia: encima de la ranura de la mano secundaria (escudo).
                int left = (scaledWidth - 176) / 2;
                int top = (scaledHeight - 166) / 2;
                addOpenButton(client, screen, left + 68, top + 40);
                return;
            }

            if (screen instanceof CreativeModeInventoryScreen creativeScreen
                    && creativeScreen instanceof FabricCreativeModeInventoryScreen fabricCreative
                    && fabricCreative.getSelectedTab() == BuiltInRegistries.CREATIVE_MODE_TAB.getValue(CreativeModeTabs.INVENTORY)) {
                // Pestaña del inventario: encima de la zona de borrar objetos.
                int left = (scaledWidth - 195) / 2;
                int top = (scaledHeight - 136) / 2;
                addOpenButton(client, screen, left + 164, top + 88);
            }
        });
    }

    private static void addOpenButton(Minecraft client, Screen parent, int x, int y) {
        Button infinity = Button.builder(Component.literal("∞"),
                        button -> client.setScreen(() -> new InfiniteInventoryScreen(parent, 0)))
                .bounds(x, y, 20, 20)
                .build();
        Screens.getWidgets(parent).add(infinity);
    }

    private static void addInfiniteInventoryWidgets(Minecraft client, InfiniteInventoryScreen screen) {
        int slotSize = 18;
        int gap = 2;
        int columns = 9;
        int rows = 6;
        int gridWidth = columns * slotSize + (columns - 1) * gap;
        int startX = (screen.width - gridWidth) / 2;
        int startY = (screen.height - (rows * slotSize + (rows - 1) * gap)) / 2;

        // 45 espacios principales y 9 espacios de barra inferior.
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < columns; column++) {
                int x = startX + column * (slotSize + gap);
                int y = startY + row * (slotSize + gap);
                Button slot = Button.builder(Component.literal(" "), button -> {})
                        .bounds(x, y, slotSize, slotSize)
                        .build();
                Screens.getWidgets(screen).add(slot);
            }
        }

        Button previous = Button.builder(Component.literal("‹"),
                        button -> client.setScreen(() -> new InfiniteInventoryScreen(screen.getParent(), Math.max(0, screen.getPage() - 1))))
                .bounds(startX, startY + rows * (slotSize + gap) + 8, 24, 20)
                .build();
        Button next = Button.builder(Component.literal("›"),
                        button -> client.setScreen(() -> new InfiniteInventoryScreen(screen.getParent(), screen.getPage() + 1)))
                .bounds(startX + gridWidth - 24, startY + rows * (slotSize + gap) + 8, 24, 20)
                .build();
        Screens.getWidgets(screen).add(previous);
        Screens.getWidgets(screen).add(next);
    }
}
