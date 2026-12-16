package com.justorm.infiniteinventory.client;

import com.justorm.infiniteinventory.mixin.SlotPositionAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Buscador y contador para inventarios y contenedores vanilla. */
public final class ContainerSearchOverlay {
    private ContainerSearchOverlay() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container)
                    || screen instanceof InfiniteInventoryContainerScreen) return;

            // El buscador solo aparece en inventarios y bloques cuya función es almacenar objetos.
            if (!(screen instanceof InventoryScreen)
                    && !(screen instanceof CreativeModeInventoryScreen)
                    && !(container.getMenu() instanceof ChestMenu)
                    && !(container.getMenu() instanceof ShulkerBoxMenu)
                    && !(container.getMenu() instanceof HopperMenu)) return;

            int panelLeft = (width - 176) / 2;
            int panelTop = (height - 166) / 2;
            int searchX = panelLeft + 32;
            int searchY = Math.max(2, panelTop - 24);
            State state = new State(container, screen);

            EditBox search = new EditBox(client.font, searchX, searchY, 112, 18,
                    Component.literal("Buscar objetos"));
            search.setHint(Component.literal("Buscar objetos..."));
            search.setMaxLength(64);
            search.setResponder(state::filter);
            Screens.getWidgets(screen).add(search);
            screen.setFocused(search);

            ScreenEvents.afterExtract(screen).register(
                    (screen1, graphics, mouseX, mouseY, tickProgress) ->
                            state.drawCounter(graphics, searchX + 56, searchY + 20));
            ScreenEvents.remove(screen).register(ignored -> state.restore());
        });
    }

    private static final class State {
        private final List<Entry> entries = new ArrayList<>();
        private String query = "";

        private State(AbstractContainerScreen<?> screen, net.minecraft.client.gui.screens.Screen owner) {
            List<Slot> slots = screen.getMenu().slots;
            if (owner instanceof InventoryScreen) {
                // InventoryMenu: armadura, inventario principal, barra rápida y mano secundaria.
                for (int i = 5; i < Math.min(46, slots.size()); i++) add(slots.get(i));
            } else if (owner instanceof CreativeModeInventoryScreen) {
                // Todas las ranuras disponibles de la categoría creativa actual.
                for (Slot slot : slots) add(slot);
            } else {
                // Solo ranuras del bloque de almacenamiento, nunca las del jugador.
                int containerSlotCount = Math.max(0, slots.size() - 36);
                for (int i = 0; i < containerSlotCount; i++) add(slots.get(i));
            }
        }

        private void add(Slot slot) { entries.add(new Entry(slot, slot.x, slot.y)); }

        private void filter(String rawQuery) {
            query = rawQuery.trim().toLowerCase(Locale.ROOT);
            refresh();
        }

        private void refresh() {
            for (Entry entry : entries) {
                ItemStack stack = entry.slot().getItem();
                boolean matches = query.isEmpty() || (!stack.isEmpty()
                        && stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query));
                entry.move(matches ? entry.x() : -1000, matches ? entry.y() : -1000);
            }
        }

        private void drawCounter(GuiGraphicsExtractor graphics, int centerX, int y) {
            refresh();
            int total = 0;
            for (Entry entry : entries) {
                ItemStack stack = entry.slot().getItem();
                if (stack.isEmpty()) continue;
                if (query.isEmpty() || stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query)) {
                    total += stack.getCount();
                }
            }
            graphics.centeredText(Minecraft.getInstance().font, "Objetos: " + total,
                    centerX, y, 0xFF404040);
        }

        private void restore() {
            for (Entry entry : entries) entry.move(entry.x(), entry.y());
        }
    }

    private record Entry(Slot slot, int x, int y) {
        private void move(int newX, int newY) {
            SlotPositionAccessor accessor = (SlotPositionAccessor) (Object) slot;
            accessor.infiniteInventory$setX(newX);
            accessor.infiniteInventory$setY(newY);
        }
    }
}
