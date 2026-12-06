package com.snowyrails.block;

import com.snowyrails.block.entity.EngineBlockEntity;
import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * The diesel/heater block. Right click with coal to fuel, with iron to repair, hold 4 s to restart.
 * The emergency light of the whole train is bound to "engineRunning".
 */
public class EngineBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

    public EngineBlock(Properties props) {
        super(props);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
        RunData d = RunData.get(level);
        var stack = player.getItemInHand(hand);
        if (stack.is(net.minecraft.world.item.Items.COAL) || stack.is(net.minecraft.world.item.Items.CHARCOAL)) {
            // one coal burns 90 s regardless of what is already in the firebox
            int before = d.fuelTicks;
            if (before > SRConfig.fuelTicksPerCoal() * 60) return InteractionResult.CONSUME;
            stack.shrink(1);
            d.fuelTicks += SRConfig.fuelTicksPerCoal();
            d.setDirty();
            level.playSound(null, pos, com.snowyrails.registry.SRSounds.ENGINE_START.get(), SoundSource.BLOCKS, 0.6F, 0.8F);
            return InteractionResult.CONSUME;
        }
        if (stack.is(net.minecraft.world.item.Items.IRON_INGOT)) {
            if (d.wearPercent <= 0.0F) return InteractionResult.CONSUME;
            stack.shrink(1);
            d.wearPercent = (float) Math.max(0.0D, d.wearPercent - SRConfig.ironRepairPercent());
            d.setDirty();
            level.playSound(null, pos, com.snowyrails.registry.SRSounds.ENGINE_START.get(), SoundSource.BLOCKS, 0.6F, 1.3F);
            return InteractionResult.CONSUME;
        }
        // short click = try to restart (the 4 s hold is validated by the block entity timer)
        if (level.getBlockEntity(pos) instanceof EngineBlockEntity be) {
            be.beginRestart(level, pos, sp);
        }
        return InteractionResult.CONSUME;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EngineBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : (lvl, pos, st, be) -> {
            if (be instanceof EngineBlockEntity e) e.serverTick((ServerLevel) lvl, pos, st);
        };
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.isClientSide() && level.getBlockState(pos).is(this)) {
            // steam from the boiler
            level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, pos.getX() + 0.5, pos.getY() + 1.15, pos.getZ() + 0.5,
                    (random.nextDouble() - 0.5) * 0.02, 0.03, (random.nextDouble() - 0.5) * 0.02);
        }
    }

    @Override
    public boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        RunData d = RunData.get(level);
        return d.engineRunning ? 15 : 0;
    }
}
