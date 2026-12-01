package com.example.tensuraleveling.network;

import com.example.tensuraleveling.TensuraLeveling;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Client asks the server for the latest authoritative progression data. */
public record RequestProgressPayload() implements CustomPacketPayload {
    public static final Type<RequestProgressPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TensuraLeveling.MOD_ID, "request_progress"));

    public static final StreamCodec<RegistryFriendlyByteBuf, RequestProgressPayload> STREAM_CODEC =
            StreamCodec.of((buffer, payload) -> {}, buffer -> new RequestProgressPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
