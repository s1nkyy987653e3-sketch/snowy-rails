package com.snowyrails.client.render.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.snowyrails.client.render.ModelParts;
import com.snowyrails.train.TrainSnapshot;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.state.BlockState;

/** Galley: dark wood counter, brass samovar with a little steam, enamel mug with the red star, tushonka cans. */
public class KitchenModel extends BlockModelRenderer {
    @Override
    public void render(BlockState state, TrainSnapshot.Entry entry, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        VertexConsumer vc = cutout(buffers);
        ModelParts.box(pose, vc, DARK_WOOD(), 0, 0, 0, 16, 13.0F, 8.0F, light, ModelParts.overlay(), 0.24F, 0.15F, 0.09F, 1.0F);
        ModelParts.box(pose, vc, WOOD(), 0, 13.0F, 0, 16, 1.2F, 8.5F, light, ModelParts.overlay(), 0.52F, 0.36F, 0.20F, 1.0F);
        // cabinet doors
        ModelParts.box(pose, vc, BLACK(), 1.0F, 2.0F, 7.6F, 6.0F, 9.0F, 0.3F, light, ModelParts.overlay(), 0.12F, 0.08F, 0.05F, 1.0F);
        ModelParts.box(pose, vc, BLACK(), 9.0F, 2.0F, 7.6F, 6.0F, 9.0F, 0.3F, light, ModelParts.overlay(), 0.12F, 0.08F, 0.05F, 1.0F);
        // samovar
        ModelParts.box(pose, vc, BRASS(), 2.6F, 14.2F, 2.0F, 4.0F, 5.0F, 4.0F, light, ModelParts.overlay(), 0.86F, 0.64F, 0.24F, 1.0F);
        ModelParts.box(pose, vc, COPPER(), 3.2F, 19.2F, 2.6F, 2.8F, 1.2F, 2.8F, light, ModelParts.overlay(), 0.72F, 0.42F, 0.18F, 1.0F);
        ModelParts.box(pose, vc, BRASS(), 4.2F, 20.4F, 3.6F, 1.0F, 1.0F, 1.0F, light, ModelParts.overlay(), 0.9F, 0.7F, 0.3F, 1.0F);
        // kettle
        ModelParts.box(pose, vc, IRON(), 9.6F, 14.2F, 1.6F, 3.4F, 2.8F, 3.4F, light, ModelParts.overlay(), 0.20F, 0.19F, 0.18F, 1.0F);
        ModelParts.box(pose, vc, IRON(), 12.9F, 15.4F, 2.8F, 1.6F, 0.8F, 1.0F, light, ModelParts.overlay(), 0.18F, 0.17F, 0.16F, 1.0F);
        // enamel mug with the red star (photo 1)
        ModelParts.box(pose, vc, WHITE(), 7.0F, 14.2F, 5.4F, 2.2F, 2.6F, 2.2F, light, ModelParts.overlay(), 0.92F, 0.92F, 0.90F, 1.0F);
        ModelParts.box(pose, vc, RED_CLOTH(), 7.5F, 15.2F, 7.55F, 1.2F, 1.2F, 0.2F, light, ModelParts.overlay(), 0.75F, 0.12F, 0.11F, 1.0F);
        // cans: tushonka (red) + shproty (dark)
        ModelParts.box(pose, vc, RED_CLOTH(), 13.0F, 14.2F, 4.4F, 2.2F, 1.8F, 2.2F, light, ModelParts.overlay(), 0.62F, 0.14F, 0.12F, 1.0F);
        ModelParts.box(pose, vc, STEEL(), 13.0F, 16.0F, 4.4F, 2.2F, 0.35F, 2.2F, light, ModelParts.overlay(), 0.55F, 0.55F, 0.57F, 1.0F);
        ModelParts.box(pose, vc, BLACK(), 11.6F, 14.2F, 6.0F, 1.9F, 1.1F, 1.9F, light, ModelParts.overlay(), 0.16F, 0.20F, 0.18F, 1.0F);
        // cutting board with bread (photo 1)
        ModelParts.box(pose, vc, WOOD(), 4.4F, 14.2F, 5.0F, 2.2F, 0.3F, 2.6F, light, ModelParts.overlay(), 0.58F, 0.40F, 0.22F, 1.0F);
    }
}
