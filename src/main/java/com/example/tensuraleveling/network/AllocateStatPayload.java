package com.example.tensuraleveling.network;

import com.example.tensuraleveling.TensuraLeveling;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Sends only a stat index; the server validates and spends the point. */
public record AllocateStatPayload(int statIndex) implements CustomPacketPayload {
    public static final Type<AllocateStatPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TensuraLeveling.MOD_ID, "allocate_stat"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AllocateStatPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> buffer.writeVarInt(payload.statIndex()),
                    buffer -> new AllocateStatPayload(buffer.readVarInt())
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
