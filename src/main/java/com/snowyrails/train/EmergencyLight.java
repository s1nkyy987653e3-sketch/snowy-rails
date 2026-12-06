package com.snowyrails.train;

import com.snowyrails.data.RunData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The only visible sign of the engine state inside the train: the ceiling lanterns.
 * Engine running -> lit, stalled -> out. Nothing is announced, the light just dies.
 */
public final class EmergencyLight {
    private EmergencyLight() {}

    public static void apply(ServerLevel level, RunData d) {
        if (d.trainAssembled) return;                 // the contraption renderer forces LIT
        boolean on = d.engineRunning && d.fuelTicks > 0 && d.wearPercent < 100.0F;
        int x0 = (int) Math.round(d.exactTrainX);
        int baseY = com.snowyrails.config.SRConfig.trainBaseY();
        int zc = com.snowyrails.config.SRConfig.trainZ();
        for (int x = x0; x <= x0 + com.snowyrails.config.SRConfig.trainLength(); x++) {
            for (int y = baseY; y <= baseY + 4; y++) {
                for (int z = zc - 1; z <= zc + 1; z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState st = level.getBlockState(p);
                    // vanilla lanterns keep their own look: the emergency light only matters while
                    // the engine is dead, and there the contraption renderer shades them
                    if (st.getBlock() instanceof LanternBlock && st.hasProperty(BlockStateProperties.HANGING)
                            && st.hasProperty(BlockStateProperties.LIT) && st.getValue(BlockStateProperties.LIT) != on) {
                        level.setBlock(p, st.setValue(BlockStateProperties.LIT, on), 3);
                    }
                }
            }
        }
        // the gauge backlight is a block-entity property, so it is pushed to the clients too
        for (int x = x0; x <= x0 + com.snowyrails.config.SRConfig.trainLength(); x++) {
            for (int y = baseY; y <= baseY + 3; y++) {
                for (int z = zc - 1; z <= zc + 1; z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (level.getBlockState(p).is(com.snowyrails.registry.SRBlocks.GAUGE_PANEL.get())) {
                        level.sendBlockUpdated(p, level.getBlockState(p), level.getBlockState(p), 3);
                    }
                }
            }
        }
    }

    /** Kills every lantern light of the parked train (used when the run is lost). */
    public static void darken(ServerLevel level, RunData d) {
        boolean was = d.engineRunning;
        d.engineRunning = false;
        apply(level, d);
        d.engineRunning = was;
    }

    public static boolean emergencyLightOn(net.minecraft.world.level.Level level, BlockPos p) {
        var st = level.getBlockState(p);
        return st.getBlock() instanceof LanternBlock && st.hasProperty(BlockStateProperties.LIT)
                && st.getValue(BlockStateProperties.LIT);
    }
}
