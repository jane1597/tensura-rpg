package com.example.tensuraleveling.network;

import com.example.tensuraleveling.event.ProgressionEvents;
import com.example.tensuraleveling.progression.ModAttachments;
import com.example.tensuraleveling.progression.PlayerProgressData;
import io.github.manasmods.tensura.util.SubordinateHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import java.util.UUID;

/** Registers player and subordinate RPG packets; all point allocation is validated server-side. */
public final class ProgressionNetwork {
    private static final String[] STATS = {
            "strength", "vitality", "agility", "potential", "defense", "intelligence", "magic"
    };

    private ProgressionNetwork() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(RequestProgressPayload.TYPE, RequestProgressPayload.STREAM_CODEC,
                ProgressionNetwork::handleRequest);
        registrar.playToServer(AllocateStatPayload.TYPE, AllocateStatPayload.STREAM_CODEC,
                ProgressionNetwork::handleAllocate);
        registrar.playToClient(ProgressSnapshotPayload.TYPE, ProgressSnapshotPayload.STREAM_CODEC,
                ProgressionNetwork::handleSnapshot);

        registrar.playToServer(AllocateSubordinateStatPayload.TYPE, AllocateSubordinateStatPayload.STREAM_CODEC,
                ProgressionNetwork::handleAllocateSubordinate);
        registrar.playToClient(SubordinateProgressSnapshotPayload.TYPE, SubordinateProgressSnapshotPayload.STREAM_CODEC,
                ProgressionNetwork::handleSubordinateSnapshot);
        registrar.playToClient(OpenSubordinateRpgPayload.TYPE, OpenSubordinateRpgPayload.STREAM_CODEC,
                ProgressionNetwork::handleOpenSubordinateRpg);
    }

    private static void handleRequest(RequestProgressPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            sendSnapshot(player);
        }
    }

    private static void handleAllocate(AllocateStatPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        int index = payload.statIndex();
        if (index >= 0 && index < STATS.length) {
            PlayerProgressData data = player.getData(ModAttachments.PLAYER_PROGRESS);
            if (data.spendPoints(STATS[index], 1)) {
                ProgressionEvents.applyStats(player, data);
            }
        }
        sendSnapshot(player);
    }

    private static void handleAllocateSubordinate(AllocateSubordinateStatPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer owner)) {
            return;
        }
        int index = payload.statIndex();
        if (index < 0 || index >= STATS.length || !(owner.level() instanceof ServerLevel level)) {
            return;
        }

        Entity selected = level.getEntity(payload.subordinateId());
        if (!(selected instanceof LivingEntity subordinate)
                || subordinate instanceof Player
                || !subordinate.isAlive()
                || subordinate.distanceToSqr(owner) > 1024.0D
                || !SubordinateHelper.isSubordinate(owner, subordinate)) {
            return;
        }

        PlayerProgressData data = subordinate.getData(ModAttachments.SUBORDINATE_PROGRESS);
        if (data.spendPoints(STATS[index], 1)) {
            ProgressionEvents.applyStats(subordinate, data);
        }
        sendSubordinateSnapshot(owner, subordinate, data);
    }

    public static void sendSnapshot(ServerPlayer player) {
        PlayerProgressData data = player.getData(ModAttachments.PLAYER_PROGRESS);
        PacketDistributor.sendToPlayer(player, ProgressSnapshotPayload.from(data));
    }

    public static void openSubordinateRpgMenu(ServerPlayer owner, LivingEntity subordinate) {
        if (subordinate instanceof Player || !subordinate.isAlive()
                || subordinate.distanceToSqr(owner) > 1024.0D
                || !SubordinateHelper.isSubordinate(owner, subordinate)) {
            return;
        }
        PlayerProgressData data = subordinate.getData(ModAttachments.SUBORDINATE_PROGRESS);
        ProgressionEvents.applyStats(subordinate, data);
        sendSubordinateSnapshot(owner, subordinate, data);
        PacketDistributor.sendToPlayer(owner, new OpenSubordinateRpgPayload(subordinate.getUUID()));
    }

    public static void sendSubordinateSnapshot(ServerPlayer owner, LivingEntity subordinate, PlayerProgressData data) {
        PacketDistributor.sendToPlayer(owner, SubordinateProgressSnapshotPayload.from(subordinate, data));
    }

    private static void handleSnapshot(ProgressSnapshotPayload payload, IPayloadContext context) {
        com.example.tensuraleveling.client.ClientProgressCache.accept(payload);
    }

    private static void handleSubordinateSnapshot(SubordinateProgressSnapshotPayload payload, IPayloadContext context) {
        context.enqueueWork(() ->
                com.example.tensuraleveling.client.ClientSubordinateProgressCache.accept(payload));
    }

    private static void handleOpenSubordinateRpg(OpenSubordinateRpgPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            net.minecraft.client.Minecraft.getInstance().setScreen(
                    new com.example.tensuraleveling.client.SubordinateProgressionScreen(payload.subordinateId()));
        });
    }
}
