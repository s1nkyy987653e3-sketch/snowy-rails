package com.snowyrails.client.render.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.snowyrails.client.render.ModelParts;
import com.snowyrails.train.TrainSnapshot;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.state.BlockState;

/** Brass lever in a riveted steel gate. Angle = 0..8 (block state), animated smoothly. */
public class LeversModel extends BlockModelRenderer {
    @Override
    public void render(BlockState state, TrainSnapshot.Entry entry, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        VertexConsumer vc = cutout(buffers);
        int angle = state.getValue(com.snowyrails.block.LeversBlock.ANGLE);
        boolean throttle = state.getValue(com.snowyrails.block.LeversBlock.KIND) == com.snowyrails.block.LeversBlock.Kind.THROTTLE;

        // base gate plate
        ModelParts.box(pose, vc, STEEL(), 2.0F, 0, 2.0F, 12.0F, 1.4F, 12.0F, light, ModelParts.overlay(), 0.34F, 0.36F, 0.38F, 1.0F);
        ModelParts.box(pose, vc, IRON(), 1.0F, 0, 1.0F, 14.0F, 0.6F, 14.0F, light, ModelParts.overlay(), 0.42F, 0.42F, 0.44F, 1.0F);
        // side cheeks
        ModelParts.box(pose, vc, IRON(), 3.0F, 1.4F, 3.0F, 1.6F, 4.2F, 10.0F, light, ModelParts.overlay(), 0.38F, 0.38F, 0.40F, 1.0F);
        ModelParts.box(pose, vc, IRON(), 11.4F, 1.4F, 3.0F, 1.6F, 4.2F, 10.0F, light, ModelParts.overlay(), 0.38F, 0.38F, 0.40F, 1.0F);
        // snow on the base
        ModelParts.box(pose, vc, SNOW(), 1.2F, 0.6F, 1.2F, 13.6F, 0.35F, 2.0F, light, ModelParts.overlay(), 1.0F, 1.0F, 1.0F, 0.9F);

        // the lever itself: pivot at the back, tilts from -50 deg (idle) to +50 (full)
        float tilt = -50.0F + angle * (100.0F / 8.0F);
        pose.pushPose();
        pose.translate(8.0F, 2.0F, 8.0F);
        pose.mulPose(Axis.XP.rotationDegrees(-tilt));
        // shaft
        ModelParts.box(pose, vc, BRASS(), -1.0F, 0, -1.0F, 2.0F, 9.5F, 2.0F, light, ModelParts.overlay(), 0.82F, 0.62F, 0.24F, 1.0F);
        // knob (wood, worn by hands)
        ModelParts.box(pose, vc, DARK_WOOD(), -1.8F, 9.3F, -1.8F, 3.6F, 3.0F, 3.6F, light, ModelParts.overlay(), 0.36F, 0.20F, 0.10F, 1.0F);
        ModelParts.box(pose, vc, BRASS(), -1.2F, 9.1F, -1.2F, 2.4F, 0.5F, 2.4F, light, ModelParts.overlay(), 0.86F, 0.66F, 0.26F, 1.0F);
        pose.popPose();

        // pivot bolt
        ModelParts.box(pose, vc, BRASS(), 7.0F, 1.6F, 7.0F, 2.0F, 2.0F, 2.0F, light, ModelParts.overlay(), 0.9F, 0.7F, 0.3F, 1.0F);
        // small engraved label plate (different tint for brake)
        ModelParts.box(pose, vc, throttle ? RED_CLOTH() : GOLD(), 4.0F, 1.0F, 12.6F, 8.0F, 3.0F, 0.6F, light, ModelParts.overlay(),
                throttle ? 0.72F : 0.95F, throttle ? 0.16F : 0.78F, 0.12F, 1.0F);
    }
}
