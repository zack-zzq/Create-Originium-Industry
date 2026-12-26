package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.core.audio.IndustrialSoundPolicy;
import com.mealuet.create_originium_industry.core.oridust.SieveKind;
import com.mealuet.create_originium_industry.index.COIBlockEntityTypes;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Originium Dust Filter block.
 * A Create kinetic machine that absorbs originium dust from the chunk
 * when powered by rotation and loaded with an originium_dust_sieve.
 * <p>
 * Right-click with sieve to insert; right-click empty-hand to view status.
 */
public class DustFilterBlock extends HorizontalShaftBlock implements IBE<DustFilterBlockEntity> {

    public DustFilterBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        DustFilterBlockEntity filter = getBlockEntity(level, pos);
        if (filter != null && IndustrialSoundPolicy.filterWorking(filter.hasSieve(), filter.getSpeed())) {
            WorkshopIndicator.INDUSTRIAL.emit(level, pos, state.getValue(FACING), random);
        }
    }

    @Override
    public Class<DustFilterBlockEntity> getBlockEntityClass() {
        return DustFilterBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends DustFilterBlockEntity> getBlockEntityType() {
        return COIBlockEntityTypes.DUST_FILTER.get();
    }

    @Override
    protected boolean hasAnalogOutputSignal(BlockState state) {
        return true;
    }

    @Override
    protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        var filter = getBlockEntity(level, pos);
        return filter == null ? 0 : filter.comparatorSignal();
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        var drops = super.getDrops(state, params);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof DustFilterBlockEntity filter) {
            for (var drop : drops) {
                if (!drop.is(asItem())) continue;
                filter.packResidue(drop);
                if (!filter.hasSieve()) return drops;
                var withInsert = new ArrayList<>(drops);
                withInsert.add(filter.installedSieve());
                return withInsert;
            }
        }
        return drops;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                                               BlockPos pos, Player player, InteractionHand hand,
                                               BlockHitResult hitResult) {
        if (level.isClientSide) return ItemInteractionResult.SUCCESS;

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof DustFilterBlockEntity filter)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;

        // Insert sieve (iron or alloy upgrade)
        if (SieveKind.isSieveItem(stack)) {
            if (filter.tryInsertSieve(stack, false)) {
                if (!player.isCreative()) stack.shrink(1);
                if (player instanceof ServerPlayer sp) {
                    sp.sendSystemMessage(Component.translatable(
                            "block.create_originium_industry.originium_dust_filter.sieve_inserted"));
                }
                return ItemInteractionResult.SUCCESS;
            } else {
                if (filter.hasSieve() && player instanceof ServerPlayer sp) {
                    sp.sendSystemMessage(Component.translatable(
                            "block.create_originium_industry.originium_dust_filter.already_has_sieve"));
                }
                return ItemInteractionResult.CONSUME;
            }
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hitResult) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof DustFilterBlockEntity filter)) return InteractionResult.PASS;

        if (player instanceof ServerPlayer sp) {
            if (player.isShiftKeyDown() && filter.hasSieve()) {
                // Shift+right-click: eject sieve
                ItemStack sieve = filter.removeSieve();
                if (!sp.addItem(sieve)) {
                    sp.drop(sieve, false);
                }
                sp.sendSystemMessage(Component.translatable(
                        "block.create_originium_industry.originium_dust_filter.sieve_removed"));
            } else {
                // Right-click: show status
                filter.sendStatusMessage(sp);
            }
        }

        return InteractionResult.SUCCESS;
    }
}
