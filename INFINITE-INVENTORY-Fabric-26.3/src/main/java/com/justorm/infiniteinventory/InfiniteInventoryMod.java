package com.justorm.infiniteinventory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;

import java.util.UUID;

public final class InfiniteInventoryMod implements ModInitializer {
    public static final String MOD_ID = "infinite_inventory";

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(InventoryActionPayload.TYPE, InventoryActionPayload.CODEC);

        ServerPlayNetworking.registerGlobalReceiver(InventoryActionPayload.TYPE, (payload, context) -> {
            var actor = context.player();
            boolean success = false;
            try {
                UUID source = UUID.fromString(payload.source());
                UUID destination = UUID.fromString(payload.destination());
                if (payload.action() == 1) {
                    success = InventoryAuthority.hostStealTo(actor, source, destination, payload.slot(), payload.amount());
                } else if (payload.action() == 2) {
                    success = InventoryAuthority.hostDuplicate(actor, source, destination, payload.slot());
                }
            } catch (IllegalArgumentException ignored) {
                // UUID inválido: la solicitud se rechaza sin tocar inventarios.
            }
            actor.sendSystemMessage(Component.literal(success
                    ? "INFINITE INVENTORY: acción realizada."
                    : "INFINITE INVENTORY: acción no permitida o jugador desconectado."));
        });

        ServerPlayerEvents.JOIN.register((handler, sender, server) ->
                PlayerInventoryData.get(server).ensurePlayer(handler.getUUID()));
    }
}
