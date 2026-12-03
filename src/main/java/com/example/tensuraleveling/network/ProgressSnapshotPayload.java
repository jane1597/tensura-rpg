package com.example.tensuraleveling.network;

import com.example.tensuraleveling.TensuraLeveling;
import com.example.tensuraleveling.progression.PlayerProgressData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** A compact, read-only copy of the player's server-side progression for the UI. */
public record ProgressSnapshotPayload(
        int level,
        long xp,
        long xpToNext,
        int unspentPoints,
        int strength,
        int vitality,
        int agility,
        int potential,
        int defense,
        int intelligence,
        int magic
) implements CustomPacketPayload {
    public static final Type<ProgressSnapshotPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TensuraLeveling.MOD_ID, "progress_snapshot"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ProgressSnapshotPayload> STREAM_CODEC =
            StreamCodec.of(ProgressSnapshotPayload::encode, ProgressSnapshotPayload::decode);

    public static ProgressSnapshotPayload from(PlayerProgressData data) {
        return new ProgressSnapshotPayload(
                data.getLevel(), data.getXp(), PlayerProgressData.xpToNextLevel(data.getLevel()),
                data.getUnspentPoints(), data.getStrength(), data.getVitality(), data.getAgility(),
                data.getPotential(), data.getDefense(), data.getIntelligence(), data.getMagic());
    }

    private static void encode(RegistryFriendlyByteBuf buffer, ProgressSnapshotPayload data) {
        buffer.writeVarInt(data.level);
        buffer.writeVarLong(data.xp);
        buffer.writeVarLong(data.xpToNext);
        buffer.writeVarInt(data.unspentPoints);
        buffer.writeVarInt(data.strength);
        buffer.writeVarInt(data.vitality);
        buffer.writeVarInt(data.agility);
        buffer.writeVarInt(data.potential);
        buffer.writeVarInt(data.defense);
        buffer.writeVarInt(data.intelligence);
        buffer.writeVarInt(data.magic);
    }

    private static ProgressSnapshotPayload decode(RegistryFriendlyByteBuf buffer) {
        return new ProgressSnapshotPayload(
                buffer.readVarInt(), buffer.readVarLong(), buffer.readVarLong(),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
