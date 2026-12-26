package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.block.PowerCoreBlock;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.block.ReactorShaftBlockEntity;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** Two standard Create tanks and a cross-shaft. No hand-made controller NBT. */
final class ReactorRig {
    static final BlockPos CORE = new BlockPos(2, 1, 1);
    static final BlockPos TANK = CORE.west();
    static final BlockPos COOLER = TANK.below();
    static final BlockPos SHAFT = CORE.east(2);

    private ReactorRig() {}

    static PowerCoreBlockEntity place(GameTestHelper helper, boolean withCooler) {
        return placeAt(helper, TANK, withCooler);
    }

    static PowerCoreBlockEntity placeAt(GameTestHelper helper, BlockPos tank, boolean withCooler) {
        helper.setBlock(tank, AllBlocks.FLUID_TANK.getDefaultState());
        helper.setBlock(tank.above(), AllBlocks.FLUID_TANK.getDefaultState());
        form(helper, tank);
        if (withCooler) cool(helper, tank.below());
        BlockPos core = tank.east();
        helper.setBlock(core, COIBlocks.POWER_CORE.getDefaultState().setValue(PowerCoreBlock.FACING, Direction.EAST));
        helper.setBlock(core.east(2), AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Direction.Axis.Z));
        return helper.getBlockEntity(core);
    }

    static void form(GameTestHelper helper, BlockPos origin) {
        FluidTankBlockEntity base = helper.getBlockEntity(origin);
        ConnectivityHandler.formMulti(base);
        helper.assertTrue(base.isController() && base.getTotalTankSize() >= 2, "Create assembled the tank group");
    }

    static CoolingChamberBlockEntity cool(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, COIBlocks.COOLING_CHAMBER.getDefaultState());
        CoolingChamberBlockEntity chamber = helper.getBlockEntity(pos);
        chamber.feed(Items.ICE.getDefaultInstance(), false);
        return chamber;
    }

    static FluidTank tank(GameTestHelper helper) {
        FluidTankBlockEntity base = helper.getBlockEntity(TANK);
        return base.getTankInventory();
    }

    static ReactorShaftBlockEntity shaft(GameTestHelper helper) {
        return helper.getBlockEntity(SHAFT);
    }

    static void charge(PowerCoreBlockEntity core, int fuel, int amount) {
        core.configureForGameTest(fuel, 0, 0, 0, 0);
        var support = core.getBlockPos().relative(core.outward().getOpposite());
        var tank = (FluidTankBlockEntity) core.getLevel().getBlockEntity(support);
        Fluid coolant = COIFluids.ORIGINIUM_COOLANT.getSource();
        tank.getControllerBE().getTankInventory().setFluid(new FluidStack(coolant, amount));
    }
}
