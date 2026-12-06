package com.snowyrails.worldgen;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;

/**
 * Level 2/3 station: 5 storey soviet panel block, 19 x 11 footprint, 2 stairwells,
 * 5 apartments per floor with an entrance hall. Concreted geometry only - the interior
 * doorways are cut in pass 2 and the loot is streamed by {@link StructurePopulator}.
 */
public class KhrushchyovkaDecoration extends GeneratorDecoration {
    public static final int W = 19;
    public static final int D = 11;
    public static final int FLOORS = 5;
    public static final int FLOOR_H = 3;
    public static final int APARTMENTS = 5;

    public KhrushchyovkaDecoration(int centerX, int centerZ, int level, long seed, int index) {
        super(centerX, centerZ, level, seed, index);
    }

    @Override
    public void decorate(ChunkAccess chunk, int minY, int sea) {
        int x0 = centerX - W / 2;
        int z0 = centerZ - D / 2;
        int y0 = sea + 2;
        int top = y0 + FLOORS * FLOOR_H;

        // ---------------------------------------------------------------- foundation + shell
        for (int x = x0 - 1; x <= x0 + W; x++) {
            for (int z = z0 - 1; z <= z0 + D; z++) {
                put(chunk, x, y0 - 1, z, STONE_BRICKS);
            }
        }
        for (int y = y0; y < top; y++) {
            for (int x = x0; x <= x0 + W - 1; x++) {
                for (int z = z0; z <= z0 + D - 1; z++) {
                    boolean edge = x == x0 || x == x0 + W - 1 || z == z0 || z == z0 + D - 1;
                    if (!edge) continue;
                    double n = pseudo(x + y * 3, z - y * 7);
                    put(chunk, x, y, z, n > 0.88 ? CRACKED_BRICKS : (y < y0 + 2 ? DEEPSLATE_BRICKS : STONE_BRICKS));
                }
            }
        }

        // ---------------------------------------------------------------- pass 2: clear every apartment + stairwell
        for (int floor = 0; floor < FLOORS; floor++) {
            int fy = y0 + floor * FLOOR_H;
            for (int x = x0 + 1; x < x0 + W - 1; x++) {
                for (int z = z0 + 1; z < z0 + D - 1; z++) {
                    for (int y = fy; y < fy + FLOOR_H; y++) {
                        put(chunk, x, y, z, Blocks.AIR.defaultBlockState());
                    }
                }
            }
            // floor slab
            for (int x = x0 + 1; x < x0 + W - 1; x++) {
                for (int z = z0 + 1; z < z0 + D - 1; z++) {
                    put(chunk, x, fy - 1, z, (Math.floorMod(x + z, 5) == 0) ? DARK_OAK_PLANKS : SPRUCE_PLANKS);
                }
            }
        }

        // ---------------------------------------------------------------- pass 3: partitions + doorways (2 blocks deep)
        for (int floor = 0; floor < FLOORS; floor++) {
            int fy = y0 + floor * FLOOR_H;
            // corridor along z = z0 + 5, apartments north and south of it
            int corridorZ = z0 + 5;
            for (int x = x0 + 1; x < x0 + W - 1; x++) {
                if (Math.floorMod(x - x0, 4) == 0) {
                    // partition wall
                    for (int y = fy; y < fy + FLOOR_H; y++) {
                        put(chunk, x, y, z0 + 1, STONE_BRICKS);
                        put(chunk, x, y, z0 + D - 2, STONE_BRICKS);
                    }
                    // doorway cut 2 blocks into both neighbouring rooms
                    for (int k = 0; k < 2; k++) {
                        put(chunk, x, fy, z0 + 1 + k, Blocks.AIR.defaultBlockState());
                        put(chunk, x, fy + 1, z0 + 1 + k, Blocks.AIR.defaultBlockState());
                        put(chunk, x, fy, z0 + D - 2 - k, Blocks.AIR.defaultBlockState());
                        put(chunk, x, fy + 1, z0 + D - 2 - k, Blocks.AIR.defaultBlockState());
                    }
                    // doorways from the corridor into the two rows
                    put(chunk, x, fy, corridorZ - 1, Blocks.AIR.defaultBlockState());
                    put(chunk, x, fy + 1, corridorZ - 1, Blocks.AIR.defaultBlockState());
                    put(chunk, x, fy, corridorZ + 1, Blocks.AIR.defaultBlockState());
                    put(chunk, x, fy + 1, corridorZ + 1, Blocks.AIR.defaultBlockState());
                }
            }
            // corridor walls (with doorways every 4 blocks, cut 2 deep)
            for (int x = x0 + 2; x < x0 + W - 2; x++) {
                for (int y = fy; y < fy + FLOOR_H; y++) {
                    put(chunk, x, y, corridorZ, (Math.floorMod(x, 4) == 0) ? Blocks.AIR.defaultBlockState() : SPRUCE_PLANKS);
                }
            }
            // windows on the long facades every 3 blocks, one block of snow lip outside
            for (int x = x0 + 3; x < x0 + W - 2; x += 3) {
                put(chunk, x, fy + 1, z0, GLASS);
                put(chunk, x, fy + 1, z0 + D - 1, GLASS);
            }
            // stairwell lights
            put(chunk, x0 + 2, fy + 2, corridorZ, Blocks.LANTERN.defaultBlockState());
            put(chunk, x0 + W - 3, fy + 2, corridorZ, Blocks.LANTERN.defaultBlockState());
        }

        // ---------------------------------------------------------------- entrance + roof
        int doorZ = z0 + 5;
        for (int y = y0; y < y0 + 2; y++) {
            put(chunk, x0, y, doorZ, Blocks.AIR.defaultBlockState());
            put(chunk, x0 + 1, y, doorZ, Blocks.AIR.defaultBlockState());
            put(chunk, x0 + 2, y, doorZ, Blocks.AIR.defaultBlockState());
        }
        put(chunk, x0, y0 + 2, doorZ + 1, LAMP_STATE);
        for (int x = x0; x <= x0 + W - 1; x++) {
            for (int z = z0; z <= z0 + D - 1; z++) {
                put(chunk, x, top, z, (Math.floorMod(x * 3 + z, 7) == 0) ? ICE : SNOW);
                if (Math.floorMod(x + z, 3) != 0) put(chunk, x, top + 1, z, SNOW_LAYER);
            }
        }
        // icicles hanging off the roof edge
        for (int x = x0; x <= x0 + W - 1; x += 2) {
            put(chunk, x, top - 1, z0, Blocks.ICE.defaultBlockState());
            put(chunk, x + 1, top - 1, z0 + D - 1, Blocks.ICE.defaultBlockState());
        }
    }

    private static final net.minecraft.world.level.block.state.BlockState LAMP_STATE = Blocks.LANTERN.defaultBlockState();

    private double pseudo(int x, int z) {
        long h = (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL) ^ seed;
        return Math.floorMod(StationPlan.mix(h), 1000) / 1000.0D;
    }
}
