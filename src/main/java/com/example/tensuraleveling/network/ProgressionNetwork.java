package com.example.tensuraleveling.network;

import com.example.tensuraleveling.event.ProgressionEvents;
import com.example.tensuraleveling.progression.ModAttachments;
import com.example.tensuraleveling.progression.PlayerProgressData;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Registers the UI packets and handles all authoritative progression changes on the server. */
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
        // Always return the actual server values, including when the request was rejected.
        sendSnapshot(player);
    }

    public static void sendSnapshot(ServerPlayer player) {
        PlayerProgressData data = player.getData(ModAttachments.PLAYER_PROGRESS);
        PacketDistributor.sendToPlayer(player, ProgressSnapshotPayload.from(data));
    }

    private static void handleSnapshot(ProgressSnapshotPayload payload, IPayloadContext context) {
        // ClientProgressCache contains only the immutable data snapshot and no client-only game classes.
        // It is safe to load on a dedicated server, where this clientbound handler is never invoked.
        com.example.tensuraleveling.client.ClientProgressCache.accept(payload);
    }
}
