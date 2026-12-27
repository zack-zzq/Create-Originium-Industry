package com.mealuet.create_originium_industry.mixin;

import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlock;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity.ThresholdType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Create measures the observable first, but its screen prefers the item and fluid ports. */
@Mixin(value = ThresholdSwitchBlockEntity.class, remap = false)
public abstract class ThresholdSwitchBlockEntityMixin {
    @Inject(method = "getTypeOfCurrentTarget", at = @At("HEAD"), cancellable = true)
    private void coi$showMachineUnits(CallbackInfoReturnable<ThresholdType> cir) {
        var sensor = (ThresholdSwitchBlockEntity) (Object) this;
        var level = sensor.getLevel();
        if (level == null) return;
        var face = ThresholdSwitchBlock.getTargetDirection(sensor.getBlockState());
        var target = level.getBlockEntity(sensor.getBlockPos().relative(face));
        if (target instanceof CoolingChamberBlockEntity || target instanceof PowerCoreBlockEntity) {
            cir.setReturnValue(ThresholdType.CUSTOM);
        }
    }
}
