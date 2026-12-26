package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.index.COIBlockEntityTypes;
import com.mealuet.create_originium_industry.index.COIItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import net.createmod.catnip.placement.IPlacementHelper;
import net.createmod.catnip.placement.PlacementHelpers;
import net.createmod.catnip.placement.PlacementOffset;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.fluids.FluidUtil;

import java.util.List;
import java.util.function.Predicate;

/** A tank-mounted engine. Only the shaft two blocks out joins the kinetic network. */
public class PowerCoreBlock extends Block implements IBE<PowerCoreBlockEntity>, IWrenchable, ProperWaterloggedBlock {
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final EnumProperty<WorkshopIndicator> INDICATOR =
            EnumProperty.create("indicator", WorkshopIndicator.class);

    private static final int SHAFT_PLACEMENT = PlacementHelpers.register(new CrossShaftPlacement());

    public PowerCoreBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(INDICATOR, WorkshopIndicator.INDUSTRIAL)
                .setValue(FACING, Direction.NORTH).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, INDICATOR, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var state = defaultBlockState().setValue(FACING, context.getClickedFace());
        return canSurvive(state, context.getLevel(), context.getClickedPos()) ? withWater(state, context) : null;
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return AllBlocks.FLUID_TANK.has(level.getBlockState(pos.relative(state.getValue(FACING).getOpposite())));
    }

    @Override
    public FluidState getFluidState(BlockState state) {
        return fluidState(state);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor world,
                                  BlockPos pos, BlockPos neighbourPos) {
        updateWater(world, state, pos);
        // Leave pre-upgrade, free-standing cores accessible for manual recovery.
        return state;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter world, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case NORTH -> box(1, 1, 2, 15, 15, 16);
            case SOUTH -> box(1, 1, 0, 15, 15, 14);
            case EAST -> box(0, 1, 1, 14, 15, 15);
            case WEST -> box(2, 1, 1, 16, 15, 15);
            case UP -> box(1, 0, 1, 15, 14, 15);
            case DOWN -> box(1, 2, 1, 15, 16, 15);
        };
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        if (!level.isClientSide) {
            withBlockEntityDo(level, context.getClickedPos(), PowerCoreBlockEntity::reverse);
            IWrenchable.playRotateSound(level, context.getClickedPos());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        Direction out = state.getValue(FACING);
        if (level instanceof ServerLevel world && (!next.is(this) || next.getValue(FACING) != out)) {
            ReactorShaftBlock.release(world, pos, out);
        }
        IBE.onRemove(state, level, pos, next);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        List<ItemStack> drops = super.getDrops(state, params);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof PowerCoreBlockEntity core) {
            drops.stream().filter(stack -> stack.is(this.asItem())).findFirst().ifPresent(core::packBuffers);
        }
        return drops;
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide && block == AllBlocks.FLUID_TANK.get()
                && from.equals(pos.relative(state.getValue(FACING).getOpposite())) && !canSurvive(state, level, pos)) {
            level.destroyBlock(pos, true);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        var indicator = state.getValue(INDICATOR);
        if (indicator != WorkshopIndicator.INDUSTRIAL) indicator.emit(level, pos, state.getValue(FACING), random);
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        PowerCoreBlockEntity be = getBlockEntity(level, pos);
        return be == null ? 0 : be.comparatorSignal();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!player.mayBuild()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (AllBlocks.SHAFT.isIn(stack) && !player.isShiftKeyDown()) {
            return PlacementHelpers.get(SHAFT_PLACEMENT).getOffset(player, level, state, pos, hit)
                    .placeInWorld(level, (BlockItem) stack.getItem(), player, hand, hit);
        }
        PowerCoreBlockEntity core = getBlockEntity(level, pos);
        if (core != null && stack.is(COIItems.PUREST_ORIGINIUM.get())) {
            if (!level.isClientSide) {
                // A Create Deployer also travels through the player interaction path.
                if (player.isFakePlayer()) {
                    if (!core.feedAutomatically(stack, false)) return ItemInteractionResult.FAIL;
                    stack.shrink(1);
                } else if (core.insertFuel(stack, player.getAbilities().instabuild)
                        && player instanceof ServerPlayer sp) {
                    core.sendStatusMessage(sp);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (core != null && (level.isClientSide ? FluidUtil.getFluidHandler(stack).isPresent()
                : FluidUtil.interactWithFluidHandler(player, hand, core.fluidHandler()))) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        withBlockEntityDo(level, pos, be -> {
            if (player instanceof ServerPlayer serverPlayer) {
                if (player.isShiftKeyDown() && player.mayBuild()) {
                    ItemStack fuel = be.extractFuel();
                    if (!fuel.isEmpty()) {
                        if (!serverPlayer.addItem(fuel)) {
                            serverPlayer.drop(fuel, false);
                        }
                    }
                }
                be.sendStatusMessage(serverPlayer);
            }
        });
        return InteractionResult.SUCCESS;
    }

    /** The placement preview and the actual placement use the same axis and clearance rules. */
    private static final class CrossShaftPlacement implements IPlacementHelper {
        @Override
        public Predicate<ItemStack> getItemPredicate() {
            return AllBlocks.SHAFT::isIn;
        }

        @Override
        public Predicate<BlockState> getStatePredicate() {
            return state -> state.getBlock() instanceof PowerCoreBlock;
        }

        @Override
        public PlacementOffset getOffset(Player player, Level level, BlockState state, BlockPos pos, BlockHitResult hit) {
            Direction out = state.getValue(FACING);
            BlockPos target = pos.relative(out, 2);
            if (!level.hasChunkAt(target) || !ReactorShaftBlock.clear(level, pos, out)
                    || !level.getBlockState(target).canBeReplaced()) return PlacementOffset.fail();
            for (Direction direction : Direction.orderedByNearest(player)) {
                if (direction.getAxis() != out.getAxis()) {
                    return PlacementOffset.success(target, shaft -> shaft.setValue(ShaftBlock.AXIS, direction.getAxis()));
                }
            }
            return PlacementOffset.fail();
        }
    }

    @Override
    public Class<PowerCoreBlockEntity> getBlockEntityClass() {
        return PowerCoreBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends PowerCoreBlockEntity> getBlockEntityType() {
        return COIBlockEntityTypes.POWER_CORE.get();
    }
}
