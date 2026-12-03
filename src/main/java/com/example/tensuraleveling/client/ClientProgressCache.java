package com.example.tensuraleveling.client;

import com.example.tensuraleveling.network.ProgressSnapshotPayload;

/** Last server-confirmed data shown by the status screen. */
public final class ClientProgressCache {
    private static volatile ProgressSnapshotPayload current =
            new ProgressSnapshotPayload(1, 0L, 140L, 0, 0, 0, 0, 0, 0, 0, 0);

    private ClientProgressCache() {}

    public static void accept(ProgressSnapshotPayload snapshot) {
        current = snapshot;
    }

    public static ProgressSnapshotPayload current() {
        return current;
    }
}
