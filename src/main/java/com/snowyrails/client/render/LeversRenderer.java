package com.snowyrails.client.render;

import com.snowyrails.client.render.renderers.LeversModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;

public class LeversRenderer extends SRBlockEntityRenderer<BlockEntity> {
    public LeversRenderer(BlockEntityRendererProvider.Context ctx) {
        super(ctx, new LeversModel());
    }
}
