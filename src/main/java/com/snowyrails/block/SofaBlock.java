package com.snowyrails.block;

import com.snowyrails.block.entity.SofaBlockEntity;
import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import com.snowyrails.train.TrainContraptionEntity;
import com.snowyrails.train.TrainManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/** The red velour sofa of carriage 3: right click to sit, the cat sleeps on it. */
public class SofaBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 9, 16);

    public SofaBlock(Properties props) {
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
        RunData d = RunData.get(level);
        if (!(level instanceof net.minecraft.server.level.ServerLevel sl)) return InteractionResult.PASS;
        if (player.isPassenger()) {
            player.stopRiding();
            return InteractionResult.CONSUME;
        }
        TrainContraptionEntity ent = d.trainAssembled ? TrainManager.getEntity(sl, d) : null;
        if (ent != null) {
            player.startRiding(ent, true);
            player.setPos(pos.getX() + 0.5, SRConfig.trainBaseY() + 1.0, pos.getZ() + 0.5);
        } else {
            player.setPos(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        }
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.WOOL_PLACE, net.minecraft.sounds.SoundSource.BLOCKS, 0.6F, 0.8F);
        return InteractionResult.CONSUME;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SofaBlockEntity(pos, state);
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }
}
