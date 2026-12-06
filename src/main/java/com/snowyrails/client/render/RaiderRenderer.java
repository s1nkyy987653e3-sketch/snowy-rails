package com.snowyrails.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snowyrails.entity.RaiderEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Bandit: quilted coat, fur hat, gas mask for rank 2/3, axe for the vandal. */
public class RaiderRenderer extends EntityRenderer<RaiderEntity> {
    private static final ResourceLocation TEX = new ResourceLocation("snowyrails", "textures/entity/raider.png");

    public RaiderRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0.4F;
    }

    @Override
    public ResourceLocation getTextureLocation(RaiderEntity entity) {
        return TEX;
    }

    @Override
    public void render(RaiderEntity raider, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F - yaw));
        var vc = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(TEX));
        TextureAtlasSprite coat = ModelParts.sprite(raider.isVandal() ? "block/brown_wool" : "block/gray_wool");
        TextureAtlasSprite fur = ModelParts.sprite("block/spruce_planks");
        TextureAtlasSprite metal = ModelParts.sprite("block/iron_block");
        TextureAtlasSprite mask = ModelParts.sprite("block/blackstone");
        int rank = raider.getRank();
        float walk = Mth.sin((raider.tickCount + partialTick) * 0.4F) * 0.25F;

        // legs
        ModelParts.box(pose, vc, fur, -3.2F, 0.0F, -1.4F + walk, 2.6F, 12.0F, 2.8F, light, ModelParts.overlay(), 0.34F, 0.26F, 0.18F, 1.0F);
        ModelParts.box(pose, vc, fur, 0.6F, 0.0F, -1.4F - walk, 2.6F, 12.0F, 2.8F, light, ModelParts.overlay(), 0.34F, 0.26F, 0.18F, 1.0F);
        // coat
        ModelParts.box(pose, vc, coat, -4.4F, 12.0F, -2.2F, 8.8F, 13.0F, 4.4F, light, ModelParts.overlay(), 0.30F, 0.28F, 0.26F, 1.0F);
        // belt
        ModelParts.box(pose, vc, metal, -4.4F, 15.0F, -2.35F, 8.8F, 1.2F, 4.7F, light, ModelParts.overlay(), 0.36F, 0.34F, 0.30F, 1.0F);
        // vest / chest plate for rank 3
        if (rank >= 3) {
            ModelParts.box(pose, vc, metal, -4.0F, 17.0F, -2.5F, 8.0F, 7.0F, 5.0F, light, ModelParts.overlay(), 0.45F, 0.46F, 0.48F, 1.0F);
        }
        // head
        ModelParts.box(pose, vc, fur, -2.6F, 25.0F, -2.2F, 5.2F, 5.2F, 4.6F, light, ModelParts.overlay(), 0.50F, 0.38F, 0.26F, 1.0F);
        // ushanka
        ModelParts.box(pose, vc, fur, -3.0F, 29.4F, -2.6F, 6.0F, 1.8F, 5.4F, light, ModelParts.overlay(), 0.28F, 0.20F, 0.13F, 1.0F);
        ModelParts.box(pose, vc, metal, -3.0F, 29.6F, -2.7F, 6.0F, 1.3F, 0.4F, light, ModelParts.overlay(), 0.62F, 0.15F, 0.12F, 1.0F);
        // gas mask for shooters
        if (rank >= 2) {
            ModelParts.box(pose, vc, mask, -2.4F, 26.0F, -2.7F, 4.8F, 3.4F, 1.2F, light, ModelParts.overlay(), 0.14F, 0.14F, 0.15F, 1.0F);
            ModelParts.box(pose, vc, metal, -1.2F, 25.6F, -3.1F, 2.4F, 1.6F, 0.9F, light, ModelParts.overlay(), 0.30F, 0.30F, 0.32F, 1.0F);
        }
        // arms + weapon
        ModelParts.box(pose, vc, coat, -6.4F, 17.0F, -1.6F, 2.4F, 9.0F, 2.6F, light, ModelParts.overlay(), 0.28F, 0.26F, 0.24F, 1.0F);
        ModelParts.box(pose, vc, coat, 4.0F, 17.0F, -1.6F, 2.4F, 9.0F, 2.6F, light, ModelParts.overlay(), 0.28F, 0.26F, 0.24F, 1.0F);
        if (raider.isVandal()) {
            // axe
            ModelParts.box(pose, vc, fur, 4.4F, 8.4F, -3.6F, 1.2F, 12.0F, 1.2F, light, ModelParts.overlay(), 0.36F, 0.24F, 0.14F, 1.0F);
            ModelParts.box(pose, vc, metal, 4.4F, 18.6F, -4.6F, 1.2F, 3.4F, 2.6F, light, ModelParts.overlay(), 0.55F, 0.56F, 0.58F, 1.0F);
        } else if (rank >= 2) {
            // pistol / rifle silhouette
            ModelParts.box(pose, vc, metal, 4.4F, 17.4F, -4.4F, 1.2F, 1.6F, rank >= 3 ? 9.0F : 4.0F, light, ModelParts.overlay(), 0.24F, 0.24F, 0.26F, 1.0F);
        }
        pose.popPose();
        super.render(raider, yaw, partialTick, pose, buffers, light);
    }
}
