package com.mealuet.create_originium_industry.mixin;

import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The switch reads a custom value first, but its UI would label the one-way ice intake as item stacks. */
@Mixin(value = ThresholdSwitchBlockEntity.class, remap = false)
public abstract class ThresholdSwitchBlockEntityMixin {
    @Inject(method = "isSuitableInventory", at = @At("HEAD"), cancellable = true)
    private void coi$measureCold(BlockEntity target, CallbackInfoReturnable<Boolean> cir) {
        if (target instanceof CoolingChamberBlockEntity) cir.setReturnValue(false);
    }
}
