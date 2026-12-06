package com.snowyrails.client.render;

import com.snowyrails.client.render.renderers.EngineModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;

public class EngineRenderer extends SRBlockEntityRenderer<BlockEntity> {
    public EngineRenderer(BlockEntityRendererProvider.Context ctx) {
        super(ctx, new EngineModel());
    }
}
