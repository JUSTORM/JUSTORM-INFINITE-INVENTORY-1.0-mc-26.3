package com.justorm.infiniteinventory.client;

import com.justorm.infiniteinventory.InventoryActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class InfiniteInventoryScreen extends Screen {
    private final Screen parent;
    private final String targetId;
    private final String targetName;
    private final List<ItemStack> stacks;
    private final boolean host;
    private final int page;

    public InfiniteInventoryScreen(Screen parent, String targetId, String targetName,
                                   List<ItemStack> stacks, boolean host) {
        this(parent, targetId, targetName, stacks, host, 0);
    }

    public InfiniteInventoryScreen(Screen parent, String targetId, String targetName,
                                   List<ItemStack> stacks, boolean host, int page) {
        super(Component.literal("INVENTARIO INFINITO"));
        this.parent = parent;
        this.targetId = targetId;
        this.targetName = targetName;
        this.stacks = stacks.stream().map(ItemStack::copy).toList();
        this.host = host;
        this.page = Math.max(0, page);
    }

    public Screen getParent() { return parent; }
    public String getTargetId() { return targetId; }
    public String getTargetName() { return targetName; }
    public boolean isHost() { return host; }
    public boolean isOwnInventory() {
        return Minecraft.getInstance().player != null
                && targetId.equals(Minecraft.getInstance().player.getUUID().toString());
    }
    public List<ItemStack> getStacks() { return stacks; }
    public int getPage() { return page; }
    public int getAbsoluteSlot(int visibleSlot) { return page * 54 + visibleSlot; }

    public void requestPlayer(String uuid) {
        ClientPlayNetworking.send(new InventoryActionPayload(0, uuid, uuid, -1, 0));
    }

    public void sendHostAction(int action, int slot) {
        ClientPlayNetworking.send(new InventoryActionPayload(action, targetId, targetId, slot, 64));
    }

    public void withdraw(int slot) {
        ClientPlayNetworking.send(new InventoryActionPayload(2, targetId, targetId, slot, 64));
    }

    public void depositHotbar(int slot) {
        ClientPlayNetworking.send(new InventoryActionPayload(1, targetId, targetId, slot, 64));
    }

    private int leftX() { return (width - 400) / 2; }
    private int rightX() { return leftX() + 210; }
    private int slotsY() { return Math.max(34, (height - 150) / 2); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        int mouseX = graphics.mouseX();
        int mouseY = graphics.mouseY();
        extractBackground(graphics);
        int lx = leftX();
        int rx = rightX();
        int sy = slotsY();

        graphics.fill(lx - 6, sy - 27, lx + 174, sy + 101, 0xFF202020);
        graphics.fill(rx - 6, sy - 27, rx + 174, sy + 121, 0xFF202020);
        graphics.fill(lx - 5, sy - 26, lx + 173, sy + 100, 0xFF8B8B8B);
        graphics.fill(rx - 5, sy - 26, rx + 173, sy + 120, 0xFF8B8B8B);
        graphics.centeredText(font, "INVENTARIO NORMAL", lx + 84, sy - 20, 0xFFFFFF);
        graphics.centeredText(font, "INVENTARIO INFINITO", rx + 84, sy - 20, 0xFFFFFF);

        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            // Inventario normal: 3 filas principales y la barra rápida.
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 9; col++) {
                    int inventoryIndex = 9 + row * 9 + col;
                    drawItemSlot(graphics, client.player.getInventory().getItem(inventoryIndex),
                            lx + col * 20, sy + row * 20, mouseX, mouseY);
                }
            }
            for (int col = 0; col < 9; col++) {
                drawItemSlot(graphics, client.player.getInventory().getItem(col),
                        lx + col * 20, sy + 76, mouseX, mouseY);
            }
        }

        // Almacén infinito: 54 ranuras reales dibujadas con el icono y cantidad del objeto.
        for (int slot = 0; slot < 54; slot++) {
            int absolute = getAbsoluteSlot(slot);
            ItemStack stack = absolute < stacks.size() ? stacks.get(absolute) : ItemStack.EMPTY;
            int x = rx + (slot % 9) * 20;
            int y = sy + (slot / 9) * 20;
            drawItemSlot(graphics, stack, x, y, mouseX, mouseY);
        }

        graphics.centeredText(font, "Clic en un objeto para moverlo", lx + 90, sy + 103, 0xB8B8B8);
        graphics.centeredText(font, "Página " + (page + 1), rx + 84, sy + 126, 0xFFFFFF);
        graphics.centeredText(font, "‹       ›", rx + 84, sy + 139, 0xFFFFFF);
        // Barra de desplazamiento del almacén infinito.
        int trackX = rx + 181;
        int trackY = sy;
        int trackHeight = 108;
        graphics.fill(trackX, trackY, trackX + 5, trackY + trackHeight, 0xFF303030);
        graphics.fill(trackX + 1, trackY + 1, trackX + 4, trackY + trackHeight - 1, 0xFF555555);
        int thumbY = trackY + (page % 6) * 14;
        graphics.fill(trackX, thumbY, trackX + 5, thumbY + 18, 0xFFBBBBBB);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int x = lx + col * 20;
                int y = sy + row * 20;
                if (inside(mouseX, mouseY, x, y) && client.player != null) graphics.setTooltipForNextFrame(font, client.player.getInventory().getItem(9 + row * 9 + col), mouseX, mouseY);
            }
        }
        for (int col = 0; col < 9; col++) {
            int x = lx + col * 20;
            int y = sy + 76;
            if (inside(mouseX, mouseY, x, y) && client.player != null) graphics.setTooltipForNextFrame(font, client.player.getInventory().getItem(col), mouseX, mouseY);
        }
        for (int slot = 0; slot < 54; slot++) {
            int x = rx + (slot % 9) * 20;
            int y = sy + (slot / 9) * 20;
            int absolute = getAbsoluteSlot(slot);
            if (inside(mouseX, mouseY, x, y) && absolute < stacks.size()) graphics.setTooltipForNextFrame(font, stacks.get(absolute), mouseX, mouseY);
        }
    }

    private void drawItemSlot(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y,
                              int mouseX, int mouseY) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
        graphics.fill(x + 2, y + 2, x + 16, y + 16, 0xFF555555);
        if (!stack.isEmpty()) {
            graphics.item(stack, x + 1, y + 1);
            graphics.itemDecorations(font, stack, x + 1, y + 1);
        }
        if (mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18) {
            graphics.fill(x, y, x + 18, y + 1, 0x80FFFFFF);
            graphics.fill(x, y + 17, x + 18, y + 18, 0x80FFFFFF);
            graphics.fill(x, y, x + 1, y + 18, 0x80FFFFFF);
            graphics.fill(x + 17, y, x + 18, y + 18, 0x80FFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        if (event.button() != 0 || !isOwnInventory()) return super.mouseClicked(event, doubleClick);
        int lx = leftX();
        int rx = rightX();
        int sy = slotsY();

        // Clic en una ranura del inventario normal: la envía al infinito.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                int x = lx + col * 20;
                int y = sy + row * 20;
                if (inside(mouseX, mouseY, x, y)) {
                    depositHotbar(9 + row * 9 + col);
                    return true;
                }
            }
        }
        for (int col = 0; col < 9; col++) {
            int x = lx + col * 20;
            int y = sy + 76;
            if (inside(mouseX, mouseY, x, y)) {
                depositHotbar(col);
                return true;
            }
        }

        // Clic en una ranura del infinito: devuelve el objeto al inventario normal.
        for (int slot = 0; slot < 54; slot++) {
            int x = rx + (slot % 9) * 20;
            int y = sy + (slot / 9) * 20;
            if (inside(mouseX, mouseY, x, y)) {
                withdraw(getAbsoluteSlot(slot));
                return true;
            }
        }

        // Navegación de páginas del almacén infinito.
        int navY = sy + 135;
        if (mouseY >= navY && mouseY <= navY + 18) {
            if (mouseX >= rx + 55 && mouseX <= rx + 82 && page > 0) {
                minecraft.gui.setScreen(new InfiniteInventoryScreen(parent, targetId, targetName, stacks, host, page - 1));
                return true;
            }
            if (mouseX >= rx + 98 && mouseX <= rx + 125) {
                minecraft.gui.setScreen(new InfiniteInventoryScreen(parent, targetId, targetName, stacks, host, page + 1));
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int rx = rightX();
        int sy = slotsY();
        if (mouseX >= rx - 6 && mouseX <= rx + 174 && mouseY >= sy - 27 && mouseY <= sy + 120) {
            if (scrollY < 0) minecraft.gui.setScreen(new InfiniteInventoryScreen(parent, targetId, targetName, stacks, host, page + 1));
            else if (scrollY > 0 && page > 0) minecraft.gui.setScreen(new InfiniteInventoryScreen(parent, targetId, targetName, stacks, host, page - 1));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y) {
        return mouseX >= x && mouseX < x + 18 && mouseY >= y && mouseY < y + 18;
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
