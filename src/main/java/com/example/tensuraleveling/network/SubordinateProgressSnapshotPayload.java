package com.example.tensuraleveling.network;

import com.example.tensuraleveling.TensuraLeveling;
import com.example.tensuraleveling.progression.PlayerProgressData;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import java.util.UUID;

/** Server-authoritative progression snapshot for one subordinate. */
public record SubordinateProgressSnapshotPayload(
        UUID subordinateId,
        String subordinateName,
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
    public static final Type<SubordinateProgressSnapshotPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(TensuraLeveling.MOD_ID, "subordinate_progress_snapshot"));

    public static final StreamCodec<RegistryFriendlyByteBuf, SubordinateProgressSnapshotPayload> STREAM_CODEC =
            StreamCodec.of(SubordinateProgressSnapshotPayload::encode, SubordinateProgressSnapshotPayload::decode);

    public static SubordinateProgressSnapshotPayload from(LivingEntity subordinate, PlayerProgressData data) {
        return new SubordinateProgressSnapshotPayload(
                subordinate.getUUID(), subordinate.getName().getString(),
                data.getLevel(), data.getXp(), PlayerProgressData.xpToNextLevel(data.getLevel()),
                data.getUnspentPoints(), data.getStrength(), data.getVitality(), data.getAgility(),
                data.getPotential(), data.getDefense(), data.getIntelligence(), data.getMagic());
    }

    private static void encode(RegistryFriendlyByteBuf buffer, SubordinateProgressSnapshotPayload data) {
        buffer.writeUUID(data.subordinateId);
        buffer.writeUtf(data.subordinateName, 256);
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

    private static SubordinateProgressSnapshotPayload decode(RegistryFriendlyByteBuf buffer) {
        return new SubordinateProgressSnapshotPayload(
                buffer.readUUID(), buffer.readUtf(256),
                buffer.readVarInt(), buffer.readVarLong(), buffer.readVarLong(),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readVarInt());
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
