package com.snowyrails.worldgen;

import com.snowyrails.config.SRConfig;

import java.util.Random;

/**
 * The run plan: 4x L1 -> 4x L2 -> 4x L3 -> YETI -> DEPOT.
 * Level numbers: 1 = izba, 2 = khrushchyovka, 3 = city, 4 = yeti arena, 5 = depot.
 * The generator only *reads* the plan; gating happens in {@link com.snowyrails.data.RunData#effectiveStationLevel(int)}.
 */
public final class StationPlan {
    public static final int YETI = 4;
    public static final int DEPOT = 5;

    private StationPlan() {}

    public static int[] buildDefaultPlan(long worldSeed, int runSeedOffset) {
        int per = SRConfig.stationsPerTier();
        int[] plan = new int[per * 3 + 2];
        int k = 0;
        for (int i = 0; i < per; i++) plan[k++] = 1;
        for (int i = 0; i < per; i++) plan[k++] = 2;
        for (int i = 0; i < per; i++) plan[k++] = 3;
        plan[k++] = YETI;
        plan[k] = DEPOT;
        return plan;
    }

    /** Absolute X of station {@code index}: seed driven, but strictly monotonic. */
    public static int stationXFor(long worldSeed, int runSeedOffset, int[] plan, int index) {
        int x = SRConfig.trainStartX() + 200;
        for (int i = 0; i <= index; i++) {
            Random r = new Random(mix(worldSeed ^ (i * 0x9E3779B97F4A7C15L) ^ (runSeedOffset * 0x2545F4914F6CDD1DL)));
            int step = SRConfig.stationSpacingMin()
                    + (SRConfig.stationSpacingMax() > SRConfig.stationSpacingMin()
                        ? r.nextInt(SRConfig.stationSpacingMax() - SRConfig.stationSpacingMin() + 1) : 0);
            x += step;
        }
        return x;
    }

    /** Sector index for an X coordinate (needed for the deterministic station layout). */
    public static int sectorIndexFor(int[] stationXs, int wx) {
        int idx = 0;
        for (int i = 0; i < stationXs.length; i++) {
            if (wx >= stationXs[i]) idx = i;
        }
        return idx;
    }

    /** Sector index for an X coordinate, straight from the plan (cheap for the few chunks that need it). */
    public static int sectorIndexAt(long worldSeed, int runSeedOffset, int[] plan, int wx) {
        int idx = 0;
        for (int i = 0; i < plan.length; i++) {
            int sx = stationXFor(worldSeed, runSeedOffset, plan, i);
            if (wx >= sx) idx = i; else break;
        }
        return idx;
    }

    public static long sectorSeed(long worldSeed, int sectorIdx, int runSeedOffset) {
        return worldSeed ^ (sectorIdx * 0x9E3779B1L) ^ (runSeedOffset * 0x85EBCA77L);
    }

    public static long mix(long z) {
        z = (z ^ (z >>> 33)) * 0xff51afd7ed558ccdL;
        z = (z ^ (z >>> 33)) * 0xc4ceb9fe1a85ec53L;
        return z ^ (z >>> 33);
    }

}
