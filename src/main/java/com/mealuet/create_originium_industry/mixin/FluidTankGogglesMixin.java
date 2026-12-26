package com.mealuet.create_originium_industry.mixin;

import com.mealuet.create_originium_industry.block.ReactorMount;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Keep Create's fluid name, amount and capacity. Only an active vessel claim adds a second section. */
@Mixin(value = FluidTankBlockEntity.class, remap = false)
public abstract class FluidTankGogglesMixin {
    @Inject(method = "addToGoggleTooltip", at = @At("RETURN"), cancellable = true, require = 1)
    private void coi$readVessel(List<Component> tooltip, boolean sneaking, CallbackInfoReturnable<Boolean> result) {
        var tank = (FluidTankBlockEntity) (Object) this;
        if (ReactorMount.appendGoggles(tank, tooltip)) result.setReturnValue(true);
    }
}
