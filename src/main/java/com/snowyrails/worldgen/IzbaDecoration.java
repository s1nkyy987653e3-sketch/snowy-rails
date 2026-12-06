package com.snowyrails.worldgen;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Level 1 station: a small log izba 15-25 blocks off the rails.
 * 11 x 10 footprint, one warm room, a stove, a porch, a lantern over the door.
 * Interiors are cut in pass 2 (clear) and pass 3 (doorways + furnishing).
 */
public class IzbaDecoration extends GeneratorDecoration {
    private static final int W = 11;   // X
    private static final int D = 10;   // Z
    private static final int H = 4;    // interior height

    public IzbaDecoration(int centerX, int centerZ, int level, long seed, int index) {
        super(centerX, centerZ, level, seed, index);
    }

    @Override
    public void decorate(ChunkAccess chunk, int minY, int sea) {
        int x0 = centerX - W / 2;
        int z0 = centerZ - D / 2;
        int y0 = sea + 2;                 // ground level (snow top is sea+1)
        int porchX = x0 - 2;              // door faces the rails (west, -X)

        // ---------------------------------------------------------------- pass 1: shell
        for (int x = x0; x < x0 + W; x++) {
            for (int z = z0; z < z0 + D; z++) {
                boolean edge = x == x0 || x == x0 + W - 1 || z == z0 || z == z0 + D - 1;
                int h = H + ((Math.floorMod(x * 7 + z * 13, 3) == 0) ? 1 : 0);
                if (edge) {
                    for (int y = y0 - 1; y < y0 + h; y++) {
                        double n = pseudo(x * 3 + y, z * 5 - y);
                        BlockState st = n > 0.82 ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState() : SPRUCE_LOG;
                        put(chunk, x, y, z, st);
                    }
                } else {
                    put(chunk, x, y0 - 1, z, SPRUCE_PLANKS);
                }
            }
        }

        // ---------------------------------------------------------------- pass 2: clear rooms
        for (int x = x0 + 1; x < x0 + W - 1; x++) {
            for (int z = z0 + 1; z < z0 + D - 1; z++) {
                for (int y = y0; y < y0 + H + 1; y++) {
                    put(chunk, x, y, z, Blocks.AIR.defaultBlockState());
                }
            }
        }

        // ---------------------------------------------------------------- pass 3: openings + furnishing
        // door in the west wall, 2 blocks high, cut 2 blocks into the room
        put(chunk, x0, y0, centerZ, Blocks.AIR.defaultBlockState());
        put(chunk, x0, y0 + 1, centerZ, Blocks.AIR.defaultBlockState());
        put(chunk, x0 + 1, y0, centerZ, Blocks.AIR.defaultBlockState());
        put(chunk, x0 + 2, y0, centerZ, Blocks.AIR.defaultBlockState());
        put(chunk, x0 + 1, y0 + 1, centerZ, Blocks.AIR.defaultBlockState());
        put(chunk, x0 + 2, y0 + 1, centerZ, Blocks.AIR.defaultBlockState());
        // windows (2x1) on both long walls
        for (int z = z0 + 3; z <= z0 + 5; z++) {
            put(chunk, x0, y0 + 2, z, GLASS);
            put(chunk, x0 + W - 1, y0 + 2, z, GLASS);
            put(chunk, x0 + W - 1, y0 + 3, z, SNOW_LAYER);
        }
        // stove in the north-east corner (warm light)
        put(chunk, x0 + W - 3, y0, z0 + 2, Blocks.FURNACE.defaultBlockState());
        put(chunk, x0 + W - 3, y0 + 1, z0 + 2, Blocks.BRICK_WALL.defaultBlockState());
        put(chunk, x0 + W - 3, y0 + 2, z0 + 2, Blocks.BRICK_WALL.defaultBlockState());
        put(chunk, x0 + W - 3, y0 + 3, z0 + 2, Blocks.LANTERN.defaultBlockState());
        // a bench, a bed, a barrel, a rug
        put(chunk, x0 + 4, y0, z0 + D - 3, Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
        put(chunk, x0 + 2, y0, z0 + D - 2, Blocks.RED_BED.defaultBlockState());
        put(chunk, x0 + 2, y0, z0 + D - 3, Blocks.RED_BED.defaultBlockState());
        put(chunk, x0 + 1, y0, z0 + 2, BARREL);
        put(chunk, x0 + 6, y0 + 1, z0 + 5, Blocks.IRON_BLOCK.defaultBlockState());
        // porch: planks + 2 steps + lantern
        for (int x = porchX; x < x0; x++) {
            for (int z = centerZ - 1; z <= centerZ + 1; z++) {
                put(chunk, x, y0 - 1, z, SPRUCE_PLANKS);
            }
        }
        put(chunk, x0 - 1, y0, centerZ - 1, Blocks.SPRUCE_FENCE.defaultBlockState());
        put(chunk, x0 - 1, y0, centerZ + 1, Blocks.SPRUCE_FENCE.defaultBlockState());
        put(chunk, x0, y0 + 2, centerZ, LAMP_STATE);
        // roof + snow cap
        for (int x = x0 - 1; x <= x0 + W; x++) {
            for (int z = z0 - 1; z <= z0 + D; z++) {
                put(chunk, x, y0 + H + 1, z, SPRUCE_PLANKS);
                if (Math.floorMod(x + z, 2) == 0) put(chunk, x, y0 + H + 2, z, SNOW_LAYER);
            }
        }
        // footprint snow clearance so the hut never floats on a snow lip
        for (int x = x0 - 2; x <= x0 + W + 1; x++) {
            for (int z = z0 - 1; z <= z0 + D; z++) {
                if (pseudo(x, z) > 0.7) put(chunk, x, y0 + 2, z, SNOW_LAYER);
            }
        }
    }

    private static final BlockState LAMP_STATE = Blocks.LANTERN.defaultBlockState();

    private double pseudo(int x, int z) {
        long h = (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL) ^ seed;
        return Math.floorMod(StationPlan.mix(h), 1000) / 1000.0D;
    }
}
