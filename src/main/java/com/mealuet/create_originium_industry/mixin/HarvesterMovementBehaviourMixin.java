package com.mealuet.create_originium_industry.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIItems;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterMovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.infrastructure.config.AllConfigs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Use Create's normal loot, storage and water-restoration path for mature, rooted crystals. */
@Mixin(value = HarvesterMovementBehaviour.class, remap = false)
public abstract class HarvesterMovementBehaviourMixin {
    @Inject(method = "isValidOther", at = @At("HEAD"), cancellable = true, require = 1)
    private void coi$harvestCrystals(Level world, BlockPos pos, BlockState state, CallbackInfoReturnable<Boolean> cir) {
        if (!COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.has(state)) return;
        Direction facing = state.getValue(AmethystClusterBlock.FACING);
        BlockPos support = pos.relative(facing.getOpposite());
        if (!world.hasChunkAt(support)) return;
        BlockState root = world.getBlockState(support);
        if (COIBlocks.BUDDING_ORIGINIUM.has(root) || facing == Direction.UP
                && (COIBlocks.CONTAMINATED_GRASS.has(root) || COIBlocks.CRYSTAL_BED.has(root))) {
            cir.setReturnValue(true);
        }
    }

    // A stalled line should leave the next crop on its bed. Keep Create's loose drops
    // for bare harvesters, natural deposits and packs that disable storage collection.
    @WrapOperation(method = "visitNewPosition", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/contraptions/actors/harvester/HarvesterMovementBehaviour;isValidOther(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean coi$waitForStorage(HarvesterMovementBehaviour cutter, Level level, BlockPos pos, BlockState state,
                                       Operation<Boolean> original, @Local(argsOnly = true) MovementContext context) {
        if (!original.call(cutter, level, pos, state)) return false;
        if (!COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.has(state) || state.getValue(AmethystClusterBlock.FACING) != Direction.UP
                || !COIBlocks.CRYSTAL_BED.has(level.getBlockState(pos.below()))
                || !AllConfigs.server().kinetics.moveItemsToStorage.get()) return true;
        var storage = context.contraption.getStorage().getAllItems();
        return storage.getSlots() == 0 || ItemHandlerHelper.insertItem(storage, COIItems.ORIGINIUM_DUST.asStack(), true)
                .isEmpty();
    }
}
