package com.mealuet.create_originium_industry.core.reactor;

import com.mealuet.create_originium_industry.index.COIFluids;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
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
        return tank == null || !supported(tank.getFluid()) ? FluidStack.EMPTY : tank.getFluid();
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
        return drainMatching(resource.copy(), supply.get(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (maxDrain <= 0) return FluidStack.EMPTY;
        var main = supply.get();
        FluidStack bulk = main == null ? FluidStack.EMPTY : main.getFluid();
        if (!supported(bulk)) bulk = FluidStack.EMPTY;
        // A bucket asks for Integer.MAX_VALUE when it probes the source. Prefer
        // hot products, but do not let a few mB obscure a full bucket elsewhere.
        int portion = Math.min(maxDrain, FluidType.BUCKET_VOLUME);
        FluidStack selected = FluidStack.EMPTY;
        for (int i = buffers.length - 1; i >= 0; i--) {
            FluidStack stack = buffers[i].getFluid();
            if (!supported(stack)) continue;
            if (selected.isEmpty()) selected = stack;
            int volume = stack.getAmount();
            if (FluidStack.isSameFluidSameComponents(stack, bulk)) volume += bulk.getAmount();
            if (volume >= portion) return drainMatching(stack.copyWithAmount(maxDrain), main, action);
        }
        if (selected.isEmpty() || bulk.getAmount() >= portion) selected = bulk;
        return selected.isEmpty() ? FluidStack.EMPTY : drainMatching(selected.copyWithAmount(maxDrain), main, action);
    }

    /** Both overloads quote and transfer one fluid, drawing the product buffer first. */
    private FluidStack drainMatching(FluidStack request, FluidTank main, FluidAction action) {
        int drained = 0;
        for (FluidTank buffer : buffers) {
            if (FluidStack.isSameFluidSameComponents(request, buffer.getFluid())) {
                drained = buffer.drain(request, action).getAmount();
                break;
            }
        }
        int remaining = request.getAmount() - drained;
        if (main != null && remaining > 0 && FluidStack.isSameFluidSameComponents(request, main.getFluid())) {
            drained += main.drain(remaining, action).getAmount();
        }
        return drained == 0 ? FluidStack.EMPTY : request.copyWithAmount(drained);
    }
}
