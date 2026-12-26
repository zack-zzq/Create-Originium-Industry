package com.mealuet.create_originium_industry.core.reactor;

import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.reactor.ReactorFluids.Amounts;
import com.mealuet.create_originium_industry.index.COIFluids;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * One thermal inventory, split between a single-fluid Create tank and three
 * output buffers in the core. Read/commit within one server step. Never keep
 * a reference to the controller between ticks.
 */
public record ReactorCircuit(FluidTank tank, FluidTank coolant, FluidTank water, FluidTank hot) {
    public boolean supplied() {
        return tank != null && ReactorFluidHandler.supported(tank.getFluid());
    }

    public Amounts amounts() {
        var buffers = new Amounts(coolant.getFluidAmount(), water.getFluidAmount(), hot.getFluidAmount());
        if (!supplied()) return buffers;
        int volume = tank.getFluidAmount();
        Fluid main = tank.getFluid().getFluid();
        if (main == Fluids.WATER) return new Amounts(buffers.coolant(), buffers.water() + volume, buffers.hotWater());
        if (main == COIFluids.HOT_WATER.getSource())
            return new Amounts(buffers.coolant(), buffers.water(), buffers.hotWater() + volume);
        return new Amounts(buffers.coolant() + volume, buffers.water(), buffers.hotWater());
    }

    public void convert(Amounts before, double stability) {
        if (!supplied()) return;
        int capacity = COIConfig.reactorTankCapacity();
        // Only the current fluid type can also use the large tank. When the
        // other product buffer is full nothing may be taken from the source.
        Fluid target = stability >= 0
                ? (before.hotWater() > 0 ? Fluids.WATER : COIFluids.ORIGINIUM_COOLANT.getSource())
                : (before.coolant() > 0 ? Fluids.WATER : COIFluids.HOT_WATER.getSource());
        if (tank.getFluid().getFluid() == target) capacity += tank.getCapacity();
        var after = ReactorFluids.convert(before, stability, COIConfig.reactorCoolantMinimumFlow(), capacity);
        if (!after.equals(before)) commit(after, target);
    }

    public void dumpHeat() {
        var before = amounts();
        int capacity = COIConfig.reactorTankCapacity() + (supplied() ? tank.getCapacity() : 0);
        // Retain excess in its source buffer if a legacy save has all three full.
        int excess = Math.max(0, before.total() - capacity);
        int cold = Math.min(excess, before.coolant());
        var after = new Amounts(cold, excess - cold, before.total() - excess);
        if (supplied()) {
            write(tank, COIFluids.HOT_WATER.getSource(), Math.min(after.hotWater(), tank.getCapacity()));
            after = new Amounts(after.coolant(), after.water(), after.hotWater() - tank.getFluidAmount());
        }
        storeBuffers(after);
    }

    private void commit(Amounts next, Fluid product) {
        Fluid main = tank.getFluid().getFluid();
        if (amount(next, main) == 0) main = product;
        int volume = Math.min(tank.getCapacity(), amount(next, main));
        write(tank, main, volume);
        storeBuffers(new Amounts(
                next.coolant() - (main == COIFluids.ORIGINIUM_COOLANT.getSource() ? volume : 0),
                next.water() - (main == Fluids.WATER ? volume : 0),
                next.hotWater() - (main == COIFluids.HOT_WATER.getSource() ? volume : 0)));
    }

    private static int amount(Amounts contents, Fluid fluid) {
        if (fluid == Fluids.WATER) return contents.water();
        return fluid == COIFluids.HOT_WATER.getSource() ? contents.hotWater() : contents.coolant();
    }

    private void storeBuffers(Amounts amounts) {
        write(coolant, COIFluids.ORIGINIUM_COOLANT.getSource(), amounts.coolant());
        write(water, Fluids.WATER, amounts.water());
        write(hot, COIFluids.HOT_WATER.getSource(), amounts.hotWater());
    }

    private static void write(FluidTank destination, Fluid type, int amount) {
        if (destination.getFluidAmount() == amount && (amount == 0 || destination.getFluid().getFluid() == type)) return;
        destination.setFluid(amount == 0 ? FluidStack.EMPTY : new FluidStack(type, amount));
    }
}
