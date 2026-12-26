package com.mealuet.create_originium_industry.mixin;

import com.mealuet.create_originium_industry.index.COIBlocks;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterMovementBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Only opt mature, rooted crystals into Create's normal loot, storage and water-restoration path. */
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
}
