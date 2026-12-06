package com.snowyrails.block;

import com.snowyrails.block.entity.CargoBlockEntity;
import com.snowyrails.config.SRConfig;
import com.snowyrails.data.RunData;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * HEART OF WARMTH "AURORA" - 2x2x2 steel container welded into carriage 2.
 * It can not be mined, thrown away or moved; vandals damage it and at 0 HP the run is lost.
 * The {core} property marks the 2x2x2 corner that owns the block entity (visual center).
 */
public class CargoBlock extends BaseEntityBlock {
    public static final BooleanProperty CORE = BooleanProperty.create("core");

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

    public CargoBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(CORE, Boolean.FALSE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(CORE);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    /** The container is welded in: no player can break it, no explosion either. */
    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        return 0.0F;
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        // nope
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        RunData d = RunData.get(level);
        player.displayClientMessage(Component.translatable("snowyrails.cargo.status", d.cargoHP, SRConfig.cargoMaxHp()), true);
        return InteractionResult.CONSUME;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(CORE) ? new CargoBlockEntity(pos, state) : null;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }
}
