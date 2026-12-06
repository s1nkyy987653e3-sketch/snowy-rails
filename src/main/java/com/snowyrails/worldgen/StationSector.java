package com.snowyrails.worldgen;

import net.minecraft.server.MinecraftServer;

/**
 * Cheap, allocation free accessor for "which station is near this X" used by the
 * chunk generator (which must not touch SavedData from worker threads).
 * The plan itself is immutable during a run, so we cache it per server.
 */
public final class StationSector {
    private static long cachedSeed = Long.MIN_VALUE;
    private static int cachedOffset = Integer.MIN_VALUE;
    private static int[] cachedPlan = new int[0];
    private static int[] cachedXs = new int[0];

    private StationSector() {}

    /**
     * Best effort refresh from the live run data. Called from the server thread only
     * (chunk generation workers read the cached arrays).
     */
    public static int[] plan(MinecraftServer server) {
        int offset = 0;
        long seed = server.overworld().getSeed();
        try {
            var d = com.snowyrails.data.RunData.get(server);
            offset = d.runSeedOffset;
            if (d.worldSeed != 0L) seed = d.worldSeed;
            if (d.stationPlan.length > 0) refresh(seed, offset, d.stationPlan);
            else refresh(seed, offset, null);
        } catch (Throwable ignored) {
            // generator must never crash on data access
            refresh(seed, offset, null);
        }
        return cachedPlan;
    }

    /**
     * Chunk generator accessor: no SavedData touches, only the plan snapshot of the run.
     * {@code level} may be a worker-thread view, everything below is thread-safe.
     */
    public static int[] planFromLevel(net.minecraft.world.level.Level level) {
        try {
            // ChunkAccess#getLevel is a WorldGenRegion during generation: no server, no seed
            if (level instanceof net.minecraft.server.level.ServerLevel sl) return plan(sl.getServer());
        } catch (RuntimeException ignored) {
            // workers have no server access; fall through to the cache
        }
        if (cachedXs.length == 0) {
            // a worker cannot ask the level for a seed, so fall back to the cached one
            refresh(cachedSeed == Long.MIN_VALUE ? 0L : cachedSeed, 0, null);
        }
        return cachedPlan;
    }

    /** Snapshot copy so workers never see a half-updated array. */
    public static int[] xsSnapshot() {
        return cachedXs.clone();
    }

    /** The current plan array (immutable by contract: only refresh() replaces it). */
    public static int[] planSnapshotCached() {
        return cachedPlan;
    }

    /** The world seed the current plan was built with. */
    public static long seedSnapshot() {
        return cachedSeed;
    }

    public static synchronized void refresh(long worldSeed, int runSeedOffset, int[] planOrNull) {
        if (worldSeed == cachedSeed && runSeedOffset == cachedOffset && cachedXs.length > 0 && planOrNull == null) {
            return;
        }
        int[] plan = planOrNull != null ? planOrNull : StationPlan.buildDefaultPlan(worldSeed, runSeedOffset);
        if (worldSeed == cachedSeed && runSeedOffset == cachedOffset && cachedXs.length == plan.length) {
            return;
        }
        int[] xs = new int[plan.length];
        for (int i = 0; i < plan.length; i++) {
            xs[i] = StationPlan.stationXFor(worldSeed, runSeedOffset, plan, i);
        }
        cachedSeed = worldSeed;
        cachedOffset = runSeedOffset;
        cachedPlan = plan;
        cachedXs = xs;
    }

    public static int count() {
        return cachedXs.length;
    }

    public static int stationX(int index) {
        if (index < 0 || index >= cachedXs.length) return Integer.MAX_VALUE;
        return cachedXs[index];
    }

    public static int planLevel(int index) {
        if (index < 0 || index >= cachedPlan.length) return 1;
        return cachedPlan[index];
    }

    /** Nearest station index for a world X, or -1 when the X is far from every station. */
    public static int nearestStation(int wx) {
        int best = -1;
        int bestDist = Integer.MAX_VALUE;
        for (int i = 0; i < cachedXs.length; i++) {
            int d = Math.abs(cachedXs[i] - wx);
            if (d < bestDist) {
                bestDist = d;
                best = i;
            }
        }
        return bestDist <= 220 ? best : -1;
    }

    /** True when a world X lies inside the (flat) station corridor of that sector. */
    public static boolean inStationCorridor(int wx) {
        int idx = nearestStation(wx);
        if (idx < 0) return false;
        return Math.abs(cachedXs[idx] - wx) < 120;
    }
}
