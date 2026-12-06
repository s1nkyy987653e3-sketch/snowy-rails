package com.snowyrails.train;

import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.registry.SRBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Builds the 58 x 5 x 5 train out of real blocks at world start.
 *
 * Layout (local X, 0..57):
 *   0      buffer beam
 *   1..13  CARRIAGE 1: cab. levers at 4/6, gauge panel on the wall, engine door at 12
 *   14     coupler
 *   15..27 CARRIAGE 2: crates + the AURORA container (2x2x2 at 20..22)
 *   28     coupler
 *   29..43 CARRIAGE 3: kitchen (galley at 31..32), sofa at 39..42, cat on it
 *   44     coupler
 *   45..57 CARRIAGE 4: two beds (47..50), nightstand
 *
 * The carriages are joined by couplers, so the contraption is a single rigid body.
 */
public final class TrainBuilder {
    public static final int LEN = 58;

    private TrainBuilder() {}

    public static void buildTrain(ServerLevel level, RunData d, int x0) {
        int y = SRConfig.trainBaseY();
        int z = SRConfig.trainZ();

        // clear the volume first (the plain has trees/snow there, the floor stays at y)
        for (int lx = -2; lx < LEN + 2; lx++) {
            for (int ly = 1; ly < 7; ly++) {
                for (int lz = -3; lz <= 3; lz++) {
                    level.setBlock(new BlockPos(x0 + lx, y + ly, z + lz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }

        for (int car = 0; car < 4; car++) {
            int start = carStart(car);
            int end = carEnd(car);
            buildCarriage(level, x0, y, z, start, end, car);
        }
        // couplers: a ribbed bellows pipe the player can walk through
        for (int coupler : new int[]{14, 28, 44}) {
            for (int zz = -2; zz <= 2; zz++) {
                for (int ly = 0; ly <= 4; ly++) {
                    if (Math.abs(zz) <= 1 && ly >= 1 && ly <= 3) {
                        set(level, x0, y, z, coupler, ly, zz, Blocks.AIR.defaultBlockState());
                    } else if (ly == 0) {
                        set(level, x0, y, z, coupler, ly, zz, SRBlocks.TRAIN_FLOOR.get().defaultBlockState());
                    } else {
                        set(level, x0, y, z, coupler, ly, zz, SRBlocks.STEEL_PLATE.get().defaultBlockState());
                    }
                }
            }
            // lamp over the coupler so the corridor never goes fully dark
            set(level, x0, y, z, coupler, 3, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        // locomotive nose
        for (int zz = -2; zz <= 2; zz++) {
            for (int yy = 0; yy <= 3; yy++) {
                set(level, x0, y, z, 0, yy, zz, SRBlocks.SNOW_CUT_STEEL.get().defaultBlockState());
            }
        }

        // the cat goes to the sofa
        level.getEntitiesOfClass(com.snowyrails.entity.BlackCatEntity.class,
                new net.minecraft.world.phys.AABB(x0 - 16, y - 8, z - 16, x0 + LEN + 16, y + 16, z + 16))
                .forEach(net.minecraft.world.entity.Entity::discard);
        com.snowyrails.entity.BlackCatEntity.create(level, x0 + 41.5D, y + 1.0D, z + 0.5D);
    }

    public static int carStart(int car) {
        return switch (car) {
            case 0 -> 1;
            case 1 -> 15;
            case 2 -> 29;
            default -> 45;
        };
    }

    public static int carEnd(int car) {
        return switch (car) {
            case 0 -> 13;
            case 1 -> 27;
            case 2 -> 43;
            default -> LEN - 1;
        };
    }

    private static void buildCarriage(ServerLevel level, int x0, int y, int z, int s, int e, int car) {
        BlockState wall = SRBlocks.TRAIN_WALL.get().defaultBlockState();
        BlockState floor = SRBlocks.TRAIN_FLOOR.get().defaultBlockState();
        BlockState roof = SRBlocks.TRAIN_ROOF.get().defaultBlockState();
        BlockState glass = SRBlocks.FROSTED_GLASS.get().defaultBlockState();

        for (int lx = s; lx <= e; lx++) {
            for (int lz = -2; lz <= 2; lz++) {
                set(level, x0, y, z, lx, 0, lz, floor);
                boolean side = Math.abs(lz) == 2;
                // the couplers are open on the z sides so the train is one long corridor
                if (side && lx != s && lx != e) {
                    for (int ly = 1; ly <= 3; ly++) {
                        // window band: glass in the middle row every other block
                        boolean window = ly == 2 && Math.floorMod(lx, 2) == 1 && !isDoorBlock(lx, car);
                        set(level, x0, y, z, lx, ly, lz, window ? glass : wall);
                    }
                }
                set(level, x0, y, z, lx, 4, lz, roof);
            }

            // ceilings and lights
            if (Math.floorMod(lx, 3) == 0) {
                set(level, x0, y, z, lx, 3, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            }
        }

        // ---- interior props
        switch (car) {
            case 0 -> {
                // cab: gauges on the wall at x+2, levers at x+4 / x+6, coal scuttle.
                // control row at local z = -1, the walkway runs between z = 1 and the wall
                set(level, x0, y, z, 2, 2, -2, SRBlocks.GAUGE_PANEL.get().defaultBlockState()
                        .setValue(com.snowyrails.block.GaugePanelBlock.FACING, Direction.SOUTH));
                set(level, x0, y, z, 4, 1, -1, SRBlocks.LEVERS.get().defaultBlockState()
                        .setValue(com.snowyrails.block.LeversBlock.KIND, com.snowyrails.block.LeversBlock.Kind.THROTTLE)
                        .setValue(com.snowyrails.block.LeversBlock.FACING, Direction.SOUTH));
                set(level, x0, y, z, 6, 1, -1, SRBlocks.LEVERS.get().defaultBlockState()
                        .setValue(com.snowyrails.block.LeversBlock.KIND, com.snowyrails.block.LeversBlock.Kind.BRAKE)
                        .setValue(com.snowyrails.block.LeversBlock.FACING, Direction.SOUTH));
                set(level, x0, y, z, 9, 1, -1, SRBlocks.KITCHEN.get().defaultBlockState());
                // the engine sits behind a doorway in the cab's forward bulkhead
                set(level, x0, y, z, 12, 1, 2, SRBlocks.ENGINE_BLOCK.get().defaultBlockState());
                set(level, x0, y, z, 12, 2, 2, SRBlocks.STEEL_PLATE.get().defaultBlockState());
                set(level, x0, y, z, 13, 1, 2, Blocks.AIR.defaultBlockState());
                set(level, x0, y, z, 13, 2, 2, Blocks.AIR.defaultBlockState());
                // a coal bucket next to the engine door
                set(level, x0, y, z, 12, 1, 1, Blocks.BARREL.defaultBlockState());
            }
            case 1 -> {
                // crates + chests
                for (int lx : new int[]{16, 18, 25, 26}) {
                    set(level, x0, y, z, lx, 1, 1, Blocks.BARREL.defaultBlockState());
                    BlockEntity be = level.getBlockEntity(new BlockPos(x0 + lx, y + 1, z + 1));
                    if (be instanceof BarrelBlockEntity barrel) {
                        barrel.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 8));
                        barrel.setItem(1, new net.minecraft.world.item.ItemStack(com.snowyrails.registry.SRItems.CANNED_BEEF.get(), 2));
                    }
                }
                set(level, x0, y, z, 24, 1, -1, Blocks.CHEST.defaultBlockState());
                if (level.getBlockEntity(new BlockPos(x0 + 24, y + 1, z - 1)) instanceof ChestBlockEntity chest) {
                    chest.setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 5));
                    chest.setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL, 10));
                    chest.setItem(2, new net.minecraft.world.item.ItemStack(com.snowyrails.registry.SRItems.MEDKIT.get(), 1));
                }
                // AURORA: 2x2x2 welded into the middle
                for (int lx = 20; lx <= 21; lx++) {
                    for (int ly = 1; ly <= 2; ly++) {
                        for (int lz = -1; lz <= 0; lz++) {
                            boolean core = lx == 20 && ly == 1 && lz == -1;
                            set(level, x0, y, z, lx, ly, lz, SRBlocks.CARGO.get().defaultBlockState()
                                    .setValue(com.snowyrails.block.CargoBlock.CORE, core));
                        }
                    }
                }
                // snow chains on the wall
                set(level, x0, y, z, 17, 3, 2, Blocks.CHAIN.defaultBlockState());
            }
            case 2 -> {
                // galley
                set(level, x0, y, z, 31, 1, 1, SRBlocks.KITCHEN.get().defaultBlockState());
                set(level, x0, y, z, 32, 1, 1, Blocks.CRAFTING_TABLE.defaultBlockState());
                set(level, x0, y, z, 30, 1, -1, Blocks.BARREL.defaultBlockState());
                // sofa (red velour) at 39..42 along z=1, the cat sleeps at 41
                for (int lx = 39; lx <= 42; lx++) {
                    set(level, x0, y, z, lx, 1, 1, SRBlocks.SOFA.get().defaultBlockState());
                }
                // the warm lamp over the sofa, the samovar on the shelf
                set(level, x0, y, z, 40, 3, 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
                // poster: a bookshelf, the "dal'she tol'ko horoshee" wall
                set(level, x0, y, z, 35, 2, 2, Blocks.BOOKSHELF.defaultBlockState());
                set(level, x0, y, z, 36, 2, 2, Blocks.BOOKSHELF.defaultBlockState());
                // window curtains (red)
                set(level, x0, y, z, 34, 3, 2, Blocks.RED_WOOL.defaultBlockState());
                set(level, x0, y, z, 37, 3, 2, Blocks.RED_WOOL.defaultBlockState());
            }
            default -> {
                // two beds facing each other
                placeBed(level, x0, y, z, 47, -1);
                placeBed(level, x0, y, z, 50, 1);
                set(level, x0, y, z, 53, 1, 2, Blocks.BARREL.defaultBlockState());
                set(level, x0, y, z, 54, 2, -2, Blocks.BOOKSHELF.defaultBlockState());
                set(level, x0, y, z, 56, 3, 0, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
            }
        }
    }

    private static void placeBed(ServerLevel level, int x0, int y, int z, int lx, int lz) {
        // headboard block + the custom bed block next to it
        set(level, x0, y, z, lx, 1, lz, SRBlocks.BED_BLOCK.get().defaultBlockState());
        set(level, x0, y, z, lx + 1, 1, lz, Blocks.WHITE_WOOL.defaultBlockState());
        set(level, x0, y, z, lx, 1, lz - Integer.signum(lz), Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
    }

    private static boolean isDoorBlock(int lx, int car) {
        // the side doors of each carriage (2 blocks wide in the middle of the carriage)
        int s = carStart(car), e = carEnd(car);
        int mid = (s + e) / 2;
        return lx == mid || lx == mid + 1;
    }

    private static void set(ServerLevel level, int x0, int y, int z, int lx, int ly, int lz, BlockState state) {
        level.setBlock(new BlockPos(x0 + lx, y + ly, z + lz), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    /** The sofa spot in world coordinates (used by the cat and by disassembly). */
    public static double sofaX(RunData d) {
        return d.exactTrainX + 41.5D;
    }

    public static Block get(String id) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(id));
    }
}
