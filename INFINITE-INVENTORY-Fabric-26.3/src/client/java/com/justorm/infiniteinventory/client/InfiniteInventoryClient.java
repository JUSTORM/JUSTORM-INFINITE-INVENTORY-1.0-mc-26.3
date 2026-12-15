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
            if (screen instanceof InfiniteInventoryScreen) {
                return;
            }

            if (screen instanceof InventoryScreen) {
                int left = (scaledWidth - 176) / 2;
                int top = (scaledHeight - 166) / 2;
                addOpenButton(client, screen, left + 68, top + 40);
                return;
            }

            if (screen instanceof CreativeModeInventoryScreen creativeScreen
                    && creativeScreen instanceof FabricCreativeModeInventoryScreen fabricCreative
                    && fabricCreative.getSelectedTab() == BuiltInRegistries.CREATIVE_MODE_TAB.getValue(CreativeModeTabs.INVENTORY)) {
                int left = (scaledWidth - 195) / 2;
                int top = (scaledHeight - 136) / 2;
                addOpenButton(client, screen, left + 164, top + 88);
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

}
