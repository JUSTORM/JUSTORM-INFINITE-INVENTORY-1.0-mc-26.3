package com.justorm.infiniteinventory.client;

import com.justorm.infiniteinventory.InventoryActionPayload;
import com.justorm.infiniteinventory.InventorySnapshotPayload;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;

public final class InfiniteInventoryClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        RedLaserKeybind.register();
        ClientPlayNetworking.registerGlobalReceiver(InventorySnapshotPayload.TYPE, (payload, context) -> {
            Minecraft client = context.client();
            Screen current = client.gui.screen();
            Screen parent = current instanceof InfiniteInventoryScreen previous
                    ? previous.getParent() : current;
            int page = current instanceof InfiniteInventoryScreen previous
                    ? previous.getPage() : 0;
            client.gui.setScreen(new InfiniteInventoryScreen(
                    parent, payload.target(), payload.name(), payload.stacks(), payload.host(), page));
        });

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof InfiniteInventoryScreen infiniteScreen) {
                addInfiniteInventoryWidgets(client, infiniteScreen);
                return;
            }

            if (screen instanceof InventoryScreen) {
                int left = (scaledWidth - 176) / 2;
                int top = (scaledHeight - 166) / 2;
                addOpenButton(client, screen, left + 68, top + 40);
                addViewerButton(client, screen, left + 154, top + 4);
                return;
            }

            if (screen instanceof CreativeModeInventoryScreen creativeScreen
                    && creativeScreen instanceof FabricCreativeModeInventoryScreen fabricCreative
                    && fabricCreative.getSelectedTab() == BuiltInRegistries.CREATIVE_MODE_TAB.getValue(CreativeModeTabs.INVENTORY)) {
                int left = (scaledWidth - 195) / 2;
                int top = (scaledHeight - 136) / 2;
                addOpenButton(client, screen, left + 164, top + 88);
                addViewerButton(client, screen, left + 171, top + 4);
            }
        });
    }

    private static void addOpenButton(Minecraft client, Screen parent, int x, int y) {
        Button infinity = Button.builder(Component.literal("∞"), button -> {
                    if (client.player == null) return;
                    String id = client.player.getUUID().toString();
                    ClientPlayNetworking.send(new InventoryActionPayload(0, id, id, -1, 0));
                })
                .bounds(x, y, 20, 20)
                .build();
        Screens.getWidgets(parent).add(infinity);
    }

    private static void addViewerButton(Minecraft client, Screen parent, int x, int y) {
        Button viewer = Button.builder(Component.literal("V"), button ->
                        client.gui.setScreen(new PlayerInventoryListScreen(parent)))
                .bounds(x, y, 20, 20)
                .build();
        Screens.getWidgets(parent).add(viewer);
    }

    private static void addInfiniteInventoryWidgets(Minecraft client, InfiniteInventoryScreen screen) {
        int startX = Math.max(8, (screen.width - 9 * 42) / 2);
        int startY = 34;

        // Host: botones dinámicos para abrir el inventario privado de cada jugador conectado.
        if (screen.isHost() && client.level != null) {
            int playerX = startX;
            int playerY = 8;
            for (var player : client.level.players()) {
                if (client.player != null && player.getUUID().equals(client.player.getUUID())) continue;
                String id = player.getUUID().toString();
                Button openPlayer = Button.builder(Component.literal(player.getName().getString()),
                                button -> screen.requestPlayer(id))
                        .bounds(playerX, playerY, 82, 18)
                        .build();
                Screens.getWidgets(screen).add(openPlayer);
                playerX += 84;
                if (playerX + 82 > screen.width) {
                    playerX = startX;
                    playerY += 20;
                }
            }
            startY = Math.max(34, playerY + 22);
        }

        if (!screen.isOwnInventory() && !screen.isHost()) {
            Button readOnly = Button.builder(Component.literal("SOLO LECTURA"), button -> {})
                    .bounds(startX, 8, 112, 18)
                    .build();
            readOnly.active = false;
            Screens.getWidgets(screen).add(readOnly);
        }

        int cellWidth = 42;
        int cellHeight = 22;
        for (int slot = 0; slot < 54; slot++) {
            int row = slot / 9;
            int column = slot % 9;
            int x = startX + column * cellWidth;
            int y = startY + row * cellHeight;
            int absoluteSlot = screen.getAbsoluteSlot(slot);
            ItemStack stack = absoluteSlot < screen.getStacks().size() ? screen.getStacks().get(absoluteSlot) : ItemStack.EMPTY;
            String label = stack.isEmpty() ? "—" : stack.getHoverName().getString();
            if (label.length() > 5) label = label.substring(0, 5);
            if (!stack.isEmpty()) label += " " + stack.getCount();

            if (screen.isOwnInventory()) {
                final int index = absoluteSlot;
                Button take = Button.builder(Component.literal(label), button -> screen.withdraw(index))
                        .bounds(x, y, 40, 20).build();
                Screens.getWidgets(screen).add(take);
            } else if (screen.isHost()) {
                final int index = absoluteSlot;
                Button steal = Button.builder(Component.literal("R " + label),
                                button -> screen.sendHostAction(1, index))
                        .bounds(x, y, 20, 20).build();
                Button duplicate = Button.builder(Component.literal("C"),
                                button -> screen.sendHostAction(2, index))
                        .bounds(x + 21, y, 19, 20).build();
                Screens.getWidgets(screen).add(steal);
                Screens.getWidgets(screen).add(duplicate);
            } else {
                Button locked = Button.builder(Component.literal(label), button -> {})
                        .bounds(x, y, 40, 20).build();
                locked.active = false;
                Screens.getWidgets(screen).add(locked);
            }
        }

        int navigationY = startY + 6 * cellHeight + 6;
        Button previousPage = Button.builder(Component.literal("‹"),
                        button -> client.gui.setScreen(new InfiniteInventoryScreen(
                                screen.getParent(), screen.getTargetId(), screen.getTargetName(),
                                screen.getStacks(), screen.isHost(), Math.max(0, screen.getPage() - 1))))
                .bounds(startX + 130, navigationY, 24, 20).build();
        Button nextPage = Button.builder(Component.literal("›"),
                        button -> client.gui.setScreen(new InfiniteInventoryScreen(
                                screen.getParent(), screen.getTargetId(), screen.getTitle().getString(),
                                screen.getStacks(), screen.isHost(), screen.getPage() + 1)))
                .bounds(startX + 158, navigationY, 24, 20).build();
        Screens.getWidgets(screen).add(previousPage);
        Screens.getWidgets(screen).add(nextPage);

        if (screen.isOwnInventory()) {
            int bottom = startY + 6 * cellHeight + 6;
            Button depositAll = Button.builder(Component.literal("Guardar inventario"),
                            button -> screen.depositAll())
                    .bounds(startX, bottom, 128, 20).build();
            Screens.getWidgets(screen).add(depositAll);
        } else if (screen.isHost()) {
            Button destination = Button.builder(Component.literal("Cambiar destino"),
                            button -> {
                                screen.cycleDestination();
                                client.gui.setScreen(new InfiniteInventoryScreen(
                                        screen.getParent(), screen.getTargetId(), screen.getTitle().getString(),
                                        screen.getStacks(), true, screen.getPage()));
                            })
                    .bounds(startX, startY + 6 * cellHeight + 6, 120, 20).build();
            Screens.getWidgets(screen).add(destination);
        }
    }
}
