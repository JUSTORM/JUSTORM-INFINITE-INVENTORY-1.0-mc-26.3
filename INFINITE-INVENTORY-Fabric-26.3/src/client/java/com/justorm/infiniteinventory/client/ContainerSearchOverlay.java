package com.justorm.infiniteinventory.client;

import com.justorm.infiniteinventory.mixin.SlotPositionAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Buscador y contador para pantallas de contenedores vanilla.
 * Solo examina las ranuras del contenedor; las 36 ranuras del inventario
 * del jugador quedan intactas. INFINITE INVENTORY usa su propia pantalla.
 */
public final class ContainerSearchOverlay {
    private ContainerSearchOverlay() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container)
                    || screen instanceof InfiniteInventoryContainerScreen) {
                return;
            }

            int searchX = (width - 176) / 2 + 32;
            int searchY = Math.max(2, (height - 166) / 2 - 70);
            State state = new State(container);

            EditBox search = new EditBox(client.font, searchX, searchY, 112, 18,
                    Component.literal("Buscar objetos"));
            search.setHint(Component.literal("Buscar en este contenedor..."));
            search.setResponder(state::filter);

            // Registrar el campo como widget y darle el foco para poder escribir
            // inmediatamente al abrir el contenedor.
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

        private State(AbstractContainerScreen<?> screen) {
            List<Slot> slots = screen.getMenu().slots;
            // En los menús vanilla de contenedores, las últimas 36 ranuras
            // corresponden al inventario y la barra rápida del jugador.
            int containerSlotCount = Math.max(0, slots.size() - 36);
            for (int i = 0; i < containerSlotCount; i++) {
                Slot slot = slots.get(i);
                entries.add(new Entry(slot, slot.x, slot.y));
            }
        }

        private void filter(String rawQuery) {
            query = rawQuery.trim().toLowerCase(Locale.ROOT);
            for (Entry entry : entries) {
                ItemStack stack = entry.slot().getItem();
                boolean matches = query.isEmpty() || (!stack.isEmpty()
                        && stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query));
                entry.move(matches ? entry.x() : -1000, matches ? entry.y() : -1000);
            }
        }

        private void drawCounter(GuiGraphicsExtractor graphics, int centerX, int y) {
            int total = 0;
            for (Entry entry : entries) {
                ItemStack stack = entry.slot().getItem();
                if (stack.isEmpty()) continue;
                boolean matches = query.isEmpty()
                        || stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query);
                if (matches) total += stack.getCount();
            }
            graphics.centeredText(Minecraft.getInstance().font,
                    "Objetos: " + total, centerX, y, 0xFF404040);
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
