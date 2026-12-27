package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.core.reactor.CoolingKind;
import com.mealuet.create_originium_industry.index.COIBlockEntityTypes;
import com.mealuet.create_originium_industry.index.COISounds;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/** A free-standing cage. Only the basin or tank directly on its roof receives cold. */
public class CoolingChamberBlock extends Block implements IBE<CoolingChamberBlockEntity>, IWrenchable {
    public static final EnumProperty<CoolingKind> COOLING = EnumProperty.create("cooling", CoolingKind.class);

    public CoolingChamberBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(COOLING, CoolingKind.IDLE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(COOLING);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                               Player player, InteractionHand hand, BlockHitResult hit) {
        if (CoolingKind.charge(stack).kind() == CoolingKind.IDLE) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        var cooler = getBlockEntity(level, pos);
        if (cooler == null || !cooler.feed(stack, level.isClientSide)) return ItemInteractionResult.FAIL;
        if (!level.isClientSide) stack.consume(1, player);
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (player instanceof ServerPlayer serverPlayer) {
            withBlockEntityDo(level, pos, be -> be.sendStatusMessage(serverPlayer));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!level.isClientSide && level.getBlockEntity(pos.above()) instanceof BasinBlockEntity basin) {
            basin.notifyChangeOfContents();
        }
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return state.getValue(COOLING).signal;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        CoolingKind tier = state.getValue(COOLING);
        COISounds.coolerBreath(level, pos, tier, random);
        if (tier == CoolingKind.IDLE || (tier == CoolingKind.NORMAL && random.nextBoolean())) return;
        double a = random.nextDouble() * 2 * Math.PI;
        double x = Math.cos(a);
        double z = Math.sin(a);
        level.addParticle(ParticleTypes.SNOWFLAKE, pos.getX() + .5 + .45 * x,
                pos.getY() + .45 + random.nextDouble() * .42, pos.getZ() + .5 + .45 * z,
                .025 * x, tier == CoolingKind.SUPER ? .07 : .03, .025 * z);
    }

    @Override
    public Class<CoolingChamberBlockEntity> getBlockEntityClass() {
        return CoolingChamberBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CoolingChamberBlockEntity> getBlockEntityType() {
        return COIBlockEntityTypes.COOLING_CHAMBER.get();
    }
}
