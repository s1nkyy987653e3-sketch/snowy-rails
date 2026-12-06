package com.snowyrails.train;

import com.mojang.blaze3d.vertex.PoseStack;
import com.snowyrails.client.render.renderers.StaticBlockRenderers;
import com.snowyrails.data.TrainSnapshotStore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Renders the whole train from the block snapshot, moved by the interpolated render X of the entity.
 *
 *  - {@link #shouldRender} always true (a 58 block body must never be culled by its centre),
 *  - normal blocks through {@code BlockRenderDispatcher.renderSingleBlock} with LIT / OPEN forced on,
 *  - interactive blocks (gauges, levers, engine, sofa, cargo, kitchen, bed) through their static
 *    renderModel so the moving train keeps its animated parts.
 */
public class TrainContraptionRenderer extends EntityRenderer<TrainContraptionEntity> {

    public TrainContraptionRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public boolean shouldRender(TrainContraptionEntity entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                double camX, double camY, double camZ) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(TrainContraptionEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(TrainContraptionEntity entity, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        TrainSnapshot snap = entity.getSnapshot();
        if (snap == null) snap = TrainSnapshotStore.getClient();
        if (snap == null) return;

        double renderX = entity.getRenderX(partialTick);
        double baseY = entity.getY();
        double baseZ = entity.getZ();

        BlockRenderDispatcher dispatcher = Minecraft.getInstance().getBlockRenderer();
        pose.pushPose();
        pose.translate(renderX, baseY, baseZ);

        for (TrainSnapshot.Entry e : snap.entries) {
            if (e.isEmpty()) continue;
            BlockState state = lit(e.renderState);
            pose.pushPose();
            pose.translate(e.x, e.y, e.z);
            if (e.interactive) {
                // gauges, levers, engine, sofa, cargo, kitchen, bed keep their animated parts
                StaticBlockRenderers.renderEntry(e, pose, buffers, packedLight, partialTick);
            } else if (state.getRenderShape() == RenderShape.MODEL) {
                dispatcher.renderSingleBlock(state, pose, buffers, packedLight,
                        net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,
                        net.minecraftforge.client.model.data.ModelData.EMPTY,
                        net.minecraft.client.renderer.ItemBlockRenderTypes.getChunkRenderType(state));
            }
            pose.popPose();
        }

        pose.popPose();
    }

    /** The moving train is always lit from inside: lamps are on, trapdoors are shut. */
    private static BlockState lit(BlockState state) {
        if (state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT)) {
            state = state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, true);
        }
        if (state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED)) {
            state = state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED, false);
        }
        if (state.getBlock() instanceof net.minecraft.world.level.block.TrapDoorBlock
                && state.hasProperty(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN)) {
            state = state.setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.OPEN, false);
        }
        return state;
    }
}
