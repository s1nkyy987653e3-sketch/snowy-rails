package com.snowyrails.client.render.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snowyrails.registry.SRBlocks;
import com.snowyrails.train.TrainSnapshot;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.Block;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * The static {@code renderModel(...)} entry points of every interactive block, so the moving
 * train (one entity, no block entities in the world) still shows working gauges, levers,
 * the pulsing AURORA, the sofa, the samovar and the beds.
 *
 * The table is built lazily on first use (client thread only), never in a static initializer.
 */
public final class StaticBlockRenderers {
    private static Map<Block, BlockModelRenderer> byBlock;

    private StaticBlockRenderers() {}

    public static void renderEntry(TrainSnapshot.Entry e, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        if (e == null || e.state == null) return;
        BlockModelRenderer r = table().get(e.state.getBlock());
        if (r != null) r.render(e.state, e, pose, buffers, light, partialTick);
    }

    public static BlockModelRenderer forBlock(Block b) {
        return table().get(b);
    }

    private static Map<Block, BlockModelRenderer> table() {
        if (byBlock == null) {
            Map<Block, BlockModelRenderer> m = new IdentityHashMap<>();
            m.put(SRBlocks.GAUGE_PANEL.get(), new GaugeModel());
            m.put(SRBlocks.LEVERS.get(), new LeversModel());
            m.put(SRBlocks.ENGINE_BLOCK.get(), new EngineModel());
            m.put(SRBlocks.SOFA.get(), new SofaModel());
            m.put(SRBlocks.KITCHEN.get(), new KitchenModel());
            m.put(SRBlocks.BED_BLOCK.get(), new BedModel());
            m.put(SRBlocks.CARGO.get(), new CargoModel());
            byBlock = m;
        }
        return byBlock;
    }
}
