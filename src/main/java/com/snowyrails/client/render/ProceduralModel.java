package com.snowyrails.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * Base of the procedural entity models: a pose + a single cutout buffer.
 * Everything is built from {@link ModelParts#box}; the animation lives in {@code setupAnim}.
 */
public abstract class ProceduralModel<T extends net.minecraft.world.entity.Entity> {
    protected PoseStack pose;
    protected VertexConsumer vc;
    protected int light;
    protected float partialTick;

    public void prepare(PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        this.pose = pose;
        this.light = light;
        this.partialTick = partialTick;
        this.vc = buffers.getBuffer(RenderType.entityCutoutNoCull(texture()));
    }

    public abstract ResourceLocation texture();

    public abstract void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                                   float netHeadYaw, float headPitch);
}
