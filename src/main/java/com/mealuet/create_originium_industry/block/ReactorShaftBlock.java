package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.index.COIBlockEntityTypes;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.AbstractShaftBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import net.createmod.catnip.placement.PlacementHelpers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Internal generator at the far end of the crank. Players place and recover a regular Create shaft. */
public class ReactorShaftBlock extends AbstractShaftBlock {
    public static final DirectionProperty TO_CORE = DirectionProperty.create("to_core");

    public ReactorShaftBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(TO_CORE);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return super.rotate(state, rotation).setValue(TO_CORE, rotation.rotate(state.getValue(TO_CORE)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(TO_CORE, mirror.mirror(state.getValue(TO_CORE)));
    }

    static boolean clear(Level level, BlockPos core, Direction out) {
        BlockPos gap = core.relative(out);
        return level.hasChunkAt(gap) && level.getBlockState(gap).isAir();
    }

    static boolean compatible(BlockState shaft, Direction out) {
        return (AllBlocks.SHAFT.has(shaft) || belongsTo(shaft, out))
                && shaft.getValue(AXIS) != out.getAxis();
    }

    public static boolean belongsTo(BlockState shaft, Direction out) {
        return shaft.is(COIBlocks.REACTOR_SHAFT.get()) && shaft.getValue(TO_CORE) == out.getOpposite();
    }

    private static BlockState copyShaft(BlockState source, BlockState target) {
        return target.setValue(AXIS, source.getValue(AXIS))
                .setValue(BlockStateProperties.WATERLOGGED, source.getValue(BlockStateProperties.WATERLOGGED));
    }

    /** Only a plain shaft can be claimed. A second core can never replace a working crank. */
    static ReactorShaftBlockEntity connect(ServerLevel world, BlockPos core, Direction out) {
        BlockPos shaft = core.relative(out, 2);
        if (!world.hasChunkAt(shaft) || !clear(world, core, out)) return null;
        BlockState existing = world.getBlockState(shaft);
        if (!compatible(existing, out)) return null;
        if (AllBlocks.SHAFT.has(existing)) {
            if (world.getBlockEntity(shaft) instanceof KineticBlockEntity axle) {
                var bracket = axle.getBehaviour(BracketedBlockEntityBehaviour.TYPE);
                if (bracket != null && bracket.isBracketPresent()) return null;
            }
            var linked = copyShaft(existing, COIBlocks.REACTOR_SHAFT.getDefaultState())
                    .setValue(TO_CORE, out.getOpposite());
            if (!world.setBlock(shaft, linked, Block.UPDATE_ALL)) return null;
        }
        return world.getBlockEntity(shaft) instanceof ReactorShaftBlockEntity crank ? crank : null;
    }

    static void release(ServerLevel world, BlockPos core, Direction out) {
        BlockPos shaft = core.relative(out, 2);
        if (!world.hasChunkAt(shaft)) return;
        BlockState existing = world.getBlockState(shaft);
        if (belongsTo(existing, out)) {
            world.setBlock(shaft, copyShaft(existing, AllBlocks.SHAFT.getDefaultState()), Block.UPDATE_ALL);
        }
    }

    @Override
    public BlockEntityType<? extends KineticBlockEntity> getBlockEntityType() {
        return COIBlockEntityTypes.REACTOR_SHAFT.get();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return AllShapes.EIGHT_VOXEL_POLE.get(state.getValue(AXIS));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult hit, LevelReader level, BlockPos pos, Player player) {
        return AllBlocks.SHAFT.asStack();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                               Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.mayBuild() && !player.isShiftKeyDown() && AllBlocks.SHAFT.isIn(stack)) {
            return PlacementHelpers.get(ShaftBlock.placementHelperId).getOffset(player, level, state, pos, hit)
                    .placeInWorld(level, (BlockItem) stack.getItem(), player, hand, hit);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
