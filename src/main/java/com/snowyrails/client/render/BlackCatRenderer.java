package com.snowyrails.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snowyrails.entity.BlackCatEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The black cat, all procedural: a curled sleeper on the sofa and a running pose with a
 * swinging tail. Yellow eyes on an emissive quad so they glow in the dark carriage.
 */
public class BlackCatRenderer extends EntityRenderer<BlackCatEntity> {
    private static final ResourceLocation TEX = new ResourceLocation("snowyrails", "textures/entity/black_cat.png");

    public BlackCatRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.25F;
    }

    @Override
    public ResourceLocation getTextureLocation(BlackCatEntity entity) {
        return TEX;
    }

    @Override
    public void render(BlackCatEntity cat, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        var vc = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(TEX));
        TextureAtlasSprite fur = com.snowyrails.client.render.ModelParts.sprite("block/black_concrete");
        TextureAtlasSprite eye = com.snowyrails.client.render.ModelParts.sprite("block/gold_block");
        boolean sleeping = cat.isSleeping();
        pose.translate(0, sleeping ? 0.0F : 0.05F, 0);

        float age = cat.tickCount + partialTick;
        if (sleeping) {
            // curled body: 3 stacked lumps + tucked tail
            com.snowyrails.client.render.ModelParts.box(pose, vc, fur, -3.5F, 0.0F, -2.5F, 7.0F, 3.2F, 5.0F, light, ModelParts.overlay(), 0.10F, 0.10F, 0.12F, 1.0F);
            com.snowyrails.client.render.ModelParts.box(pose, vc, fur, -2.5F, 2.6F, -3.6F, 5.0F, 2.6F, 4.0F, light, ModelParts.overlay(), 0.12F, 0.12F, 0.14F, 1.0F);
            com.snowyrails.client.render.ModelParts.box(pose, vc, fur, 2.0F, 0.4F, -3.0F, 3.6F, 1.6F, 1.6F, light, ModelParts.overlay(), 0.09F, 0.09F, 0.11F, 1.0F);
            // ears
            com.snowyrails.client.render.ModelParts.box(pose, vc, fur, -1.6F, 5.0F, -3.2F, 1.0F, 1.2F, 1.0F, light, ModelParts.overlay(), 0.11F, 0.11F, 0.13F, 1.0F);
            com.snowyrails.client.render.ModelParts.box(pose, vc, fur, 0.8F, 5.0F, -3.2F, 1.0F, 1.2F, 1.0F, light, ModelParts.overlay(), 0.11F, 0.11F, 0.13F, 1.0F);
            // yellow glowing eyes (closed = thin)
            com.snowyrails.client.render.ModelParts.box(pose, vc, eye, -1.4F, 3.8F, -3.75F, 0.9F, 0.35F, 0.2F, ModelParts.glow(light), ModelParts.overlay(), 1.0F, 0.85F, 0.15F, 1.0F);
            com.snowyrails.client.render.ModelParts.box(pose, vc, eye, 0.6F, 3.8F, -3.75F, 0.9F, 0.35F, 0.2F, ModelParts.glow(light), ModelParts.overlay(), 1.0F, 0.85F, 0.15F, 1.0F);
            // breathing
            float breath = Mth.sin(age * 0.08F) * 0.35F;
            com.snowyrails.client.render.ModelParts.box(pose, vc, fur, -1.0F, 4.6F + breath, -1.2F, 2.0F, 0.6F, 2.4F, light, ModelParts.overlay(), 0.13F, 0.13F, 0.15F, 0.8F);
        } else {
            float swing = Mth.sin(age * 0.5F) * 0.5F;
            // body
            com.snowyrails.client.render.ModelParts.box(pose, vc, fur, -3.0F, 3.0F, -1.6F, 6.4F, 3.0F, 3.2F, light, ModelParts.overlay(), 0.10F, 0.10F, 0.12F, 1.0F);
            // head
            com.snowyrails.client.render.ModelParts.box(pose, vc, fur, 2.6F, 4.0F, -1.6F, 3.0F, 2.8F, 3.2F, light, ModelParts.overlay(), 0.12F, 0.12F, 0.14F, 1.0F);
            com.snowyrails.client.render.ModelParts.box(pose, vc, fur, 3.0F, 6.2F, -1.1F, 0.9F, 1.2F, 0.9F, light, ModelParts.overlay(), 0.11F, 0.11F, 0.13F, 1.0F);
            com.snowyrails.client.render.ModelParts.box(pose, vc, fur, 4.6F, 6.2F, -1.1F, 0.9F, 1.2F, 0.9F, light, ModelParts.overlay(), 0.11F, 0.11F, 0.13F, 1.0F);
            com.snowyrails.client.render.ModelParts.box(pose, vc, eye, 5.5F, 5.1F, -0.9F, 0.3F, 0.8F, 0.7F, ModelParts.glow(light), ModelParts.overlay(), 1.0F, 0.85F, 0.15F, 1.0F);
            com.snowyrails.client.render.ModelParts.box(pose, vc, eye, 5.5F, 5.1F, 0.4F, 0.3F, 0.8F, 0.7F, ModelParts.glow(light), ModelParts.overlay(), 1.0F, 0.85F, 0.15F, 1.0F);
            // legs
            for (int i = 0; i < 4; i++) {
                float off = (i < 2) ? swing : -swing;
                float px = (i % 2 == 0) ? -2.4F : 2.4F;
                com.snowyrails.client.render.ModelParts.box(pose, vc, fur, px, 0.0F + Math.abs(off) * 0.6F, -1.4F + (i / 2) * 2.4F, 1.2F, 3.2F, 1.2F, light, ModelParts.overlay(), 0.09F, 0.09F, 0.11F, 1.0F);
            }
            // tail
            float tail = Mth.sin(age * 0.35F) * 1.2F;
            com.snowyrails.client.render.ModelParts.box(pose, vc, fur, -4.6F, 3.0F + tail, -0.5F, 1.0F, 1.0F, 5.0F, light, ModelParts.overlay(), 0.10F, 0.10F, 0.12F, 1.0F);
        }
        pose.popPose();
        super.render(cat, yaw, partialTick, pose, buffers, light);
    }
}
