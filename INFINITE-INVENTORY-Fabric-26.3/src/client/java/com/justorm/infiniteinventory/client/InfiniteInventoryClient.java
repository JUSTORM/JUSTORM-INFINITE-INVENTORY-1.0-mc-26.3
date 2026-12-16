package com.justorm.infiniteinventory.client;

import com.justorm.infiniteinventory.InventoryActionPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTabs;

public final class InfiniteInventoryClient implements ClientModInitializer {
    private static int currentPage = 0;

    @Override
    public void onInitializeClient() {
        // Register the inventory button first, independently from optional client features.
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof InfiniteInventoryContainerScreen) {
                addPageButtons(client, screen, scaledWidth, scaledHeight);
                return;
            }

            if (isCreativeInventory(screen)) {
                if (screen instanceof FabricCreativeModeInventoryScreen fabricCreative
                        && fabricCreative.getSelectedTab()
                        == BuiltInRegistries.CREATIVE_MODE_TAB.getValue(CreativeModeTabs.INVENTORY)) {
                    int left = (scaledWidth - 195) / 2;
                    int top = (scaledHeight - 136) / 2;
                    // En la pestaña del cofre: justo encima del botón rojo de eliminar.
                    addOpenButton(client, screen, left + 164, top + 72);
                }
                return;
            }

            if (isPlayerInventory(screen)) {
                int left = (scaledWidth - 176) / 2;
                int top = (scaledHeight - 166) / 2;
                // Supervivencia: justo encima de la ranura del escudo/mano secundaria.
                addOpenButton(client, screen, left + 76, top + 40);
                return;
            }

            if (screen instanceof ContainerScreen containerScreen
                    && "INFINITE INVENTORY".equals(containerScreen.getTitle().getString())
                    && client.player != null) {
                client.gui.setScreen(new InfiniteInventoryContainerScreen(
                        containerScreen.getMenu(), client.player.getInventory(), containerScreen.getTitle()));
            }
        });

        RedLaserKeybind.register();
        ContainerSearchOverlay.register();
    }

    private static boolean isCreativeInventory(Screen screen) {
        for (Class<?> type = screen.getClass(); type != null; type = type.getSuperclass()) {
            if (type == CreativeModeInventoryScreen.class
                    || type.getSimpleName().equals("CreativeModeInventoryScreen")) {
                return true;
            }
        }
        return false;
    }

    private static boolean isPlayerInventory(Screen screen) {
        for (Class<?> type = screen.getClass(); type != null; type = type.getSuperclass()) {
            if (type == InventoryScreen.class || type.getSimpleName().equals("InventoryScreen")) {
                return true;
            }
        }
        return false;
    }

    private static void addOpenButton(Minecraft client, Screen parent, int x, int y) {
        Button infinity = Button.builder(Component.literal("∞"), button -> {
                    if (client.player == null) return;
                    currentPage = 0;
                    String id = client.player.getUUID().toString();
                    ClientPlayNetworking.send(new InventoryActionPayload(0, id, id, 0, 0));
                })
                .bounds(x, y, 20, 20)
                .build();
        Screens.getWidgets(parent).add(infinity);
    }

    private static void addPageButtons(Minecraft client, Screen screen, int width, int height) {
        int left = (width - 176) / 2;
        int top = (height - 252) / 2;

        Button previous = Button.builder(Component.literal("‹"), button -> {
                    if (client.player == null || currentPage <= 0) return;
                    currentPage--;
                    String id = client.player.getUUID().toString();
                    ClientPlayNetworking.send(new InventoryActionPayload(5, id, id, currentPage, 0));
                })
                .bounds(left + 8, top + 24, 18, 18)
                .build();
        previous.active = currentPage > 0;

        Button next = Button.builder(Component.literal("›"), button -> {
                    if (client.player == null || currentPage >= 1851) return;
                    currentPage++;
                    String id = client.player.getUUID().toString();
                    ClientPlayNetworking.send(new InventoryActionPayload(5, id, id, currentPage, 0));
                })
                .bounds(left + 150, top + 24, 18, 18)
                .build();

        Screens.getWidgets(screen).add(previous);
        Screens.getWidgets(screen).add(next);
    }
}
