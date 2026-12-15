package com.justorm.infiniteinventory.client;

import com.justorm.infiniteinventory.mixin.SlotPositionAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Buscador y contador local para las pantallas vanilla de contenedores.
 * Solo mueve visualmente las ranuras filtradas; no modifica el inventario
 * ni envía paquetes al servidor.
 */
public final class ContainerSearchOverlay {
    private static final Map<Screen, State> STATES = new WeakHashMap<>();

    private ContainerSearchOverlay() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container)
                    || screen instanceof InfiniteInventoryContainerScreen) {
                return;
            }

            State old = STATES.remove(screen);
            if (old != null) old.restore();

            int left = (width - 176) / 2;
            int top = (height - 166) / 2;
            State state = new State(container);
            STATES.put(screen, state);

            EditBox search = new EditBox(client.font, left + 8, top + 4, 112, 18,
                    Component.literal("Buscar objetos"));
            search.setHint(Component.literal("Buscar en este inventario..."));
            search.setResponder(state::filter);
            Screens.getWidgets(screen).add(search);

            ScreenEvents.afterTick(screen).register(ignored -> state.tick());
            ScreenEvents.afterExtract(screen).register((screen1, graphics, mouseX, mouseY, tickProgress) -> state.drawCounter(graphics, left, top));
            ScreenEvents.remove(screen).register(ignored -> {
                State removed = STATES.remove(screen);
                if (removed != null) removed.restore();
            });
        });
    }

    private static final class State {
        private final List<Entry> entries = new ArrayList<>();
        private int ticks;
        private int total;

        private State(AbstractContainerScreen<?> screen) {
            for (Slot slot : screen.getMenu().slots) {
                entries.add(new Entry(slot, slot.x, slot.y));
            }
            recount();
        }

        private void filter(String rawQuery) {
            String query = rawQuery.trim().toLowerCase(Locale.ROOT);
            for (Entry entry : entries) {
                ItemStack stack = entry.slot.getItem();
                boolean matches = query.isEmpty() || (!stack.isEmpty()
                        && stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query));
                entry.move(matches ? entry.x : -1000, matches ? entry.y : -1000);
            }
        }

        private void tick() {
            if (++ticks >= 5) {
                ticks = 0;
                recount();
            }
        }

        private void recount() {
            int count = 0;
            for (Entry entry : entries) {
                ItemStack stack = entry.slot.getItem();
                if (!stack.isEmpty()) count += stack.getCount();
            }
            total = count;
        }

        private void drawCounter(GuiGraphicsExtractor graphics, int left, int top) {
            graphics.text(net.minecraft.client.Minecraft.getInstance().font,
                    "Objetos: " + total, left + 124, top + 8, 0xFF404040);
        }

        private void restore() {
            for (Entry entry : entries) entry.move(entry.x, entry.y);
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
