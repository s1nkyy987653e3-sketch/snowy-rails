package com.snowyrails.block;

import com.snowyrails.block.entity.GaugePanelBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/** Two brass-ringed gauges: coal on the left (amber backlight), wear on the right (cracked, frost). */
public class GaugePanelBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final EnumProperty<Gauge> GAUGE = EnumProperty.create("gauge", Gauge.class);
    public static final EnumProperty<Glass> GLASS = EnumProperty.create("glass", Glass.class);

    private static final VoxelShape SHAPE_N = Block.box(0, 0, 14.5, 16, 16, 16);
    private static final VoxelShape SHAPE_S = Block.box(0, 0, 0, 16, 16, 1.5);
    private static final VoxelShape SHAPE_E = Block.box(0, 0, 0, 1.5, 16, 16);
    private static final VoxelShape SHAPE_W = Block.box(14.5, 0, 0, 16, 16, 16);

    public GaugePanelBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(GAUGE, Gauge.COAL).setValue(GLASS, Glass.CLEAR));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, GAUGE, GLASS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> SHAPE_S;
            case EAST -> SHAPE_E;
            case WEST -> SHAPE_W;
            default -> SHAPE_N;
        };
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof GaugePanelBlockEntity be) {
            be.onTap(level, pos, player);
        }
        return InteractionResult.CONSUME;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GaugePanelBlockEntity(pos, state);
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }

    public enum Gauge implements StringRepresentable {
        COAL("coal"), WEAR("wear");
        private final String name;
        Gauge(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
    }

    public enum Glass implements StringRepresentable {
        CLEAR("clear"), CRACKED("cracked");
        private final String name;
        Glass(String name) { this.name = name; }
        @Override public String getSerializedName() { return name; }
    }
}
