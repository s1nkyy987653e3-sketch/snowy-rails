package com.snowyrails.worldgen;

import com.snowyrails.config.SRConfig;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkPos;

import java.util.ArrayList;
import java.util.List;

/**
 * Decides which station (and which stage of the run) the chunk generator has to stamp.
 *
 * Gating: a station of level 2 only appears once T2 was found, level 3 only after T3.
 * The generator runs on worker threads, so the answer comes from {@link StationSector}'s
 * immutable plan plus the tier that the server published into {@link #publishedTier}.
 */
public final class StationDecor {
    /** clothing tier the generator is allowed to build (0..3), published by the server thread. */
    public static volatile int publishedTier = 0;
    /** run seed offset, published by the server thread (ResetManager increments it). */
    public static volatile int publishedRunOffset = 0;

    private StationDecor() {}

    public static void publish(int tier, int runOffset) {
        publishedTier = tier;
        publishedRunOffset = runOffset;
    }

    /**
     * Chunk-safe builder. The plan and the seed are published by the server thread into
     * {@link StationSector}'s immutable snapshot, so a generation worker can call this.
     */
    public static List<GeneratorDecoration> build(ChunkPos cp) {
        List<GeneratorDecoration> out = new ArrayList<>(2);
        int[] plan = StationSector.planSnapshotCached();
        if (plan.length == 0) return out;
        long seed = StationSector.seedSnapshot();
        int runOffset = publishedRunOffset;
        for (int i = 0; i < plan.length; i++) {
            int sx = StationSector.stationX(i);
            if (cp.getMinBlockX() > sx + 170 || cp.getMaxBlockX() < sx - 170) continue;
            int levelPlan = plan[i];
            int tier = publishedTier;
            int levelEff = levelPlan;
            if (levelPlan == StationPlan.YETI && !(tier >= 3)) continue;
            if (levelPlan == StationPlan.DEPOT && !(tier >= 3)) continue;
            if (levelPlan >= 3 && tier < 3) levelEff = 2;
            if (levelPlan >= 2 && tier < 2) levelEff = 1;
            long structSeed = StationPlan.sectorSeed(seed, i, runOffset);
            if (levelEff == 1) {
                // two izbas, 15-25 blocks off the track, alternating sides
                for (int k = 0; k < 2; k++) {
                    int side = (k == 0) ? -1 : 1;
                    int dz = side * (15 + (int) Math.floorMod(structSeed >> (8 * k), 11));
                    int dx = (int) Math.floorMod(structSeed >> (11 + k), 12) - 6;
                    int ox = (int) Math.floorMod(structSeed >> (24 + k), 9) - 4;
                    int oz = (int) Math.floorMod(structSeed >> (28 + k), 9) - 4;
                    out.add(new IzbaDecoration(sx + dx + ox, dz + oz, levelEff, structSeed ^ (k * 0x51ED270BL), i * 4 + k));
                }
            } else if (levelEff == 2) {
                for (int k = 0; k < 2; k++) {
                    int side = (k == 0) ? -1 : 1;
                    int dz = side * (60 + (int) Math.floorMod(structSeed >> (8 * k), 31));
                    int dx = (int) Math.floorMod(structSeed >> (13 + k), 36) - 18;
                    out.add(new KhrushchyovkaDecoration(sx + dx, dz, levelEff, structSeed ^ (k * 0x2545F491L), i * 4 + k));
                }
            } else if (levelEff >= 3) {
                int n = 2 + (int) Math.floorMod(structSeed >> 40, 2);
                for (int k = 0; k < n; k++) {
                    int side = (k % 2 == 0) ? -1 : 1;
                    int dz = side * (100 + (int) Math.floorMod(structSeed >> (8 * k), 41));
                    int dx = (int) Math.floorMod(structSeed >> (16 + k), 60) - 30;
                    out.add(new KhrushchyovkaDecoration(sx + dx, dz, levelEff, structSeed ^ (k * 0x9E3779B1L), i * 4 + k));
                }
            }
        }
        return out;
    }

    /** Lobby: the flat starting area around the spawn point / train. */
    public static void stampLobby(ChunkAccess chunk) {
        int minX = chunk.getPos().getMinBlockX();
        int minZ = chunk.getPos().getMinBlockZ();
        int maxX = chunk.getPos().getMaxBlockX();
        int maxZ = chunk.getPos().getMaxBlockZ();
        int spawnX = SRConfig.trainStartX();
        int sea = SRConfig.plainY();
        int zc = SRConfig.trainZ();
        for (int x = minX; x <= maxX; x++) {
            if (Math.abs(x - spawnX) > 24) continue;
            for (int z = minZ; z <= maxZ; z++) {
                int absZ = Math.abs(z - zc);
                if (absZ <= 3) continue;
                if (absZ > 12) continue;
                var p = new net.minecraft.core.BlockPos.MutableBlockPos(x, sea + 1, z);
                if (Math.floorMod(x + z, 3) == 0) {
                    chunk.setBlockState(p, net.minecraft.world.level.block.Blocks.PACKED_ICE.defaultBlockState(), false);
                }
                chunk.setBlockState(p.set(x, sea + 2, z), net.minecraft.world.level.block.Blocks.SNOW.defaultBlockState(), false);
            }
        }
    }
}
