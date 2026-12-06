package com.snowyrails.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snowyrails.client.render.renderers.BlockModelRenderer;
import com.snowyrails.client.render.renderers.StaticBlockRenderers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * One generic block entity renderer for all interactive blocks: it looks up the static model
 * by the block and draws it. The exact same model is used by the train contraption renderer.
 */
public class SRBlockEntityRenderer<T extends BlockEntity> implements BlockEntityRenderer<T> {
    private final BlockModelRenderer model;

    public SRBlockEntityRenderer(BlockEntityRendererProvider.Context ctx, BlockModelRenderer model) {
        this.model = model;
    }

    @Override
    public void render(T be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        var state = be.getBlockState();
        model.render(state, null, pose, buffers, light, partialTick);
        pose.popPose();
    }
}
