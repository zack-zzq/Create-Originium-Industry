package com.mealuet.create_originium_industry.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mealuet.create_originium_industry.index.COIDisplaySources;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.contraption.transformable.MovedBlockTransformerRegistries;
import com.simibubi.create.api.contraption.transformable.TransformableBlockEntity;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.simibubi.create.content.schematics.SchematicPrinter;
import net.createmod.catnip.levelWrappers.SchematicLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Keep workshop links wired when printing a factory. Leave unrelated sources to Create. */
@Mixin(value = SchematicPrinter.class, remap = false)
public abstract class SchematicPrinterMixin {
    @Shadow private SchematicLevel blockReader;
    @Shadow public abstract BlockPos getCurrentTarget();

    // A link printed below its machine can refresh before the cannon builds the next layer.
    // Create would then clear the source and label. Use its existing second pass instead.
    @WrapOperation(method = "tryAdvanceCurrentPos", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/schematics/SchematicPrinter;shouldDeferBlock(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean coi$printLinksAfterMachines(BlockState state, Operation<Boolean> original) {
        return original.call(state) || AllBlocks.DISPLAY_LINK.has(state)
                && blockReader.getBlockEntity(getCurrentTarget()) instanceof DisplayLinkBlockEntity link
                && link.activeSource instanceof COIDisplaySources.Reading;
    }

    // Older versions rotate the block but leave its target offset in the original orientation.
    @WrapOperation(method = "loadSchematic", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/contraptions/StructureTransform;apply(Lnet/minecraft/world/level/block/entity/BlockEntity;)V"))
    private void coi$rotateLegacyLink(StructureTransform transform, BlockEntity be, Operation<Void> original) {
        original.call(transform, be);
        if (!(be instanceof DisplayLinkBlockEntity link) || !(link.activeSource instanceof COIDisplaySources.Reading)
                || be instanceof TransformableBlockEntity
                || MovedBlockTransformerRegistries.BLOCK_ENTITY_TRANSFORMERS.get(be.getType()) != null) return;
        var pos = link.getBlockPos();
        var offset = link.getTargetPosition().subtract(pos);
        link.target(pos.offset(transform.applyWithoutOffset(offset)));
    }
}
