package com.snowyrails.client.render.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.snowyrails.client.render.ModelParts;
import com.snowyrails.train.TrainSnapshot;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The two brass dials of photo 8:
 *  - left: coal, amber backlit dial, black coal icon, needle in "hours of fuel",
 *  - right: wear, milk-white dial with frost and a crack, red danger arc.
 *
 * Local units: 16 px = 1 block; the panel face sits at z = 16 (south facing wall).
 */
public class GaugeModel extends BlockModelRenderer {
    @Override
    public void render(BlockState state, TrainSnapshot.Entry entry, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        VertexConsumer vc = cutout(buffers);
        boolean coal = state.getValue(com.snowyrails.block.GaugePanelBlock.GAUGE) == com.snowyrails.block.GaugePanelBlock.Gauge.COAL;

        // rusty green backing plate, riveted
        ModelParts.box(pose, vc, STEEL(), 0, 0, 12.0F, 16, 16, 2.0F, light, ModelParts.overlay(), 0.30F, 0.46F, 0.32F, 0.95F);
        for (int i = 0; i < 4; i++) {
            float rx = (i % 2 == 0) ? 1.0F : 13.5F;
            float ry = (i < 2) ? 1.0F : 13.5F;
            ModelParts.box(pose, vc, IRON(), rx, ry, 14.0F, 1.3F, 1.3F, 1.4F, light, ModelParts.overlay(), 0.55F, 0.52F, 0.46F, 1.0F);
        }
        // brass bezel (ring of 8 segments)
        ModelParts.ring(pose, vc, BRASS(), 8.0F, 8.0F, 14.4F, 6.4F, 1.1F, light, 0.86F, 0.66F, 0.26F, 1.0F);
        // dial glass / face
        float faceGlow = coal ? 1.0F : 0.85F;
        ModelParts.box(pose, vc, coal ? GOLD : WHITE(), 2.6F, 2.6F, 14.55F, 10.8F, 10.8F, 0.35F,
                coal ? ModelParts.glow(light) : light, ModelParts.overlay(),
                coal ? 0.95F * faceGlow : 0.88F, coal ? 0.72F * faceGlow : 0.86F, coal ? 0.33F * faceGlow : 0.80F, 1.0F);
        // tick marks: 11 of them around the top half
        for (int i = 0; i <= 10; i++) {
            double a = Math.toRadians(200.0D - i * 22.0D);
            float tx = (float) (8.0F + Math.cos(a) * 4.3F);
            float ty = (float) (8.0F + Math.sin(a) * 4.3F);
            ModelParts.box(pose, vc, BLACK(), tx - 0.18F, ty - 0.18F, 14.95F, 0.36F, 0.36F, 0.2F, light, ModelParts.overlay(), 0.12F, 0.12F, 0.12F, 1.0F);
        }
        // red danger arc
        ModelParts.box(pose, vc, RED_CLOTH(), 2.2F, 5.0F, 14.9F, 1.2F, 5.4F, 0.2F, light, ModelParts.overlay(),
                coal ? 0.72F : 0.85F, 0.10F, 0.10F, 0.9F);
        // icon in the middle (coal lumps / cog)
        if (coal) {
            for (int i = 0; i < 5; i++) {
                float cx = 7.0F + (i % 3) * 1.4F;
                float cy = 7.2F + (i / 3) * 1.5F;
                ModelParts.box(pose, vc, BLACK(), cx, cy, 14.98F, 1.5F, 1.4F, 0.18F, light, ModelParts.overlay(), 0.10F, 0.10F, 0.10F, 1.0F);
            }
        } else {
            ModelParts.box(pose, vc, BLACK(), 6.5F, 6.5F, 14.98F, 3.2F, 3.2F, 0.18F, light, ModelParts.overlay(), 0.12F, 0.12F, 0.14F, 1.0F);
            for (int i = 0; i < 6; i++) {
                double a = Math.toRadians(i * 60.0D);
                ModelParts.box(pose, vc, BLACK(), 7.6F + (float) Math.cos(a) * 2.1F, 7.6F + (float) Math.sin(a) * 2.1F,
                        14.98F, 0.9F, 0.9F, 0.18F, light, ModelParts.overlay(), 0.12F, 0.12F, 0.14F, 1.0F);
            }
        }
        // frost on the wear glass
        if (!coal) {
            for (int i = 0; i < 7; i++) {
                float fx = 2.7F + (i * 1.7F) % 10.0F;
                float fy = 3.0F + (i * 2.9F) % 9.0F;
                ModelParts.box(pose, vc, ICE(), fx, fy, 15.0F, 1.6F, 0.35F, 0.15F, ModelParts.glow(light), ModelParts.overlay(), 0.78F, 0.90F, 1.0F, 0.55F);
            }
        }
        // needle + hub
        float value = readNeedle(entry, coal);
        double angle = Math.toRadians(200.0D - value * 220.0D);
        ModelParts.needle(pose, vc, BLACK(), 7.6F, 7.6F, 15.15F, 4.6F, 0.7F, angle, light, ModelParts.overlay(), 0.08F, 0.08F, 0.08F, 1.0F);
        ModelParts.box(pose, vc, BRASS(), 7.0F, 7.0F, 15.2F, 1.4F, 1.4F, 0.5F, light, ModelParts.overlay(), 0.8F, 0.6F, 0.24F, 1.0F);
        // glass highlight
        ModelParts.box(pose, vc, GLASS(), 3.2F, 3.2F, 15.4F, 4.0F, 9.0F, 0.1F, ModelParts.glow(light), ModelParts.overlay(), 0.9F, 0.95F, 1.0F, 0.13F);
    }

    private float readNeedle(TrainSnapshot.Entry entry, boolean coal) {
        // values are pushed by the block entity renderer through the static cache
        float fuel = com.snowyrails.client.render.NeedleCache.fuel;
        float wear = com.snowyrails.client.render.NeedleCache.wear;
        return coal ? fuel : wear;
    }
}
