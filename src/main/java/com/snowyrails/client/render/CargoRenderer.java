package com.snowyrails.client.render;

import com.snowyrails.client.render.renderers.CargoModel;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;

public class CargoRenderer extends SRBlockEntityRenderer<BlockEntity> {
    public CargoRenderer(BlockEntityRendererProvider.Context ctx) {
        super(ctx, new CargoModel());
    }
}
