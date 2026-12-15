package com.justorm.infiniteinventory.client;

import com.justorm.infiniteinventory.mixin.SlotPositionAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;

public final class InfiniteInventoryContainerScreen extends AbstractContainerScreen<ChestMenu> {
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 222;
    private static final int STORAGE_X = 184;

    public InfiniteInventoryContainerScreen(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 360, PANEL_HEIGHT);
        this.inventoryLabelX = 8;
        arrangeSlots(menu);
    }

    private static void arrangeSlots(ChestMenu menu) {
        // 54 ranuras del almacén infinito a la derecha.
        for (int i = 0; i < 54; i++) {
            move(menu.getSlot(i), STORAGE_X + (i % 9) * 18, 24 + (i / 9) * 18);
        }
        // Inventario principal del jugador a la izquierda.
        for (int i = 0; i < 27; i++) {
            move(menu.getSlot(54 + i), 8 + (i % 9) * 18, 58 + (i / 9) * 18);
        }
        // Barra rápida del jugador.
        for (int i = 0; i < 9; i++) {
            move(menu.getSlot(81 + i), 8 + i * 18, 130);
        }
    }

    private static void move(Slot slot, int x, int y) {
        SlotPositionAccessor accessor = (SlotPositionAccessor) (Object) slot;
        accessor.infiniteInventory$setX(x);
        accessor.infiniteInventory$setY(y);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int left = (this.width - this.imageWidth) / 2;
        int top = (this.height - this.imageHeight) / 2;
        panel(graphics, left, top, PANEL_WIDTH, PANEL_HEIGHT);
        panel(graphics, left + STORAGE_X - 8, top, PANEL_WIDTH, PANEL_HEIGHT);
        graphics.fill(left + 176, top + 2, left + 184, top + PANEL_HEIGHT - 2, 0xFF555555);
        graphics.fill(left + 177, top + 2, left + 183, top + PANEL_HEIGHT - 2, 0xFF777777);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.centeredText(this.font, "INVENTARIO NORMAL", this.leftPos + 88, this.topPos + 9, 0xFF404040);
        graphics.centeredText(this.font, "INVENTARIO INFINITO", this.leftPos + 272, this.topPos + 9, 0xFF404040);
    }

    private static void panel(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        graphics.fill(x, y, x + width, y + height, 0xFF373737);
        graphics.fill(x + 2, y + 2, x + width - 2, y + height - 2, 0xFFC6C6C6);
        graphics.fill(x + 3, y + 3, x + width - 3, y + 4, 0xFFFFFFFF);
        graphics.fill(x + 3, y + 4, x + 4, y + height - 3, 0xFFFFFFFF);
        graphics.fill(x + 3, y + height - 4, x + width - 3, y + height - 3, 0xFF555555);
        graphics.fill(x + width - 4, y + 3, x + width - 3, y + height - 3, 0xFF555555);
    }
}
