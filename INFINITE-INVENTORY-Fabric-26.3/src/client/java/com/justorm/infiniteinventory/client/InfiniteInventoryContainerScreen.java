package com.justorm.infiniteinventory.client;

import com.justorm.infiniteinventory.mixin.SlotPositionAccessor;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/** Interfaz del almacenamiento infinito con inventario y buscador centrados. */
public final class InfiniteInventoryContainerScreen extends AbstractContainerScreen<ChestMenu> {
    private static final int PANEL_WIDTH = 196;
    private static final int PANEL_HEIGHT = 270;
    private static final int GRID_X = 17;
    private static final int GRID_Y = 58;
    private EditBox searchField;
    private String lastAppliedQuery = "";

    public InfiniteInventoryContainerScreen(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, Component.empty(), PANEL_WIDTH, PANEL_HEIGHT);
        arrangeSlots(menu);
    }

    @Override
    protected void init() {
        super.init();
        this.searchField = new EditBox(this.font, this.leftPos + 8, this.topPos + 19, 180, 18,
                Component.literal("Buscar objetos"));
        this.searchField.setHint(Component.literal("Buscar objetos..."));
        this.searchField.setMaxLength(64);
        this.searchField.setResponder(this::applySearch);
        this.addRenderableWidget(this.searchField);
        this.searchField.setFocused(false);
        this.setFocused(null);
        applySearch(this.searchField.getValue());
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        // Mientras se escribe en la búsqueda, E no debe cerrar el inventario.
        if (this.searchField != null && this.searchField.isFocused()
                && net.minecraft.client.Minecraft.getInstance().options.keyInventory.matches(event)) {
            return true;
        }
        return super.keyPressed(event);
    }

    private static void arrangeSlots(ChestMenu menu) {
        for (int i = 0; i < 54; i++) {
            move(menu.getSlot(i), GRID_X + 1 + (i % 9) * 18, GRID_Y + 1 + (i / 9) * 18);
        }
        for (int i = 0; i < 27; i++) {
            move(menu.getSlot(54 + i), GRID_X + 1 + (i % 9) * 18, 184 + (i / 9) * 18);
        }
        for (int i = 0; i < 9; i++) {
            move(menu.getSlot(81 + i), GRID_X + 1 + i * 18, 238);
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
            move(slot, matches ? GRID_X + 1 + (i % 9) * 18 : -1000, GRID_Y + 1 + (i / 9) * 18);
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int left = (this.width - this.imageWidth) / 2;
        int top = (this.height - this.imageHeight) / 2;

        String query = this.searchField == null ? "" : this.searchField.getValue().trim().toLowerCase(Locale.ROOT);
        if (!query.equals(this.lastAppliedQuery)) applySearch(query);

        panel(graphics, left, top, PANEL_WIDTH, PANEL_HEIGHT);
        for (int i = 0; i < 54; i++) {
            slotBackground(graphics, left + GRID_X + 1 + (i % 9) * 18, top + GRID_Y + 1 + (i / 9) * 18);
        }
        for (int i = 0; i < 36; i++) {
            int y = i < 27 ? 184 + (i / 9) * 18 : 238;
            slotBackground(graphics, left + GRID_X + 1 + (i % 9) * 18, top + y);
        }

        // Etiquetas y contador integrados en el panel para que siempre se vean.
        drawCenteredShadowText(graphics, "Objetos: " + filteredCount(), left + PANEL_WIDTH / 2, top + 6);
        drawCenteredShadowText(graphics, "INVENTARIO INFINITO", left + PANEL_WIDTH / 2, top + 43);
        drawCenteredShadowText(graphics, "INVENTARIO NORMAL", left + PANEL_WIDTH / 2, top + 170);

        graphics.fill(left + 6, top + 166, left + PANEL_WIDTH - 6, top + 167, 0xFF777777);
        graphics.fill(left + 6, top + 167, left + PANEL_WIDTH - 6, top + 168, 0xFFFFFFFF);
    }

    private void drawCenteredShadowText(GuiGraphicsExtractor graphics, String text, int centerX, int y) {
        graphics.centeredText(this.font, text, centerX + 1, y + 1, 0xFF000000);
        graphics.centeredText(this.font, text, centerX, y, 0xFFFFFFFF);
    }

    private static void slotBackground(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
        graphics.fill(x + 1, y + 1, x + 17, y + 2, 0xFF555555);
        graphics.fill(x + 1, y + 2, x + 2, y + 17, 0xFF555555);
        graphics.fill(x + 2, y + 16, x + 17, y + 17, 0xFFE0E0E0);
        graphics.fill(x + 16, y + 2, x + 17, y + 16, 0xFFE0E0E0);
    }

    private int filteredCount() {
        int count = 0;
        String query = this.searchField == null ? "" : this.searchField.getValue().trim().toLowerCase(Locale.ROOT);
        for (int i = 0; i < 54; i++) {
            ItemStack stack = this.menu.getSlot(i).getItem();
            if (!stack.isEmpty() && (query.isEmpty()
                    || stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query))) {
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
