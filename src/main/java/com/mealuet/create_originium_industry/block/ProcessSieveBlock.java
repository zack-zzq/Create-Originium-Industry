package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.core.oridust.ProcessAttachments;
import com.mealuet.create_originium_industry.index.COIBlockEntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;

/**
 * Placeable Originium Dust Sieve. Attaches to a Basin (or mill / mixer / crush)
 * and implements {@link com.mealuet.create_originium_industry.core.oridust.IDustPurifier}
 * so neighbouring process emission is reduced and returned as {@code originium_dust}.
 * <p>
 * The same item can still be inserted into the kinetic filter. No GUI.
 */
public class ProcessSieveBlock extends ProcessAttachmentBlock<ProcessSieveBlockEntity> {

    public ProcessSieveBlock(Properties properties) {
        super(properties, ProcessAttachments::isSupport, ProcessSieveBlockEntity::sendStatusMessage);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        var drops = super.getDrops(state, params);
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof ProcessSieveBlockEntity sieve) {
            drops.stream().filter(stack -> stack.is(asItem())).findFirst()
                    .ifPresent(stack -> sieve.sieveKind().pack(stack, sieve.durability(), sieve.byproductStored()));
        }
        return drops;
    }

    @Override
    public Class<ProcessSieveBlockEntity> getBlockEntityClass() {
        return ProcessSieveBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ProcessSieveBlockEntity> getBlockEntityType() {
        return COIBlockEntityTypes.PROCESS_SIEVE.get();
    }
}
