package com.justorm.infiniteinventory;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Reglas de acceso autoritativas. Estas comprobaciones se ejecutan en el
 * servidor integrado del mundo; nunca se confía en una bandera enviada
 * por el cliente.
 */
public final class InventoryAuthority {
    private InventoryAuthority() {}

    public static boolean isHost(ServerPlayer actor) {
        MinecraftServer server = actor.level().getServer();
        if (server == null || !server.isSingleplayer()) return false;
        var owner = server.getSingleplayerProfile();
        return owner != null && owner.getId().equals(actor.getUUID());
    }

    public static List<ServerPlayer> connectedPlayers(ServerPlayer actor) {
        return new ArrayList<>(actor.level().getServer().getPlayerList().getPlayers());
    }

    public static boolean canOpen(ServerPlayer actor, UUID targetId) {
        return actor.getUUID().equals(targetId) || isHost(actor);
    }

    public static boolean hostSteal(ServerPlayer actor, UUID sourceId, int slot, int amount) {
        if (!isHost(actor) || sourceId.equals(actor.getUUID()) || amount < 1 || amount > 64) {
            return false;
        }
        ServerPlayer source = actor.level().getServer().getPlayerList().getPlayer(sourceId);
        if (source == null) return false;
        return PlayerInventoryData.get(actor.level().getServer())
                .steal(sourceId, actor.getUUID(), slot, amount);
    }

    public static boolean hostStealTo(ServerPlayer actor, UUID sourceId, UUID destinationId, int slot, int amount) {
        if (!isHost(actor) || sourceId.equals(actor.getUUID()) || amount < 1 || amount > 64
                || sourceId.equals(destinationId)) {
            return false;
        }
        var server = actor.level().getServer();
        if (server.getPlayerList().getPlayer(sourceId) == null
                || server.getPlayerList().getPlayer(destinationId) == null) {
            return false;
        }
        return PlayerInventoryData.get(server).steal(sourceId, destinationId, slot, amount);
    }

    public static boolean hostDuplicate(ServerPlayer actor, UUID sourceId, UUID destinationId, int slot) {
        if (!isHost(actor) || sourceId.equals(actor.getUUID())) {
            return false;
        }
        if (actor.level().getServer().getPlayerList().getPlayer(sourceId) == null
                || actor.level().getServer().getPlayerList().getPlayer(destinationId) == null) {
            return false;
        }
        return PlayerInventoryData.get(actor.level().getServer())
                .duplicate(sourceId, destinationId, slot);
    }

    public static boolean hostGive(ServerPlayer actor, UUID destinationId, ItemStack stack) {
        if (!isHost(actor) || stack.isEmpty() || stack.getCount() > stack.getMaxStackSize()) {
            return false;
        }
        ServerPlayer destination = actor.level().getServer().getPlayerList().getPlayer(destinationId);
        if (destination == null) return false;
        ItemStack remainder = PlayerInventoryData.get(actor.level().getServer())
                .insert(destinationId, stack.copy());
        return remainder.isEmpty();
    }
}
