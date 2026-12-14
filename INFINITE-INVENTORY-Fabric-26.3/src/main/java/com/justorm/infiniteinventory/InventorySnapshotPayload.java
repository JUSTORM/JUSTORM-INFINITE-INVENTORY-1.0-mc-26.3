package com.justorm.infiniteinventory;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public record InventorySnapshotPayload(String target, String name, List<ItemStack> stacks, boolean host)
        implements CustomPacketPayload {
    public static final Type<InventorySnapshotPayload> TYPE =
            new Type<>(Identifier.fromNamespaceAndPath(InfiniteInventoryMod.MOD_ID, "inventory_snapshot"));

    public static final StreamCodec<RegistryFriendlyByteBuf, InventorySnapshotPayload> CODEC =
            StreamCodec.of(
                    (buf, payload) -> {
                        buf.writeUtf(payload.target(), 36);
                        buf.writeUtf(payload.name(), 64);
                        ItemStack.OPTIONAL_LIST_STREAM_CODEC.encode(buf, payload.stacks());
                        buf.writeBoolean(payload.host());
                    },
                    buf -> new InventorySnapshotPayload(
                            buf.readUtf(36),
                            buf.readUtf(64),
                            ItemStack.OPTIONAL_LIST_STREAM_CODEC.decode(buf),
                            buf.readBoolean()
                    )
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
