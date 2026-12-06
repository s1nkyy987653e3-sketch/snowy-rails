package com.snowyrails.block.entity;

import com.snowyrails.registry.SRBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Keeps the "someone sat here / the cat sleeps here" flag for the model. */
public class SofaBlockEntity extends BlockEntity {
    private boolean occupied = false;
    private boolean catAsleep = true;

    public SofaBlockEntity(BlockPos pos, BlockState state) {
        super(SRBlockEntities.SOFA.get(), pos, state);
    }

    /** red velour of the reference photo */
    public DyeColor colour() { return DyeColor.RED; }

    public boolean isOccupied() { return occupied; }
    public boolean isCatAsleep() { return catAsleep; }
    public void setOccupied(boolean b) { this.occupied = b; setChanged(); }
    public void setCatAsleep(boolean b) { this.catAsleep = b; setChanged(); }
}
