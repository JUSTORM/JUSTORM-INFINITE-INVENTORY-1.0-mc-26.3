package com.justorm.infiniteinventory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.minecraft.network.chat.Component;

public final class InfiniteInventoryMod implements ModInitializer {
    public static final String MOD_ID = "infinite_inventory";

    @Override
    public void onInitialize() {
        // La persistencia se mantiene en el SavedData del mundo, no en el cliente.
        // Esto permite que el mismo sistema funcione en un mundo individual o abierto a LAN.
        ServerPlayerEvents.JOIN.register((handler, sender, server) ->
                PlayerInventoryData.get(server).ensurePlayer(handler.getUUID()));
    }
}
