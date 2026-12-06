package com.snowyrails.client.render;

import com.snowyrails.client.render.renderers.SofaModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;

public class SofaRenderer extends SRBlockEntityRenderer<BlockEntity> {
    public SofaRenderer(BlockEntityRendererProvider.Context ctx) {
        super(ctx, new SofaModel());
    }
}
