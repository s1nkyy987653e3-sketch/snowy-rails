package com.snowyrails.block.entity;

import com.snowyrails.registry.SRBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Carriage 4 bed: custom model, respawn anchor of the run. */
public class BedBlockEntity extends BlockEntity {
    public BedBlockEntity(BlockPos pos, BlockState state) {
        super(SRBlockEntities.BED.get(), pos, state);
    }
}
