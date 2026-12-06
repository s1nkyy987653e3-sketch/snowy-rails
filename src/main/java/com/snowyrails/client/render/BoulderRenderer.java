package com.snowyrails.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snowyrails.entity.BoulderEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

/** Ice boulder the yeti throws. */
public class BoulderRenderer extends EntityRenderer<BoulderEntity> {
    private static final ResourceLocation TEX = new ResourceLocation("snowyrails", "textures/entity/boulder.png");

    public BoulderRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.5F;
    }

    @Override
    public ResourceLocation getTextureLocation(BoulderEntity entity) {
        return TEX;
    }

    @Override
    public void render(BoulderEntity boulder, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        var vc = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(TEX));
        TextureAtlasSprite ice = ModelParts.sprite("block/packed_ice");
        pose.translate(0, 0.5, 0);
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees((boulder.tickCount + partialTick) * 12.0F));
        ModelParts.box(pose, vc, ice, -8, -8, -8, 16, 16, 16, light, ModelParts.overlay(), 0.85F, 0.95F, 1.0F, 1.0F);
        ModelParts.box(pose, vc, ice, -5, 5, -5, 10, 5, 10, light, ModelParts.overlay(), 0.95F, 1.0F, 1.0F, 0.9F);
        pose.popPose();
        super.render(boulder, yaw, partialTick, pose, buffers, light);
    }
}
