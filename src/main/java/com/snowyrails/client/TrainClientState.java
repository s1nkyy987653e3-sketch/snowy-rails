package com.snowyrails.client;

import com.snowyrails.config.SRConfig;
import com.snowyrails.data.TrainSnapshotStore;
import com.snowyrails.network.EngineStatePacket;
import com.snowyrails.network.TrainBlocksPacket;
import com.snowyrails.network.TrainStatePacket;
import com.snowyrails.train.TrainSnapshot;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/**
 * Client cache of everything the train needs: exact X, velocity, block snapshot and engine state.
 * Since the contraption entity owns the movement, the cache is only used as a fallback while the
 * entity is not loaded yet (e.g. the first tick after a world join).
 */
public final class TrainClientState {
    public static double exactX = 0.0D;
    public static double prevExactX = 0.0D;
    public static float velocityBps = 0.0F;
    public static boolean assembled = false;
    public static int fuelTicks = 0;
    public static float wearPercent = 0.0F;
    public static boolean engineRunning = false;
    public static int cargoHp = 100;
    public static int cargoHpMax = 100;
    private static boolean radiusEnsured = false;

    private TrainClientState() {}

    public static void onTrainState(TrainStatePacket p) {
        prevExactX = exactX;
        exactX = p.exactX;
        velocityBps = p.velocityBps;
        assembled = p.assembled;
        var mc = Minecraft.getInstance();
        if (mc.level != null) {
            ensureEntityRadius(mc.level);
            var ent = findEntity(mc.level);
            if (ent != null) {
                ent.applyClientState(p.exactX, p.velocityBps, p.assembled);
            }
        }
    }

    public static void onTrainBlocks(TrainBlocksPacket p) {
        TrainSnapshot snap = TrainSnapshot.fromTag(p.snapshot);
        TrainSnapshotStore.setClient(snap);
        var mc = Minecraft.getInstance();
        if (mc.level != null) {
            var ent = findEntity(mc.level);
            if (ent != null) ent.setSnapshot(snap);
        }
    }

    public static void onEngineState(EngineStatePacket p) {
        fuelTicks = p.fuelTicks;
        wearPercent = p.wearPercent;
        engineRunning = p.running;
        cargoHp = p.cargoHp;
        com.snowyrails.client.render.NeedleCache.set(p.fuelTicks, p.wearPercent);
    }

    /** Obligatory on the client as well: 58 blocks of contraption must be tracked. */
    @SuppressWarnings("deprecation")   // client levels have no ChunkMap: the radius call is a no-op there
    public static void ensureEntityRadius(Level level) {
        if (radiusEnsured) return;
        try {
            level.increaseMaxEntityRadius(SRConfig.entityRadius());
            radiusEnsured = true;
        } catch (RuntimeException ignored) {
            // the level may not be ready yet, try again next tick
        }
    }

    @Nullable
    public static com.snowyrails.train.TrainContraptionEntity findEntity(Level level) {
        if (level == null) return null;
        // 1.20.1 has no entitiesForRendering(): query the entity getter around the known train X
        net.minecraft.world.phys.AABB box = new net.minecraft.world.phys.AABB(
                exactX - 32.0D, level.getMinBuildHeight(), -32.0D,
                exactX + 96.0D, level.getMaxBuildHeight(), 32.0D);
        for (net.minecraft.world.entity.Entity e : level.getEntities((net.minecraft.world.entity.Entity) null, box, e -> true)) {
            if (e instanceof com.snowyrails.train.TrainContraptionEntity t) return t;
        }
        return null;
    }

    public static void reset() {
        radiusEnsured = false;
        assembled = false;
        TrainSnapshotStore.clearClient();
    }
}
