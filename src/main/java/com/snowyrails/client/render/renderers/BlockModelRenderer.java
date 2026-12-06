package com.snowyrails.client.render.renderers;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.snowyrails.client.render.ModelParts;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Base for every "static renderModel" of a block entity: a single vertex buffer over
 * a translucent-ish cutout render type so the pieces can glow without a second pass.
 */
public abstract class BlockModelRenderer {
    protected static TextureAtlasSprite IRON() { return ModelParts.sprite("block/iron_block"); }
    protected static TextureAtlasSprite GOLD() { return ModelParts.sprite("block/gold_block"); }
    protected static TextureAtlasSprite COPPER() { return ModelParts.sprite("block/copper_block"); }
    protected static TextureAtlasSprite DARK_WOOD() { return ModelParts.sprite("block/dark_oak_planks"); }
    protected static TextureAtlasSprite WOOD() { return ModelParts.sprite("block/spruce_planks"); }
    protected static TextureAtlasSprite RED_CLOTH() { return ModelParts.sprite("block/red_wool"); }
    protected static TextureAtlasSprite BLACK() { return ModelParts.sprite("block/black_concrete"); }
    protected static TextureAtlasSprite WHITE() { return ModelParts.sprite("block/white_wool"); }
    protected static TextureAtlasSprite GLASS() { return ModelParts.sprite("block/glass"); }
    protected static TextureAtlasSprite ICE() { return ModelParts.sprite("block/packed_ice"); }
    protected static TextureAtlasSprite LANTERN() { return ModelParts.sprite("block/lantern"); }
    protected static TextureAtlasSprite STEEL() { return ModelParts.sprite("block/polished_deepslate"); }
    protected static TextureAtlasSprite BRASS() { return ModelParts.sprite("block/waxed_exposed_copper_block"); }
    protected static TextureAtlasSprite SNOW() { return ModelParts.sprite("block/snow"); }

    /** One buffer for the whole train: RenderType.getBuffer keeps the builder alive between objects. */
    protected static VertexConsumer cutout(MultiBufferSource buffers) {
        return buffers.getBuffer(RenderType.entityCutoutNoCull(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS));
    }

    protected static VertexConsumer translucent(MultiBufferSource buffers) {
        return buffers.getBuffer(RenderType.translucent());
    }

    public abstract void render(BlockState state, com.snowyrails.train.TrainSnapshot.Entry entry,
                                PoseStack pose, MultiBufferSource buffers, int light, float partialTick);
}
