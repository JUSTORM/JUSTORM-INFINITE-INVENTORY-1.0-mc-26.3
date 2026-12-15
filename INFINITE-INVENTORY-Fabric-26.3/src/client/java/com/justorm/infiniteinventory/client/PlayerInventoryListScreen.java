package com.justorm.infiniteinventory.client;

import com.justorm.infiniteinventory.InventoryActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Lista de jugadores conectados para abrir sus almacenes en modo de solo lectura. */
public final class PlayerInventoryListScreen extends Screen {
    private final Screen parent;

    public PlayerInventoryListScreen(Screen parent) {
        super(Component.literal("VISOR DE INVENTARIOS"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        Minecraft client = Minecraft.getInstance();
        int buttonWidth = 150;
        int buttonHeight = 20;
        int gap = 8;
        int columns = 2;
        int startX = (this.width - (columns * buttonWidth + gap)) / 2;
        int startY = 38;
        int index = 0;

        if (client.level != null && client.player != null) {
            for (var player : client.level.players()) {
                if (player.getUUID().equals(client.player.getUUID())) continue;

                String targetId = player.getUUID().toString();
                String targetName = player.getName().getString();
                int column = index % columns;
                int row = index / columns;
                int x = startX + column * (buttonWidth + gap);
                int y = startY + row * (buttonHeight + 5);

                this.addRenderableWidget(Button.builder(Component.literal(targetName), button ->
                                ClientPlayNetworking.send(new InventoryActionPayload(
                                        4, targetId, targetId, -1, 0)))
                        .bounds(x, y, buttonWidth, buttonHeight)
                        .build());
                index++;
            }
        }

        if (index == 0) {
            this.addRenderableWidget(Button.builder(Component.literal("No hay otros jugadores conectados"), button -> {})
                    .bounds((this.width - 220) / 2, startY, 220, buttonHeight)
                    .build()).active = false;
        }

        this.addRenderableWidget(Button.builder(Component.literal("Volver"), button -> this.onClose())
                .bounds((this.width - 100) / 2, this.height - 30, 100, 20)
                .build());
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) this.minecraft.setScreen(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
