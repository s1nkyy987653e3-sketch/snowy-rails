package com.snowyrails.data;

import com.snowyrails.train.TrainSnapshot;
import net.minecraft.nbt.CompoundTag;

/**
 * Keeps the last assembled snapshot inside the RunData nbt so the train survives a restart
 * (and so the renderer can be fed again after a reload) without re-reading the world.
 */
public final class TrainSnapshotStore {
    private static TrainSnapshot clientCopy;

    private TrainSnapshotStore() {}

    public static void save(RunData d, TrainSnapshot snap) {
        if (snap == null) return;
        CompoundTag root = new CompoundTag();
        root.put("snap", snap.toTag());
        d.clientSnapshotTag = root;
        d.setDirty();
    }

    public static TrainSnapshot get(RunData d) {
        if (d.clientSnapshotTag == null || d.clientSnapshotTag.isEmpty()) return null;
        return TrainSnapshot.fromTag(d.clientSnapshotTag.getCompound("snap"));
    }

    // client cache: the snapshot shipped with TrainBlocksPacket
    public static void setClient(TrainSnapshot snap) { clientCopy = snap; }
    public static TrainSnapshot getClient() { return clientCopy; }
    public static boolean hasClient() { return clientCopy != null; }
    public static void clearClient() { clientCopy = null; }
}
