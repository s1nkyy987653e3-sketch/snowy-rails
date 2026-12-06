package com.snowyrails.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snowyrails.entity.YetiEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * YETI: 3.6 blocks of matted white fur, ice-blue glowing eyes, icicles on the shoulders.
 * Arms swing with the walk; the paw slams forward when the AoE attack fires.
 */
public class YetiRenderer extends EntityRenderer<YetiEntity> {
    private static final ResourceLocation TEX = new ResourceLocation("snowyrails", "textures/entity/yeti.png");

    public YetiRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 1.6F;
    }

    @Override
    public ResourceLocation getTextureLocation(YetiEntity entity) {
        return TEX;
    }

    @Override
    public void render(YetiEntity yeti, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180.0F - yaw));
        var vc = buffers.getBuffer(net.minecraft.client.renderer.RenderType.entityCutoutNoCull(TEX));
        TextureAtlasSprite fur = ModelParts.sprite("block/white_wool");
        TextureAtlasSprite ice = ModelParts.sprite("block/packed_ice");
        TextureAtlasSprite eye = ModelParts.sprite("block/light_blue_concrete");
        TextureAtlasSprite claw = ModelParts.sprite("block/blackstone");
        float age = yeti.tickCount + partialTick;
        float swing = Mth.sin(age * 0.18F) * 0.35F;

        // legs
        ModelParts.box(pose, vc, fur, -8.0F, 0.0F, -6.0F + swing * 8, 7.0F, 22.0F, 9.0F, light, ModelParts.overlay(), 0.86F, 0.88F, 0.90F, 1.0F);
        ModelParts.box(pose, vc, fur, 1.0F, 0.0F, -6.0F - swing * 8, 7.0F, 22.0F, 9.0F, light, ModelParts.overlay(), 0.84F, 0.86F, 0.88F, 1.0F);
        // torso
        ModelParts.box(pose, vc, fur, -10.0F, 20.0F, -7.0F, 20.0F, 24.0F, 14.0F, light, ModelParts.overlay(), 0.90F, 0.91F, 0.93F, 1.0F);
        // shoulders with icicles
        ModelParts.box(pose, vc, fur, -14.0F, 38.0F, -7.0F, 7.0F, 12.0F, 11.0F, light, ModelParts.overlay(), 0.88F, 0.89F, 0.92F, 1.0F);
        ModelParts.box(pose, vc, fur, 7.0F, 38.0F, -7.0F, 7.0F, 12.0F, 11.0F, light, ModelParts.overlay(), 0.88F, 0.89F, 0.92F, 1.0F);
        for (int i = 0; i < 4; i++) {
            ModelParts.box(pose, vc, ice, -13.0F + i * 2.4F, 48.0F, -6.0F, 1.0F, 3.0F + (i % 2) * 2.0F, 1.0F, ModelParts.glow(light), ModelParts.overlay(), 0.75F, 0.90F, 1.0F, 0.95F);
            ModelParts.box(pose, vc, ice, 7.6F + i * 2.4F, 48.0F, -6.0F, 1.0F, 2.5F + (i % 3) * 1.6F, 1.0F, ModelParts.glow(light), ModelParts.overlay(), 0.75F, 0.90F, 1.0F, 0.95F);
        }
        // head
        ModelParts.box(pose, vc, fur, -7.0F, 47.0F, -7.0F, 14.0F, 12.0F, 13.0F, light, ModelParts.overlay(), 0.92F, 0.93F, 0.95F, 1.0F);
        // brow ridge + eyes
        ModelParts.box(pose, vc, ice, -6.0F, 55.0F, -7.6F, 12.0F, 1.2F, 1.2F, light, ModelParts.overlay(), 0.62F, 0.80F, 0.92F, 1.0F);
        ModelParts.box(pose, vc, eye, -4.6F, 52.0F, -7.8F, 2.6F, 1.8F, 0.5F, ModelParts.glow(light), ModelParts.overlay(), 0.55F, 0.90F, 1.0F, 1.0F);
        ModelParts.box(pose, vc, eye, 2.0F, 52.0F, -7.8F, 2.6F, 1.8F, 0.5F, ModelParts.glow(light), ModelParts.overlay(), 0.55F, 0.90F, 1.0F, 1.0F);
        // maw
        ModelParts.box(pose, vc, claw, -3.0F, 48.6F, -7.7F, 6.0F, 2.4F, 0.6F, light, ModelParts.overlay(), 0.12F, 0.12F, 0.14F, 1.0F);
        for (int i = 0; i < 4; i++) {
            ModelParts.box(pose, vc, fur, -2.6F + i * 1.5F, 50.6F, -7.9F, 0.7F, 1.2F, 0.4F, ModelParts.glow(light), ModelParts.overlay(), 1.0F, 1.0F, 1.0F, 1.0F);
        }
        // arms + paws
        boolean slam = yeti.hurtTime > 0 || (yeti.tickCount % 120) < 8;
        float armFwd = slam ? -30.0F : 0.0F;
        pose.pushPose();
        pose.translate(-13.0F, 40.0F, 0.0F);
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(armFwd));
        ModelParts.box(pose, vc, fur, -6.0F, -24.0F, -5.0F, 7.0F, 26.0F, 9.0F, light, ModelParts.overlay(), 0.85F, 0.86F, 0.89F, 1.0F);
        ModelParts.box(pose, vc, claw, -6.5F, -28.0F, -6.0F, 8.0F, 5.0F, 11.0F, light, ModelParts.overlay(), 0.16F, 0.16F, 0.18F, 1.0F);
        pose.popPose();
        pose.pushPose();
        pose.translate(13.0F, 40.0F, 0.0F);
        pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees(armFwd));
        ModelParts.box(pose, vc, fur, -1.0F, -24.0F, -5.0F, 7.0F, 26.0F, 9.0F, light, ModelParts.overlay(), 0.85F, 0.86F, 0.89F, 1.0F);
        ModelParts.box(pose, vc, claw, -1.5F, -28.0F, -6.0F, 8.0F, 5.0F, 11.0F, light, ModelParts.overlay(), 0.16F, 0.16F, 0.18F, 1.0F);
        pose.popPose();
        // frost breath
        ModelParts.box(pose, vc, ice, -1.4F, 45.0F, -8.4F, 2.8F, 1.4F, 1.0F, ModelParts.glow(light), ModelParts.overlay(), 0.80F, 0.94F, 1.0F, 0.5F);
        pose.popPose();
        super.render(yeti, yaw, partialTick, pose, buffers, light);
    }
}
