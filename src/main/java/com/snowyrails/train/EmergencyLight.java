package com.snowyrails.train;

import com.snowyrails.data.RunData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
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
        for (int x = x0; x <= x0 + com.snowyrails.config.SRConfig.trainLength(); x++) {
            for (int y = com.snowyrails.config.SRConfig.trainBaseY(); y <= com.snowyrails.config.SRConfig.trainBaseY() + 4; y++) {
                for (int z = com.snowyrails.config.SRConfig.trainZ() - 2; z <= com.snowyrails.config.SRConfig.trainZ() + 2; z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState st = level.getBlockState(p);
                    if (st.getBlock() instanceof LanternBlock && st.hasProperty(BlockStateProperties.HANGING)) {
                        boolean lit = st.hasProperty(BlockStateProperties.LIT) ? st.getValue(BlockStateProperties.LIT) : true;
                        if (lit != on) {
                            level.setBlock(p, st.setValue(BlockStateProperties.LIT, on), 3);
                        }
                    }
                }
            }
        }
        // the gauges lose their backlight too
        for (int x = x0; x <= x0 + com.snowyrails.config.SRConfig.trainLength(); x++) {
            for (int y = com.snowyrails.config.SRConfig.trainBaseY(); y <= com.snowyrails.config.SRConfig.trainBaseY() + 3; y++) {
                for (int z = com.snowyrails.config.SRConfig.trainZ() - 2; z <= com.snowyrails.config.SRConfig.trainZ() + 2; z++) {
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

    public static boolean emergencyLightOn(ServerLevel level, BlockPos p) {
        return level.getBlockState(p).is(Blocks.LANTERN);
    }
}
