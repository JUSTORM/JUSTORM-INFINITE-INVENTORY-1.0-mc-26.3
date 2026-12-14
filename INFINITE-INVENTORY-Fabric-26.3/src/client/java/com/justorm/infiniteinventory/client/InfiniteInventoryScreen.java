package com.justorm.infiniteinventory.client;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Primera pantalla del INFINITE INVENTORY.
 *
 * Esta etapa aporta la interfaz y la navegación entre páginas.
 * El almacenamiento persistente y la transferencia real de objetos
 * se implementarán en la siguiente etapa.
 */
public final class InfiniteInventoryScreen extends Screen {
    private final Screen parent;
    private final int page;

    public InfiniteInventoryScreen(Screen parent, int page) {
        super(Component.literal("INFINITE INVENTORY"));
        this.parent = parent;
        this.page = Math.max(0, page);
    }

    public Screen getParent() {
        return parent;
    }

    public int getPage() {
        return page;
    }

    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(() -> parent);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
