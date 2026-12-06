package com.snowyrails.client.render;

import com.snowyrails.client.render.renderers.GaugeModel;
import com.snowyrails.registry.SRBlocks;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;

public class GaugePanelRenderer extends SRBlockEntityRenderer<BlockEntity> {
    public GaugePanelRenderer(BlockEntityRendererProvider.Context ctx) {
        super(ctx, new GaugeModel());
    }

    @Override
    public void render(BlockEntity be, float partialTick, com.mojang.blaze3d.vertex.PoseStack pose,
                       net.minecraft.client.renderer.MultiBufferSource buffers, int light, int overlay) {
        if (be instanceof com.snowyrails.block.entity.GaugePanelBlockEntity g) {
            com.snowyrails.block.entity.GaugePanelBlockEntity.clientTick(be.getLevel(), be.getBlockPos(), be.getBlockState(), g);
        }
        super.render(be, partialTick, pose, buffers, light, overlay);
    }
}
