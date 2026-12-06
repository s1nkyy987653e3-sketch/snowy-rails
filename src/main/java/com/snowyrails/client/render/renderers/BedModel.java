package com.snowyrails.client.render.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.snowyrails.client.render.ModelParts;
import com.snowyrails.train.TrainSnapshot;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.state.BlockState;

/** Carriage 4 bunk: iron frame, striped mattress and a thick knitted blanket. */
public class BedModel extends BlockModelRenderer {
    @Override
    public void render(BlockState state, TrainSnapshot.Entry entry, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        VertexConsumer vc = cutout(buffers);
        ModelParts.box(pose, vc, IRON(), 0.4F, 0, 0.4F, 15.2F, 1.6F, 15.2F, light, ModelParts.overlay(), 0.26F, 0.26F, 0.28F, 1.0F);
        ModelParts.box(pose, vc, WHITE(), 0.8F, 1.6F, 0.8F, 14.4F, 2.0F, 14.4F, light, ModelParts.overlay(), 0.84F, 0.82F, 0.76F, 1.0F);
        ModelParts.box(pose, vc, RED_CLOTH(), 0.8F, 3.6F, 0.8F, 14.4F, 0.9F, 9.0F, light, ModelParts.overlay(), 0.52F, 0.18F, 0.16F, 1.0F);
        ModelParts.box(pose, vc, WHITE(), 3.0F, 3.6F, 11.0F, 10.0F, 1.0F, 4.0F, light, ModelParts.overlay(), 0.90F, 0.88F, 0.82F, 1.0F);
        // headboard
        ModelParts.box(pose, vc, DARK_WOOD(), 0.4F, 4.5F, 13.6F, 15.2F, 5.0F, 1.4F, light, ModelParts.overlay(), 0.28F, 0.18F, 0.11F, 1.0F);
        // blanket pattern
        for (int i = 0; i < 4; i++) {
            ModelParts.box(pose, vc, BLACK(), 1.4F + i * 3.2F, 4.5F, 1.0F, 0.8F, 0.2F, 8.4F, light, ModelParts.overlay(), 0.20F, 0.10F, 0.06F, 0.9F);
        }
    }
}
