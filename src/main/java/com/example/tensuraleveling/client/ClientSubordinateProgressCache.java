package com.example.tensuraleveling.client;

import com.example.tensuraleveling.network.SubordinateProgressSnapshotPayload;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Client cache of server-confirmed stats for subordinate RPG screens. */
public final class ClientSubordinateProgressCache {
    private static final Map<UUID, SubordinateProgressSnapshotPayload> SNAPSHOTS = new ConcurrentHashMap<>();

    private ClientSubordinateProgressCache() {}

    public static void accept(SubordinateProgressSnapshotPayload snapshot) {
        SNAPSHOTS.put(snapshot.subordinateId(), snapshot);
    }

    public static SubordinateProgressSnapshotPayload get(UUID subordinateId) {
        return SNAPSHOTS.get(subordinateId);
    }
}
