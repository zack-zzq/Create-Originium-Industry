package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.index.COIFluids;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import javax.annotation.Nullable;
import java.util.List;

/** Create pipes discover a block entity. The outlet itself never ticks or owns any fluid. */
public final class CondenserBlockEntity extends BlockEntity implements IFluidHandler, IHaveGoggleInformation {
    public CondenserBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Nullable
    public PowerCoreBlockEntity core() {
        // Resolve for every operation, including requests through a cached pipe capability.
        if (isRemoved() || level == null || !level.hasChunkAt(worldPosition)
                || level.getBlockEntity(worldPosition) != this) return null;
        var tank = TankGroup.controllerAt(level, worldPosition.below());
        if (tank == null || tank.getBlockPos().getY() + tank.getHeight() != worldPosition.getY()) return null;
        return ReactorMount.attachedCore(tank);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        var core = core();
        Component amount = core == null
                ? Component.translatable("message.create_originium_industry.condenser.mount")
                : Component.translatable("message.create_originium_industry.condenser.amount",
                        core.condensate(), getTankCapacity(0));
        tooltip.add(Component.literal("    ").append(amount));
        return true;
    }

    @Override
    public int getTanks() {
        return 1;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return tank == 0 ? drain(Integer.MAX_VALUE, FluidAction.SIMULATE) : FluidStack.EMPTY;
    }

    @Override
    public int getTankCapacity(int tank) {
        return tank == 0 ? PowerCoreBlockEntity.CONDENSATE_CAPACITY : 0;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return false;
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        return 0;
    }

    private static FluidStack product(int amount) {
        Fluid condensate = COIFluids.REACTOR_CONDENSATE.getSource();
        return new FluidStack(condensate, amount);
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !FluidStack.isSameFluidSameComponents(resource, product(1))) return FluidStack.EMPTY;
        return drain(resource.getAmount(), action);
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        if (maxDrain <= 0 || action.execute() && !(level instanceof ServerLevel)) return FluidStack.EMPTY;
        var core = core();
        if (core == null || core.shutdown()) return FluidStack.EMPTY;
        int amount = core.drawCondensate(maxDrain, action.simulate());
        return amount > 0 ? product(amount) : FluidStack.EMPTY;
    }
}
