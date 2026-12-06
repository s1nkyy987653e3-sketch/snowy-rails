package com.snowyrails.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snowyrails.entity.SurvivorEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Depot survivor in a patched quilted coat, waving when the player talks to them. */
public class SurvivorRenderer extends EntityRenderer<SurvivorEntity> {
    private static final ResourceLocation TEX = new ResourceLocation("snowyrails", "textures/entity/survivor.png");

    public SurvivorRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.4F;
    }

    @Override
    public ResourceLocation getTextureLocation(SurvivorEntity entity) {
        return TEX;
    }

    @Override
    public void render(SurvivorEntity survivor, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F - yaw));
        var vc = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(TEX));
        TextureAtlasSprite coat = ModelParts.sprite("block/lime_wool");
        TextureAtlasSprite fur = ModelParts.sprite("block/spruce_planks");
        float walk = Mth.sin((survivor.tickCount + partialTick) * 0.4F) * 0.22F;
        float wave = survivor.wave(partialTick);

        ModelParts.box(pose, vc, fur, -3.2F, 0.0F, -1.4F + walk, 2.6F, 12.0F, 2.8F, light, ModelParts.overlay(), 0.34F, 0.28F, 0.20F, 1.0F);
        ModelParts.box(pose, vc, fur, 0.6F, 0.0F, -1.4F - walk, 2.6F, 12.0F, 2.8F, light, ModelParts.overlay(), 0.34F, 0.28F, 0.20F, 1.0F);
        ModelParts.box(pose, vc, coat, -4.4F, 12.0F, -2.2F, 8.8F, 13.0F, 4.4F, light, ModelParts.overlay(), 0.36F, 0.42F, 0.26F, 1.0F);
        // fur collar + hat
        ModelParts.box(pose, vc, fur, -4.8F, 23.0F, -2.6F, 9.6F, 2.0F, 5.2F, light, ModelParts.overlay(), 0.70F, 0.66F, 0.58F, 1.0F);
        ModelParts.box(pose, vc, fur, -2.8F, 25.0F, -2.2F, 5.6F, 5.4F, 4.6F, light, ModelParts.overlay(), 0.62F, 0.48F, 0.34F, 1.0F);
        ModelParts.box(pose, vc, coat, -3.2F, 29.6F, -2.6F, 6.4F, 2.0F, 5.4F, light, ModelParts.overlay(), 0.30F, 0.34F, 0.22F, 1.0F);
        // arms, one waving
        ModelParts.box(pose, vc, coat, -6.4F, 17.0F, -1.6F, 2.4F, 9.0F, 2.6F, light, ModelParts.overlay(), 0.34F, 0.40F, 0.24F, 1.0F);
        pose.pushPose();
        pose.translate(5.2F, 25.0F, 0.0F);
        pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(wave * 60.0F));
        ModelParts.box(pose, vc, coat, -1.2F, -9.0F, -1.2F, 2.4F, 9.0F, 2.6F, light, ModelParts.overlay(), 0.34F, 0.40F, 0.24F, 1.0F);
        pose.popPose();
        pose.popPose();
        super.render(survivor, yaw, partialTick, pose, buffers, light);
    }
}
