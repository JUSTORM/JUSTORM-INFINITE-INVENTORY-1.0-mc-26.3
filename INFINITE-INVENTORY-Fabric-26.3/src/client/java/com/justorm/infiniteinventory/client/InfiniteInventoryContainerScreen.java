package com.justorm.infiniteinventory.client;

import com.justorm.infiniteinventory.mixin.SlotPositionAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/**
 * Cofre vertical: almacenamiento infinito arriba e inventario normal abajo.
 * El buscador filtra únicamente las 54 ranuras del almacenamiento infinito.
 */
public final class InfiniteInventoryContainerScreen extends AbstractContainerScreen<ChestMenu> {
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 252;
    private EditBox searchField;
    private String lastAppliedQuery = "";

    public InfiniteInventoryContainerScreen(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, PANEL_WIDTH, PANEL_HEIGHT);
        arrangeSlots(menu);
    }

    @Override
    protected void init() {
        super.init();
        this.searchField = new EditBox(this.font, this.leftPos + 8, this.topPos + 4, 160, 18,
                Component.literal("Buscar objetos"));
        this.searchField.setHint(Component.literal("Buscar objetos..."));
        this.searchField.setMaxLength(64);
        this.searchField.setResponder(this::applySearch);
        this.addRenderableWidget(this.searchField);
        this.setFocused(this.searchField);
        applySearch(this.searchField.getValue());
    }

    private static void arrangeSlots(ChestMenu menu) {
        // Las 54 ranuras del inventario infinito: seis filas arriba.
        for (int i = 0; i < 54; i++) {
            move(menu.getSlot(i), 8 + (i % 9) * 18, 46 + (i / 9) * 18);
        }

        // Las 27 ranuras principales del jugador: tres filas abajo.
        for (int i = 0; i < 27; i++) {
            move(menu.getSlot(54 + i), 8 + (i % 9) * 18, 164 + (i / 9) * 18);
        }

        // La barra rápida permanece debajo del inventario normal.
        for (int i = 0; i < 9; i++) {
            move(menu.getSlot(81 + i), 8 + i * 18, 228);
        }
    }

    private static void move(Slot slot, int x, int y) {
        SlotPositionAccessor accessor = (SlotPositionAccessor) (Object) slot;
        accessor.infiniteInventory$setX(x);
        accessor.infiniteInventory$setY(y);
    }

    private void applySearch(String rawQuery) {
        String query = rawQuery.trim().toLowerCase(Locale.ROOT);
        this.lastAppliedQuery = query;
        for (int i = 0; i < 54; i++) {
            Slot slot = this.menu.getSlot(i);
            ItemStack stack = slot.getItem();
            boolean matches = query.isEmpty() || (!stack.isEmpty()
                    && stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query));
            move(slot, matches ? 8 + (i % 9) * 18 : -1000, 46 + (i / 9) * 18);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int left = (this.width - this.imageWidth) / 2;
        int top = (this.height - this.imageHeight) / 2;

        // Mantiene el filtro sincronizado si cambia el contenido del almacén.
        String query = this.searchField == null ? "" : this.searchField.getValue().trim().toLowerCase(Locale.ROOT);
        if (!query.equals(this.lastAppliedQuery)) {
            applySearch(query);
        }

        panel(graphics, left, top, PANEL_WIDTH, PANEL_HEIGHT);
        graphics.fill(left + 6, top + 154, left + PANEL_WIDTH - 6, top + 155, 0xFF777777);
        graphics.fill(left + 6, top + 155, left + PANEL_WIDTH - 6, top + 156, 0xFFFFFFFF);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.centeredText(this.font, "Objetos: " + filteredCount(),
                this.leftPos + PANEL_WIDTH / 2, this.topPos + 28, 0xFF404040);
        graphics.centeredText(this.font, "INVENTARIO NORMAL",
                this.leftPos + PANEL_WIDTH / 2, this.topPos + 158, 0xFF404040);
    }

    /** Cuenta unidades, no ranuras, y respeta el texto escrito en el buscador. */
    private int filteredCount() {
        int count = 0;
        String query = this.searchField == null ? "" : this.searchField.getValue().trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < 54; i++) {
            ItemStack stack = this.menu.getSlot(i).getItem();
            if (stack.isEmpty()) continue;
            if (query.isEmpty() || stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)) {
                count += stack.getCount();
            }
        }
        return count;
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
