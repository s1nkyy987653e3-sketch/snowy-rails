package com.snowyrails.block.entity;

import com.snowyrails.block.LeversBlock;
import com.snowyrails.registry.SRBlockEntities;
import com.snowyrails.registry.SRSounds;
import com.snowyrails.train.EngineController;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * One lever block, two variants (THROTTLE / BRAKE), 9 notches from idle to full.
 * Clicking the top half pushes the lever up, the bottom half pulls it down.
 */
public class LeversBlockEntity extends BlockEntity {
    public LeversBlockEntity(BlockPos pos, BlockState state) {
        super(SRBlockEntities.LEVERS.get(), pos, state);
    }

    public InteractionResult onPull(Level level, BlockPos pos, BlockState state, Player player) {
        int angle = state.getValue(LeversBlock.ANGLE);
        boolean up = player.getY() > pos.getY() + 0.55D;
        int next = Math.max(0, Math.min(8, angle + (up ? 1 : -1)));
        if (next == angle) return InteractionResult.CONSUME;
        level.setBlock(pos, state.setValue(LeversBlock.ANGLE, next), 2);
        float value = next / 8.0F;
        if (state.getValue(LeversBlock.KIND) == LeversBlock.Kind.THROTTLE) {
            EngineController.setThrottle(level, value);
        } else {
            EngineController.setBrake(level, value);
        }
        level.playSound(null, pos, SRSounds.ENGINE_IDLE.get(), SoundSource.BLOCKS, 0.35F, 0.6F + next * 0.06F);
        return InteractionResult.CONSUME;
    }
}
