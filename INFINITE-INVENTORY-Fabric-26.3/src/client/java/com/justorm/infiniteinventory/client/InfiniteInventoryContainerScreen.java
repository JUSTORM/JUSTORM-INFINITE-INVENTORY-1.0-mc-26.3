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
 * Interfaz del almacenamiento infinito: seis filas de almacenamiento,
 * inventario normal separado y barra de páginas vertical a la derecha.
 */
public final class InfiniteInventoryContainerScreen extends AbstractContainerScreen<ChestMenu> {
    private static final int PANEL_WIDTH = 196;
    private static final int PANEL_HEIGHT = 252;
    private static final int GRID_X = 8;
    private static final int GRID_Y = 46;
    private EditBox searchField;
    private String lastAppliedQuery = "";

    public InfiniteInventoryContainerScreen(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, PANEL_WIDTH, PANEL_HEIGHT);
        arrangeSlots(menu);
    }

    @Override
    protected void init() {
        super.init();
        this.searchField = new EditBox(this.font, this.leftPos + 8, this.topPos + 4, 180, 18,
                Component.literal("Buscar objetos"));
        this.searchField.setHint(Component.literal("Buscar objetos..."));
        this.searchField.setMaxLength(64);
        this.searchField.setResponder(this::applySearch);
        this.addRenderableWidget(this.searchField);
        this.setFocused(this.searchField);
        applySearch(this.searchField.getValue());
    }

    private static void arrangeSlots(ChestMenu menu) {
        for (int i = 0; i < 54; i++) {
            move(menu.getSlot(i), GRID_X + (i % 9) * 18, GRID_Y + (i / 9) * 18);
        }
        for (int i = 0; i < 27; i++) {
            move(menu.getSlot(54 + i), 8 + (i % 9) * 18, 164 + (i / 9) * 18);
        }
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
            move(slot, matches ? GRID_X + (i % 9) * 18 : -1000, GRID_Y + (i / 9) * 18);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int left = (this.width - this.imageWidth) / 2;
        int top = (this.height - this.imageHeight) / 2;

        String query = this.searchField == null ? "" : this.searchField.getValue().trim().toLowerCase(Locale.ROOT);
        if (!query.equals(this.lastAppliedQuery)) {
            applySearch(query);
        }

        panel(graphics, left, top, PANEL_WIDTH, PANEL_HEIGHT);

        // Cuadros visibles de cada ranura, como en los inventarios vanilla.
        for (int i = 0; i < 54; i++) {
            int x = left + GRID_X + (i % 9) * 18;
            int y = top + GRID_Y + (i / 9) * 18;
            slotBackground(graphics, x, y);
        }
        for (int i = 0; i < 36; i++) {
            int x = left + 8 + (i % 9) * 18;
            int y = top + (i < 27 ? 164 + (i / 9) * 18 : 228);
            slotBackground(graphics, x, y);
        }

        // Separador entre el almacenamiento infinito y el inventario normal.
        graphics.fill(left + 6, top + 154, left + PANEL_WIDTH - 6, top + 155, 0xFF777777);
        graphics.fill(left + 6, top + 155, left + PANEL_WIDTH - 6, top + 156, 0xFFFFFFFF);

        // Barra vertical de páginas en el lateral derecho.
        int barX = left + 181;
        int barY = top + GRID_Y;
        graphics.fill(barX, barY, barX + 5, barY + 108, 0xFF555555);
        graphics.fill(barX + 1, barY + 1, barX + 4, barY + 107, 0xFFAAAAAA);
        graphics.fill(barX - 1, barY + 1, barX + 6, barY + 19, 0xFFEEEEEE);
        graphics.fill(barX, barY + 2, barX + 5, barY + 18, 0xFF777777);
    }

    private static void slotBackground(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
        graphics.fill(x + 1, y + 1, x + 17, y + 2, 0xFF555555);
        graphics.fill(x + 1, y + 2, x + 2, y + 17, 0xFF555555);
        graphics.fill(x + 2, y + 16, x + 17, y + 17, 0xFFE0E0E0);
        graphics.fill(x + 16, y + 2, x + 17, y + 16, 0xFFE0E0E0);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.centeredText(this.font, "Objetos: " + filteredCount(),
                this.leftPos + PANEL_WIDTH / 2, this.topPos + 28, 0xFF404040);
        graphics.centeredText(this.font, "INVENTARIO NORMAL",
                this.leftPos + 88, this.topPos + 158, 0xFF404040);
    }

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
