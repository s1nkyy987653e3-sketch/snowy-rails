package com.snowyrails.client.render;

import com.snowyrails.client.render.renderers.KitchenModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;

public class KitchenRenderer extends SRBlockEntityRenderer<BlockEntity> {
    public KitchenRenderer(BlockEntityRendererProvider.Context ctx) {
        super(ctx, new KitchenModel());
    }
}
