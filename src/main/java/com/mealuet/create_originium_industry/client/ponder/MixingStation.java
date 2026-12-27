package com.mealuet.create_originium_industry.client.ponder;

import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

import java.util.List;

/** Matches mixing_station() in the schematic generator. Only the basin's contents change between batches. */
record MixingStation(IndustryScene scene, BlockPos basin) {
    static final int MIX_TICKS = 54;

    void show(SceneBuildingUtil util) {
        var mixer = basin.above(2);
        var drive = util.select().fromTo(mixer.east(), basin.below().east());
        scene.world().showSection(util.select().fromTo(basin.below(), basin), Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(drive, Direction.DOWN);
        scene.world().showSection(util.select().position(mixer), Direction.DOWN);
        scene.world().setKineticSpeed(drive, -64);
        scene.world().setKineticSpeed(util.select().position(mixer), 64);
        scene.idle(8);
    }

    void mix(ItemStack solid, Fluid... fluids) {
        mix(List.of(solid), fluids);
    }

    void mix(List<ItemStack> solids, Fluid... fluids) {
        contents(solids, fluids);
        animateMixer();
    }

    void mixFluids(FluidStack... inputs) {
        contents(ItemStack.EMPTY);
        scene.world().modifyBlockEntity(basin, BasinBlockEntity.class, be -> {
            for (FluidStack input : inputs) be.inputTank.getCapability().fill(input.copy(), FluidAction.EXECUTE);
        });
        animateMixer();
    }

    private void animateMixer() {
        scene.world().modifyBlockEntity(basin.above(2), MechanicalMixerBlockEntity.class, motor -> {
            motor.startProcessingBasin();
            motor.processingTicks = 12;
        });
        scene.idle(MIX_TICKS);
    }

    void contents(ItemStack solid, Fluid... fluids) {
        contents(List.of(solid), fluids);
    }

    private void contents(List<ItemStack> solids, Fluid... fluids) {
        scene.world().modifyBlockEntity(basin, BasinBlockEntity.class, be -> {
            var tank = be.inputTank.getCapability();
            for (int i = 0; i < tank.getTanks(); i++) tank.drain(1000, FluidAction.EXECUTE);
            for (Fluid fluid : fluids) tank.fill(new FluidStack(fluid, 100), FluidAction.EXECUTE);
            for (int i = 0; i < be.inputInventory.getSlots(); i++) {
                be.inputInventory.setStackInSlot(i, i < solids.size() ? solids.get(i).copy() : ItemStack.EMPTY);
            }
        });
    }

    void showItem(ItemStack stack) {
        Vec3 side = Vec3.atCenterOf(basin).add(-0.5, 0.5, 0.3);
        scene.overlay().showControls(side, Pointing.LEFT, 42).withItem(stack);
    }

    void product(ItemStack stack) {
        contents(stack);
        scene.effects().indicateSuccess(basin);
        showItem(stack);
    }
}
