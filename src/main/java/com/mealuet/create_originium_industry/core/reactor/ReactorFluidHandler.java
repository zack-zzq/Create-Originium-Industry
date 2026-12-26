package com.mealuet.create_originium_industry.core.reactor;

import com.mealuet.create_originium_industry.index.COIFluids;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.function.Supplier;

/**
 * Buckets and pipes insert into the actual tank group. Products of a different
 * fluid type wait in the three original buffers and can be piped out separately.
 * Resolve the live controller on each operation, including after a split.
 */
public final class ReactorFluidHandler implements IFluidHandler {
    private final FluidTank[] buffers;
    private final Supplier<FluidTank> supply;

    public ReactorFluidHandler(FluidTank coolant, FluidTank water, FluidTank hotWater, Supplier<FluidTank> supply) {
        this.buffers = new FluidTank[]{coolant, water, hotWater};
        this.supply = supply;
    }

    public static boolean supported(FluidStack stack) {
        if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty()) return false;
        Fluid fluid = stack.getFluid();
        return fluid == Fluids.WATER || fluid == COIFluids.ORIGINIUM_COOLANT.getSource()
                || fluid == COIFluids.HOT_WATER.getSource();
    }

    private FluidTank tank(int index) {
        return index == 3 ? supply.get() : buffers[index];
    }

    @Override
    public int getTanks() {
        return 4;
    }

    @Override
    public FluidStack getFluidInTank(int index) {
        var tank = tank(index);
        return tank == null ? FluidStack.EMPTY : tank.getFluid();
    }

    @Override
    public int getTankCapacity(int index) {
        var tank = tank(index);
        return tank == null ? 0 : tank.getCapacity();
    }

    @Override
    public boolean isFluidValid(int index, FluidStack stack) {
        return index == 3 && supported(stack);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        var main = supply.get();
        return main == null || !supported(resource) ? 0 : main.fill(resource, action);
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (!supported(resource)) return FluidStack.EMPTY;
        for (FluidTank tank : buffers) {
            if (FluidStack.isSameFluidSameComponents(resource, tank.getFluid())) return tank.drain(resource, action);
        }
        var main = supply.get();
        return main == null ? FluidStack.EMPTY : main.drain(resource, action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        for (int i = buffers.length - 1; i >= 0; i--) {
            if (!buffers[i].isEmpty()) return buffers[i].drain(maxDrain, action);
        }
        var main = supply.get();
        return main == null || !supported(main.getFluid()) ? FluidStack.EMPTY : main.drain(maxDrain, action);
    }
}
