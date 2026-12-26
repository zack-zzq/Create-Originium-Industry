package com.mealuet.create_originium_industry.block;

import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.block.WrenchableDirectionalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.BiConsumer;
import java.util.function.BiPredicate;

/** Shared 14 × 14 × 2 mounting plate. FACING always points away from its support. */
abstract class ProcessAttachmentBlock<T extends BlockEntity> extends WrenchableDirectionalBlock implements IBE<T> {

    private static final VoxelShape DOWN = Block.box(1, 14, 1, 15, 16, 15);
    private static final VoxelShape UP = Block.box(1, 0, 1, 15, 2, 15);
    private static final VoxelShape NORTH = Block.box(1, 1, 14, 15, 15, 16);
    private static final VoxelShape SOUTH = Block.box(1, 1, 0, 15, 15, 2);
    private static final VoxelShape WEST = Block.box(14, 1, 1, 16, 15, 15);
    private static final VoxelShape EAST = Block.box(0, 1, 1, 2, 15, 15);

    private final BiPredicate<LevelReader, BlockPos> accepts;
    private final BiConsumer<T, ServerPlayer> showStatus;

    protected ProcessAttachmentBlock(Properties properties, BiPredicate<LevelReader, BlockPos> accepts,
                                     BiConsumer<T, ServerPlayer> showStatus) {
        super(properties);
        this.accepts = accepts;
        this.showStatus = showStatus;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState clicked = defaultBlockState().setValue(FACING, context.getClickedFace());
        if (clicked.canSurvive(context.getLevel(), context.getClickedPos())) {
            return clicked;
        }
        for (Direction direction : context.getNearestLookingDirections()) {
            BlockState candidate = defaultBlockState().setValue(FACING, direction);
            if (candidate.canSurvive(context.getLevel(), context.getClickedPos())) {
                return candidate;
            }
        }
        return null;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction support = state.getValue(FACING).getOpposite();
        return accepts.test(level, pos.relative(support));
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
        if (level.isClientSide) {
            return;
        }
        if (fromPos.equals(pos.relative(state.getValue(FACING).getOpposite())) && !state.canSurvive(level, pos)) {
            level.destroyBlock(pos, true);
        }
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case DOWN -> DOWN;
            case UP -> UP;
            case NORTH -> NORTH;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            case EAST -> EAST;
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (player instanceof ServerPlayer serverPlayer) {
            withBlockEntityDo(level, pos, be -> showStatus.accept(be, serverPlayer));
        }
        return InteractionResult.SUCCESS;
    }
}
