package com.justorm.infiniteinventory;

import com.mojang.serialization.Codec;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Datos persistentes del inventario infinito.
 *
 * Cada UUID tiene su propia lista de espacios. Los datos se guardan en el
 * mundo anfitrión mediante SavedData, por lo que sobreviven a desconexiones
 * y reinicios del mundo LAN.
 */
public final class PlayerInventoryData extends SavedData {
    private static final int INITIAL_SLOTS = 54;

    private static final Codec<PlayerInventoryData> CODEC =
            Codec.unboundedMap(Codec.STRING, ItemStack.CODEC.listOf())
                    .xmap(PlayerInventoryData::new, PlayerInventoryData::serializedInventories);

    private static final SavedDataType<PlayerInventoryData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(InfiniteInventoryMod.MOD_ID, "player_inventories"),
            PlayerInventoryData::new,
            CODEC,
            null
    );

    private final Map<String, List<ItemStack>> inventories = new HashMap<>();

    public PlayerInventoryData() {
    }

    private PlayerInventoryData(Map<String, List<ItemStack>> saved) {
        saved.forEach((uuid, stacks) -> {
            List<ItemStack> copy = new ArrayList<>(stacks.size());
            for (ItemStack stack : stacks) {
                copy.add(isAllowedStack(stack) ? stack.copy() : ItemStack.EMPTY);
            }
            inventories.put(uuid, copy);
        });
    }

    private Map<String, List<ItemStack>> serializedInventories() {
        Map<String, List<ItemStack>> result = new HashMap<>();
        inventories.forEach((uuid, stacks) -> {
            List<ItemStack> copy = new ArrayList<>(stacks.size());
            for (ItemStack stack : stacks) {
                copy.add(isAllowedStack(stack) ? stack.copy() : ItemStack.EMPTY);
            }
            result.put(uuid, copy);
        });
        return result;
    }

    public static PlayerInventoryData get(MinecraftServer server) {
        return server.getDataStorage().computeIfAbsent(TYPE);
    }

    public void ensurePlayer(UUID playerId) {
        String key = playerId.toString();
        if (!inventories.containsKey(key)) {
            List<ItemStack> slots = new ArrayList<>(INITIAL_SLOTS);
            for (int i = 0; i < INITIAL_SLOTS; i++) {
                slots.add(ItemStack.EMPTY);
            }
            inventories.put(key, slots);
            setDirty();
        }
    }

    public void clearForDeath(UUID playerId) {
        List<ItemStack> slots = getSlots(playerId);
        for (int i = 0; i < slots.size(); i++) {
            slots.set(i, ItemStack.EMPTY);
        }
        setDirty();
    }

    public void restoreRecovered(UUID playerId, int slot, ItemStack stack) {
        if (slot < 0 || slot > 100_000 || stack.isEmpty() || !isAllowedStack(stack)) return;
        List<ItemStack> slots = getSlots(playerId);
        while (slots.size() <= slot) slots.add(ItemStack.EMPTY);
        if (slots.get(slot).isEmpty()) {
            slots.set(slot, stack.copy());
        } else {
            insert(playerId, stack.copy());
        }
        setDirty();
    }

    public List<ItemStack> getContents(UUID playerId) {
        List<ItemStack> result = new ArrayList<>();
        for (ItemStack stack : getSlots(playerId)) {
            result.add(isAllowedStack(stack) ? stack.copy() : ItemStack.EMPTY);
        }
        return result;
    }

    public int getSlotCount(UUID playerId) {
        ensurePlayer(playerId);
        return inventories.get(playerId.toString()).size();
    }

    public ItemStack getStack(UUID playerId, int slot) {
        List<ItemStack> slots = getSlots(playerId);
        if (slot < 0 || slot >= slots.size()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slots.get(slot);
        return isAllowedStack(stack) ? stack.copy() : ItemStack.EMPTY;
    }

    public void setStack(UUID playerId, int slot, ItemStack stack) {
        if (slot < 0 || slot > 100_000 || !isAllowedStack(stack)) {
            return;
        }
        List<ItemStack> slots = getSlots(playerId);
        while (slots.size() <= slot) {
            slots.add(ItemStack.EMPTY);
        }
        slots.set(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        setDirty();
    }

    /** Removes and returns the original stack from a player's inventory. */
    public ItemStack take(UUID playerId, int slot, int amount) {
        List<ItemStack> slots = getSlots(playerId);
        if (slot < 0 || slot >= slots.size() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack existing = slots.get(slot);
        if (existing.isEmpty() || !isAllowedStack(existing)) {
            return ItemStack.EMPTY;
        }
        ItemStack result = existing.copy();
        int taken = Math.min(amount, result.getCount());
        result.setCount(taken);
        existing.shrink(taken);
        if (existing.isEmpty()) {
            slots.set(slot, ItemStack.EMPTY);
        }
        setDirty();
        return result;
    }

    /** Inserts a stack into the first compatible slot, adding slots if needed. */
    public ItemStack insert(UUID playerId, ItemStack incoming) {
        if (incoming.isEmpty() || !isAllowedStack(incoming)) {
            return incoming.copy();
        }
        List<ItemStack> slots = getSlots(playerId);
        ItemStack remaining = incoming.copy();

        for (int i = 0; i < slots.size() && !remaining.isEmpty(); i++) {
            ItemStack current = slots.get(i);
            if (!current.isEmpty() && ItemStack.isSameItemSameComponents(current, remaining)) {
                int room = current.getMaxStackSize() - current.getCount();
                int moved = Math.min(room, remaining.getCount());
                if (moved > 0) {
                    current.grow(moved);
                    remaining.shrink(moved);
                }
            }
        }

        for (int i = 0; i < slots.size() && !remaining.isEmpty(); i++) {
            if (slots.get(i).isEmpty()) {
                int moved = Math.min(remaining.getMaxStackSize(), remaining.getCount());
                ItemStack placed = remaining.copy();
                placed.setCount(moved);
                slots.set(i, placed);
                remaining.shrink(moved);
            }
        }

        while (!remaining.isEmpty()) {
            int moved = Math.min(remaining.getMaxStackSize(), remaining.getCount());
            ItemStack placed = remaining.copy();
            placed.setCount(moved);
            slots.add(placed);
            remaining.shrink(moved);
        }

        setDirty();
        return remaining;
    }

    /** Host-only policy is enforced by the caller before using this method. */
    public boolean steal(UUID sourcePlayer, UUID destinationPlayer, int slot, int amount) {
        if (sourcePlayer.equals(destinationPlayer)) {
            return false;
        }
        ItemStack moved = take(sourcePlayer, slot, amount);
        if (moved.isEmpty()) {
            return false;
        }
        ItemStack remainder = insert(destinationPlayer, moved);
        if (!remainder.isEmpty()) {
            insert(sourcePlayer, remainder);
        }
        setDirty();
        return true;
    }

    /** Creates an independent copy; the original stack is never modified. */
    public boolean duplicate(UUID sourcePlayer, UUID destinationPlayer, int slot) {
        ItemStack original = getStack(sourcePlayer, slot);
        if (original.isEmpty() || !isAllowedStack(original)) {
            return false;
        }
        insert(destinationPlayer, original.copy());
        setDirty();
        return true;
    }

    private static boolean isAllowedStack(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return true;
        return !stack.is(ItemTags.WEAPON_ENCHANTABLE)
                && !stack.is(ItemTags.MELEE_WEAPON_ENCHANTABLE)
                && !stack.is(ItemTags.SWORDS)
                && !stack.is(ItemTags.AXES)
                && !stack.is(ItemTags.SPEARS)
                && !stack.is(ItemTags.BOW_ENCHANTABLE)
                && !stack.is(ItemTags.CROSSBOW_ENCHANTABLE)
                && !stack.is(ItemTags.TRIDENT_ENCHANTABLE)
                && !stack.is(ItemTags.MACE_ENCHANTABLE);
    }

    private List<ItemStack> getSlots(UUID playerId) {
        ensurePlayer(playerId);
        return inventories.get(playerId.toString());
    }
}
