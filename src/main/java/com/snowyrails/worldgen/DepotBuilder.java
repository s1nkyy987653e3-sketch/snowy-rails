package com.snowyrails.worldgen;

import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The giant wooden DEPOT: built on demand on the server thread when the run reaches the
 * last plan entry, then opened once the YETI dies. Warm light, a big log hangar, rails that
 * run inside, survivors and a hearth.
 */
public final class DepotBuilder {
    public static final int HALL_W = 44;   // z
    public static final int HALL_L = 74;   // x
    public static final int HALL_H = 17;

    private DepotBuilder() {}

    public static int depotX(RunData d) {
        int last = Math.max(0, d.stationPlan.length - 1);
        return StationSector.count() > last ? StationSector.stationX(last) : (int) d.exactTrainX + 800;
    }

    /** Persisted so the depot is never rebuilt twice on the same spot after a reload. */
    public static void ensureBuilt(ServerLevel level, RunData d) {
        if (d.depotBuilt) return;
        int x = depotX(d);
        int y = SRConfig.plainY() + 2;
        build(level, d, x, y);
        d.depotBuilt = true;
        d.setDirty();
    }

    private static void build(ServerLevel level, RunData d, int cx, int y) {
        int z0 = SRConfig.trainZ() - HALL_W / 2;
        int z1 = SRConfig.trainZ() + HALL_W / 2;
        int x0 = cx - 12;
        int x1 = cx + HALL_L - 12;

        // floor: warm cobble / dark planks with the rails running through the middle
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                Block floor = (Math.floorMod(x + z, 9) == 0) ? Blocks.STRIPPED_DARK_OAK_LOG
                        : (Math.floorMod(x * 3 + z, 11) == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.DARK_OAK_LOG);
                level.setBlock(new BlockPos(x, y - 1, z), floor.defaultBlockState(), Block.UPDATE_CLIENTS);
                for (int yy = y; yy <= y + HALL_H; yy++) {
                    level.setBlock(new BlockPos(x, yy, z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        // walls + roof
        for (int x = x0; x <= x1; x++) {
            for (int yy = y; yy <= y + HALL_H; yy++) {
                if (Math.floorMod(x, 3) == 0 || yy == y + HALL_H) {
                    level.setBlock(new BlockPos(x, yy, z0), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
                    level.setBlock(new BlockPos(x, yy, z1), Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            if (Math.floorMod(x, 5) == 0) {
                for (int z = z0; z <= z1; z += 4) {
                    level.setBlock(new BlockPos(x, y + HALL_H - 1, z), Blocks.SPRUCE_LOG.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
            for (int z = z0; z <= z1; z++) {
                level.setBlock(new BlockPos(x, y + HALL_H, z), Blocks.SPRUCE_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (Math.floorMod(x + z, 4) != 0) {
                    level.setBlock(new BlockPos(x, y + HALL_H + 1, z), Blocks.SNOW.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
            }
        }
        // entrance doors: a 5 wide gap at the west end over the rails
        for (int z = -3; z <= 3; z++) {
            for (int yy = y; yy <= y + 5; yy++) {
                level.setBlock(new BlockPos(x0, yy, SRConfig.trainZ() + z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        // warm light: lanterns in rows + a central hearth
        for (int x = x0 + 8; x <= x1 - 8; x += 9) {
            for (int z : new int[]{z0 + 4, z1 - 4}) {
                level.setBlock(new BlockPos(x, y + 6, z), Blocks.LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
            level.setBlock(new BlockPos(x, y + HALL_H - 2, SRConfig.trainZ()), Blocks.LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        BlockPos hearth = new BlockPos(x1 - 10, y, SRConfig.trainZ() + 12);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                level.setBlock(hearth.offset(dx, 0, dz), Blocks.CAMPFIRE.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                level.setBlock(hearth.offset(dx, 3, dz), Blocks.SPRUCE_PLANKS.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        // abandoned crates, a workbench row
        for (int i = 0; i < 12; i++) {
            BlockPos p = new BlockPos(x0 + 12 + i * 4, y, z1 - 3);
            level.setBlock(p, Blocks.BARREL.defaultBlockState(), Block.UPDATE_CLIENTS);
            if (i % 3 == 0) level.setBlock(p.offset(0, 1, 0), Blocks.CRAFTING_TABLE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        d.depotReached = false;
        d.setDirty();
    }

    /** Called when the yeti dies: lights the depot (more lanterns, a beacon-ish glow) and spawns survivors. */
    public static void openDepot(ServerLevel level, RunData d) {
        int x = depotX(d);
        int y = SRConfig.plainY() + 2;
        ensureBuilt(level, d);
        for (int i = 0; i < 6; i++) {
            BlockPos p = new BlockPos(x + 10 + i * 9, y + 1, SRConfig.trainZ() + (i % 2 == 0 ? 9 : -9));
            level.setBlock(p, Blocks.CAMPFIRE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        for (int i = 0; i < 5; i++) {
            com.snowyrails.entity.SurvivorEntity.spawnAt(level, x + 14 + i * 7, y + 1, SRConfig.trainZ() + 6 - i * 3, 180.0F);
        }
        // the gate: a 7 wide opening so the train can enter
        for (int z = -3; z <= 3; z++) {
            for (int yy = y; yy <= y + 6; yy++) {
                level.setBlock(new BlockPos(x - 12, yy, SRConfig.trainZ() + z), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        level.getServer().getPlayerList().broadcastSystemMessage(
                net.minecraft.network.chat.Component.translatable("snowyrails.msg.depot_open"), false);
        d.setDirty();
    }
}
