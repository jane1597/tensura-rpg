package com.example.tensuraleveling.network;

import com.example.tensuraleveling.TensuraLeveling;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/** Opens the RPG panel for the subordinate already selected through Thought Communication. */
public record OpenSubordinateRpgPayload(UUID subordinateId) implements CustomPacketPayload {
    public static final Type<OpenSubordinateRpgPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TensuraLeveling.MOD_ID, "open_subordinate_rpg"));

    public static final StreamCodec<RegistryFriendlyByteBuf, OpenSubordinateRpgPayload> STREAM_CODEC =
            StreamCodec.of(
                    (buffer, payload) -> buffer.writeUUID(payload.subordinateId),
                    buffer -> new OpenSubordinateRpgPayload(buffer.readUUID()));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
