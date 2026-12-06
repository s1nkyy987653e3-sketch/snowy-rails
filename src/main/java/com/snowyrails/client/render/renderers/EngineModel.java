package com.snowyrails.client.render.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.snowyrails.client.render.ModelParts;
import com.snowyrails.train.TrainSnapshot;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.block.state.BlockState;

/** The radiator block: cast iron engine with a glowing firebox grate, gauges and brass pipes. */
public class EngineModel extends BlockModelRenderer {
    @Override
    public void render(BlockState state, TrainSnapshot.Entry entry, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        VertexConsumer vc = cutout(buffers);
        boolean running = com.snowyrails.client.render.NeedleCache.fuel > 0.0F
                && com.snowyrails.client.TrainClientState.engineRunning;

        // cast iron body with riveting blocks
        ModelParts.box(pose, vc, STEEL(), 1.0F, 0, 1.0F, 14.0F, 13.0F, 14.0F, light, ModelParts.overlay(), 0.22F, 0.23F, 0.24F, 1.0F);
        ModelParts.box(pose, vc, IRON(), 0.5F, 0, 0.5F, 15.0F, 1.4F, 15.0F, light, ModelParts.overlay(), 0.30F, 0.31F, 0.33F, 1.0F);
        // rust streaks
        ModelParts.box(pose, vc, COPPER(), 1.2F, 1.4F, 14.0F, 3.0F, 9.0F, 0.5F, light, ModelParts.overlay(), 0.48F, 0.26F, 0.14F, 0.85F);
        ModelParts.box(pose, vc, COPPER(), 11.0F, 3.0F, 14.0F, 2.4F, 7.0F, 0.5F, light, ModelParts.overlay(), 0.42F, 0.22F, 0.12F, 0.8F);
        // firebox grate (glows when running)
        ModelParts.box(pose, vc, BRASS(), 4.0F, 2.0F, 14.2F, 8.0F, 6.0F, 0.8F, light, ModelParts.overlay(), 0.55F, 0.38F, 0.12F, 1.0F);
        ModelParts.box(pose, vc, running ? GOLD() : BLACK(), 4.6F, 2.6F, 14.8F, 6.8F, 4.8F, 0.5F,
                running ? ModelParts.glow(light) : light, ModelParts.overlay(),
                running ? 1.0F : 0.12F, running ? 0.55F : 0.11F, running ? 0.14F : 0.10F, 1.0F);
        // grate bars
        for (int i = 0; i < 5; i++) {
            ModelParts.box(pose, vc, IRON(), 4.8F + i * 1.4F, 2.6F, 15.1F, 0.4F, 4.8F, 0.3F, light, ModelParts.overlay(), 0.16F, 0.16F, 0.16F, 1.0F);
        }
        // exhaust + brass pipes
        ModelParts.box(pose, vc, BRASS(), 6.0F, 13.0F, 6.0F, 4.0F, 3.0F, 4.0F, light, ModelParts.overlay(), 0.72F, 0.54F, 0.22F, 1.0F);
        ModelParts.box(pose, vc, BRASS(), 1.0F, 9.0F, 12.0F, 2.0F, 2.0F, 3.0F, light, ModelParts.overlay(), 0.78F, 0.58F, 0.24F, 1.0F);
        ModelParts.box(pose, vc, IRON(), 13.0F, 9.0F, 12.0F, 2.0F, 2.0F, 3.0F, light, ModelParts.overlay(), 0.36F, 0.36F, 0.38F, 1.0F);
        // pressure valve wheel
        ModelParts.box(pose, vc, BRASS(), 11.4F, 10.6F, 2.0F, 2.6F, 2.6F, 1.0F, light, ModelParts.overlay(), 0.82F, 0.62F, 0.26F, 1.0F);
        // snow crust on top edges
        ModelParts.box(pose, vc, SNOW(), 1.0F, 13.0F, 1.0F, 14.0F, 0.4F, 2.0F, light, ModelParts.overlay(), 1.0F, 1.0F, 1.0F, 0.85F);
        // coal scuttle
        ModelParts.box(pose, vc, BLACK(), 12.2F, 0.2F, 12.2F, 3.2F, 2.2F, 3.2F, light, ModelParts.overlay(), 0.10F, 0.10F, 0.11F, 1.0F);
    }
}
