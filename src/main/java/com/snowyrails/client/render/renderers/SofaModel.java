package com.snowyrails.client.render.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.snowyrails.client.render.ModelParts;
import com.snowyrails.train.TrainSnapshot;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.state.BlockState;

/** Red velour sofa of carriage 3, with the plaid blanket and the moose cushion of photo 1. */
public class SofaModel extends BlockModelRenderer {
    @Override
    public void render(BlockState state, TrainSnapshot.Entry entry, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        VertexConsumer vc = cutout(buffers);
        // seat + back + arms
        ModelParts.box(pose, vc, RED_CLOTH(), 0.4F, 1.6F, 0.6F, 15.2F, 3.4F, 15.0F, light, ModelParts.overlay(), 0.55F, 0.16F, 0.16F, 1.0F);
        ModelParts.box(pose, vc, RED_CLOTH(), 0.4F, 5.0F, 12.6F, 15.2F, 6.0F, 3.4F, light, ModelParts.overlay(), 0.48F, 0.13F, 0.13F, 1.0F);
        ModelParts.box(pose, vc, RED_CLOTH(), 0.4F, 5.0F, 0.6F, 2.0F, 4.6F, 15.0F, light, ModelParts.overlay(), 0.50F, 0.14F, 0.14F, 1.0F);
        ModelParts.box(pose, vc, RED_CLOTH(), 13.6F, 5.0F, 0.6F, 2.0F, 4.6F, 15.0F, light, ModelParts.overlay(), 0.50F, 0.14F, 0.14F, 1.0F);
        // rounded seat cushions
        ModelParts.box(pose, vc, RED_CLOTH(), 2.6F, 4.4F, 1.4F, 10.6F, 1.4F, 11.4F, light, ModelParts.overlay(), 0.62F, 0.20F, 0.19F, 1.0F);
        // plaid blanket thrown over the arm (photo 1)
        ModelParts.box(pose, vc, WHITE(), 1.0F, 5.0F, 1.0F, 4.0F, 0.8F, 14.0F, light, ModelParts.overlay(), 0.58F, 0.42F, 0.30F, 1.0F);
        for (int i = 0; i < 5; i++) {
            ModelParts.box(pose, vc, BLACK(), 1.2F, 5.75F, 2.0F + i * 2.6F, 3.6F, 0.2F, 0.7F, light, ModelParts.overlay(), 0.20F, 0.09F, 0.04F, 0.9F);
        }
        // moose cushion
        ModelParts.box(pose, vc, WHITE(), 10.4F, 5.0F, 0.8F, 3.4F, 3.2F, 3.4F, light, ModelParts.overlay(), 0.70F, 0.64F, 0.52F, 1.0F);
        ModelParts.box(pose, vc, BLACK(), 11.1F, 6.0F, 4.2F, 2.0F, 1.2F, 0.25F, light, ModelParts.overlay(), 0.10F, 0.15F, 0.10F, 1.0F);
        // worn floor shadow strip
        ModelParts.box(pose, vc, BLACK(), 0.4F, 0.0F, 0.6F, 15.2F, 0.6F, 15.0F, light, ModelParts.overlay(), 0.14F, 0.09F, 0.07F, 0.55F);
        // springs under the seat
        ModelParts.box(pose, vc, IRON(), 2.0F, 0.6F, 2.0F, 12.0F, 1.0F, 12.0F, light, ModelParts.overlay(), 0.24F, 0.24F, 0.26F, 1.0F);
    }
}
