package com.example.tensuraleveling.network;

import com.example.tensuraleveling.TensuraLeveling;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/** Client request to spend one stat point on one identified subordinate. */
public record AllocateSubordinateStatPayload(UUID subordinateId, int statIndex) implements CustomPacketPayload {
    public static final Type<AllocateSubordinateStatPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TensuraLeveling.MOD_ID, "allocate_subordinate_stat"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AllocateSubordinateStatPayload> STREAM_CODEC =
            StreamCodec.of(AllocateSubordinateStatPayload::encode, AllocateSubordinateStatPayload::decode);

    private static void encode(RegistryFriendlyByteBuf buffer, AllocateSubordinateStatPayload payload) {
        buffer.writeUUID(payload.subordinateId);
        buffer.writeVarInt(payload.statIndex);
    }

    private static AllocateSubordinateStatPayload decode(RegistryFriendlyByteBuf buffer) {
        return new AllocateSubordinateStatPayload(buffer.readUUID(), buffer.readVarInt());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
