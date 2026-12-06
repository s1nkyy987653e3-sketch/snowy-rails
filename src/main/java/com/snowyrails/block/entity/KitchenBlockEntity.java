package com.snowyrails.block.entity;

import com.snowyrails.registry.SRBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Samovar, shelf with tushonka cans and a kettle. */
public class KitchenBlockEntity extends BlockEntity {
    public KitchenBlockEntity(BlockPos pos, BlockState state) {
        super(SRBlockEntities.KITCHEN.get(), pos, state);
    }
}
