package com.snowyrails.train;

import com.snowyrails.registry.SRBlocks;
import net.minecraft.world.level.block.Block;

/** Blocks that keep a static renderModel while the train is one entity. */
public final class InteractiveBlocks {
    private InteractiveBlocks() {}

    public static boolean isInteractive(Block b) {
        return b == SRBlocks.GAUGE_PANEL.get()
                || b == SRBlocks.LEVERS.get()
                || b == SRBlocks.ENGINE_BLOCK.get()
                || b == SRBlocks.SOFA.get()
                || b == SRBlocks.KITCHEN.get()
                || b == SRBlocks.BED_BLOCK.get()
                || b == SRBlocks.CARGO.get();
    }
}
