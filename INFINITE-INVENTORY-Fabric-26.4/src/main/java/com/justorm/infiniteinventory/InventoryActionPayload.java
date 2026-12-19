package com.justorm.infiniteinventory;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** Solicitudes de acciones: el servidor valida todos los permisos. */
public record InventoryActionPayload(int action, String source, String destination, int slot, int amount)
        implements CustomPacketPayload {
    public static final Type<InventoryActionPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(InfiniteInventoryMod.MOD_ID, "inventory_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, InventoryActionPayload> CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeVarInt(payload.action());
                        buf.writeUtf(payload.source(), 36);
                        buf.writeUtf(payload.destination(), 36);
                        buf.writeVarInt(payload.slot());
                        buf.writeVarInt(payload.amount());
                    },
                    buf -> new InventoryActionPayload(
                            buf.readVarInt(),
                            buf.readUtf(36),
                            buf.readUtf(36),
                            buf.readVarInt(),
                            buf.readVarInt()
                    )
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
