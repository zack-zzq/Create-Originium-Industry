package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.contraptions.chassis.LinearChassisBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class RotaryFarmGameTests {
    private RotaryFarmGameTests() {}

    @GameTest(template = "test_geode", batch = "rotary_farm", timeoutTicks = 2400)
    public static void unloadTwoCropsClockwise(GameTestHelper helper) {
        runFarm(helper, 16);
    }

    @GameTest(template = "test_geode", batch = "rotary_farm", timeoutTicks = 2400)
    public static void unloadTwoCropsCounterclockwise(GameTestHelper helper) {
        runFarm(helper, -16);
    }

    /** Only the drive and initial fluid come from the test. Let all crop and logistics ticks run normally. */
    private static void runFarm(GameTestHelper helper, int rpm) {
        var bearing = new BlockPos(12, 6, 12);
        var hub = bearing.above();
        for (int side : new int[]{-1, 1}) {
            for (int x = 1; x <= 3; x++) for (int z = -1; z <= 1; z++) {
                var pos = bearing.offset(side * x, 0, z);
                helper.setBlock(pos.below(), AllBlocks.FLUID_TANK.getDefaultState());
                if (x != 1 || z != 0) helper.setBlock(pos, COIBlocks.CRYSTAL_BED.getDefaultState());
            }
        }
        helper.setBlock(bearing, AllBlocks.MECHANICAL_BEARING.getDefaultState().setValue(FACING, Direction.UP));
        var chassis = AllBlocks.LINEAR_CHASSIS.getDefaultState().setValue(AXIS, Direction.Axis.Y);
        var blade = AllBlocks.MECHANICAL_HARVESTER.getDefaultState();
        for (int i = 0; i <= 3; i++) {
            var pos = hub.east(i);
            helper.setBlock(pos, chassis.setValue(LinearChassisBlock.STICKY_TOP, i == 0 || i == 3));
            helper.setBlock(pos.north(), blade.setValue(HORIZONTAL_FACING, Direction.NORTH));
            helper.setBlock(pos.south(), blade.setValue(HORIZONTAL_FACING, Direction.SOUTH));
        }
        var port = AllBlocks.PORTABLE_STORAGE_INTERFACE.getDefaultState();
        helper.setBlock(hub.above(), Blocks.BARREL);
        helper.setBlock(hub.east(3).above(), port.setValue(FACING, Direction.EAST));
        helper.setBlock(hub.east(5).above(), port.setValue(FACING, Direction.WEST));
        helper.setBlock(hub.east(5), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.EAST));
        helper.setBlock(hub.east(6), Blocks.BARREL);
        helper.runAfterDelay(22, () -> {
            for (int side : new int[]{-1, 1}) {
                FluidTankBlockEntity part = helper.getBlockEntity(bearing.below().east(side * 2));
                var tank = part.getControllerBE();
                helper.assertValueEqual(tank.getTotalTankSize(), 9, "connected 3×3 supply");
                Fluid catalyst = COIFluids.ORIGINIUM_CATALYST.getSource();
                tank.getTankInventory().fill(new FluidStack(catalyst, 400), IFluidHandler.FluidAction.EXECUTE);
            }
            helper.setBlock(bearing.below(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(FACING, Direction.UP));
            CreativeMotorBlockEntity drive = helper.getBlockEntity(bearing.below());
            drive.getBehaviour(ScrollValueBehaviour.TYPE).setValue(rpm);
        });
        helper.runAfterDelay(120, () -> {
            MechanicalBearingBlockEntity rotor = helper.getBlockEntity(bearing);
            helper.assertTrue(rotor.isRunning(), "bearing assembled before the first bud");
            helper.assertBlockPresent(Blocks.AIR, hub.east(3).above());
        });
        helper.runAfterDelay(2300, () -> {
            BarrelBlockEntity box = helper.getBlockEntity(hub.east(6));
            helper.assertValueEqual(box.countItem(COIItems.ORIGINIUM_DUST.get()), 32,
                    "both crops unloaded via the portable interface");
            for (int side : new int[]{-1, 1}) {
                FluidTankBlockEntity part = helper.getBlockEntity(bearing.below().east(side * 2));
                helper.assertTrue(part.getControllerBE().getTankInventory().isEmpty(), "16 doses per tank");
            }
            helper.succeed();
        });
    }
}
