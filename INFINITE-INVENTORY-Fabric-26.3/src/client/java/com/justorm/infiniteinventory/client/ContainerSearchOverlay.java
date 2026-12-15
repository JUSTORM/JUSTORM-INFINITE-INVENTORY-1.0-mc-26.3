package com.justorm.infiniteinventory.client;

import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.Slot;

/**
 * Contador para contenedores vanilla.
 * La búsqueda pertenece exclusivamente a la pantalla INFINITE INVENTORY.
 * En los demás contenedores, el contador se dibuja fuera del panel, arriba.
 */
public final class ContainerSearchOverlay {
    private ContainerSearchOverlay() {}

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container)
                    || screen instanceof InfiniteInventoryContainerScreen) {
                return;
            }

            ScreenEvents.afterTick(screen).register(ignored -> {});
            ScreenEvents.afterExtract(screen).register(
                    (screen1, graphics, mouseX, mouseY, tickProgress) -> drawCounter(container, graphics));
        });
    }

    private static void drawCounter(AbstractContainerScreen<?> container, GuiGraphicsExtractor graphics) {
        int total = 0;
        for (Slot slot : container.getMenu().slots) {
            ItemStack stack = slot.getItem();
            if (!stack.isEmpty()) total += stack.getCount();
        }

        int x = container.getGuiLeft() + container.getXSize() / 2;
        int y = Math.max(2, container.getGuiTop() - 12);
        String label = "Objetos: " + total;
        Minecraft.getInstance().font;
        graphics.centeredText(Minecraft.getInstance().font, label, x, y, 0xFF404040);
    }
}
