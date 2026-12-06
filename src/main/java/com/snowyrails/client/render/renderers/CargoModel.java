package com.snowyrails.client.render.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.snowyrails.client.render.ModelParts;
import com.snowyrails.train.TrainSnapshot;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * AURORA: a single block of the 2x2x2 welded container. The {core} cell renders the whole
 * container body plus the pulsing blue reactor window, so the 8 blocks never double up.
 */
public class CargoModel extends BlockModelRenderer {
    @Override
    public void render(BlockState state, TrainSnapshot.Entry entry, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        VertexConsumer vc = cutout(buffers);
        boolean core = state.getValue(com.snowyrails.block.CargoBlock.CORE);
        if (!core) {
            // the other 7 cells of the 2x2x2 welded block: only the outer skin, the core cell
            // draws the body and the reactor window so nothing is drawn twice
            return;
        }
        // body of the container: 2x2x2 blocks, so 32 px in every direction from the core corner
        ModelParts.box(pose, vc, COPPER(), 0, 0, 0, 32, 32, 32, light, ModelParts.overlay(), 0.38F, 0.23F, 0.14F, 1.0F);
        ModelParts.box(pose, vc, STEEL(), 0.6F, 0.6F, 0.6F, 30.8F, 30.8F, 30.8F, light, ModelParts.overlay(), 0.26F, 0.27F, 0.29F, 1.0F);
        // brass rivet rows on both visible long faces
        for (int i = 0; i < 6; i++) {
            for (int j = 0; j < 6; j++) {
                ModelParts.box(pose, vc, BRASS(), 2.0F + i * 5.2F, 2.0F + j * 5.2F, 31.9F, 1.0F, 1.0F, 0.4F, light, ModelParts.overlay(), 0.80F, 0.60F, 0.24F, 1.0F);
                ModelParts.box(pose, vc, BRASS(), 31.9F, 2.0F + j * 5.2F, 2.0F + j * 5.2F, 0.4F, 1.0F, 1.0F, light, ModelParts.overlay(), 0.80F, 0.60F, 0.24F, 1.0F);
            }
        }
        ModelParts.box(pose, vc, SNOW(), 0, 31.4F, 0, 32, 0.6F, 32, light, ModelParts.overlay(), 1.0F, 1.0F, 1.0F, 0.8F);
        // reactor window with the blue pulse
        float pulse = (float) ((Math.sin((com.snowyrails.client.render.NeedleCache.pulse + partialTick) * 0.12D) + 1.0D) * 0.5D);
        float glow = 0.55F + pulse * 0.45F;
        float cx = 16.0F, cy = 17.0F;
        ModelParts.box(pose, vc, BRASS(), cx - 9.0F, cy - 9.0F, 31.2F, 18.0F, 18.0F, 0.8F, light, ModelParts.overlay(), 0.82F, 0.62F, 0.26F, 1.0F);
        ModelParts.box(pose, vc, ICE(), cx - 7.5F, cy - 7.5F, 31.9F, 15.0F, 15.0F, 0.4F, ModelParts.glow(light), ModelParts.overlay(),
                0.30F * glow, 0.62F * glow, 1.0F * glow, 0.95F);
        ModelParts.box(pose, vc, WHITE(), cx - 4.5F, cy - 4.5F, 32.2F, 9.0F, 9.0F, 0.2F, ModelParts.glow(light), ModelParts.overlay(),
                0.55F, 0.85F, 1.0F, 0.55F + pulse * 0.35F);
        // stencilled "AURORA" stripe + hazard stripe
        ModelParts.box(pose, vc, GOLD(), 1.0F, 26.6F, 31.9F, 30.0F, 2.4F, 0.3F, light, ModelParts.overlay(), 0.85F, 0.72F, 0.30F, 1.0F);
        for (int i = 0; i < 10; i++) {
            ModelParts.box(pose, vc, BLACK(), 1.2F + i * 3.0F, 1.0F, 31.9F, 1.4F, 2.0F, 0.3F, light, ModelParts.overlay(), 0.10F, 0.10F, 0.10F, 1.0F);
        }
        // frost creeping on the steel
        for (int i = 0; i < 8; i++) {
            ModelParts.box(pose, vc, ICE(), 1.0F + (i * 3.3F) % 29.0F, 0.8F, 31.85F, 1.6F, 0.5F, 0.2F, ModelParts.glow(light), ModelParts.overlay(), 0.80F, 0.92F, 1.0F, 0.5F);
        }
    }
}
