package com.justorm.infiniteinventory.client;

import com.justorm.infiniteinventory.InventoryActionPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.UUID;

public final class InfiniteInventoryScreen extends Screen {
    private final Screen parent;
    private final String targetId;
    private final String targetName;
    private final List<ItemStack> stacks;
    private final boolean host;
    private final int page;
    private static String selectedDestination;

    public InfiniteInventoryScreen(Screen parent, String targetId, String targetName,
                                   List<ItemStack> stacks, boolean host) {
        this(parent, targetId, targetName, stacks, host, 0);
    }

    public InfiniteInventoryScreen(Screen parent, String targetId, String targetName,
                                   List<ItemStack> stacks, boolean host, int page) {
        super(Component.literal("INFINITE INVENTORY - " + targetName));
        this.parent = parent;
        this.targetId = targetId;
        this.targetName = targetName;
        this.stacks = stacks.stream().map(ItemStack::copy).toList();
        this.host = host;
        this.page = Math.max(0, page);
        if (selectedDestination == null && Minecraft.getInstance().player != null) {
            selectedDestination = Minecraft.getInstance().player.getUUID().toString();
        }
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
    public String getDestination() {
        return selectedDestination == null ? targetId : selectedDestination;
    }

    public void cycleDestination() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) return;
        List<String> ids = client.level.players().stream()
                .map(player -> player.getUUID().toString()).toList();
        if (ids.isEmpty()) return;
        int index = ids.indexOf(getDestination());
        selectedDestination = ids.get((index + 1) % ids.size());
    }

    public void requestPlayer(String uuid) {
        ClientPlayNetworking.send(new InventoryActionPayload(0, uuid, uuid, -1, 0));
    }

    public void sendHostAction(int action, int slot) {
        ClientPlayNetworking.send(new InventoryActionPayload(
                action, targetId, getDestination(), slot, 64));
    }

    public void withdraw(int slot) {
        ClientPlayNetworking.send(new InventoryActionPayload(2, targetId, targetId, slot, 64));
    }

    public void depositHotbar(int slot) {
        ClientPlayNetworking.send(new InventoryActionPayload(1, targetId, targetId, slot, 64));
    }

    public void depositAll() {
        // Una sola solicitud evita 36 respuestas completas del inventario.
        ClientPlayNetworking.send(new InventoryActionPayload(3, targetId, targetId, -1, 0));
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
