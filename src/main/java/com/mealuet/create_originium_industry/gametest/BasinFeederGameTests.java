package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.ProcessSieveBlockEntity;
import com.mealuet.create_originium_industry.core.oridust.DustPurification;
import com.mealuet.create_originium_industry.core.oridust.SieveKind;
import com.mealuet.create_originium_industry.core.purest.BasinProcessRequirements;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class BasinFeederGameTests {
    private BasinFeederGameTests() {}

    @GameTest(template = "test_geode", batch = "basin_feeder")
    public static void meshBetweenTwoBasinsBelongsToOneMachine(GameTestHelper helper) {
        var pos = new BlockPos(6, 4, 6);
        for (BlockPos basin : new BlockPos[]{pos, pos.east(2)}) {
            helper.setBlock(basin, AllBlocks.BASIN.getDefaultState());
            helper.setBlock(basin.above(2), AllBlocks.MECHANICAL_MIXER.getDefaultState());
        }
        helper.setBlock(pos.east(), COIBlocks.ALLOY_SIEVE.getDefaultState().setValue(FACING, Direction.WEST));
        ProcessSieveBlockEntity mesh = helper.getBlockEntity(pos.east());
        var level = helper.getLevel();
        var left = helper.absolutePos(pos);
        var right = left.east(2);
        helper.assertTrue(BasinProcessRequirements.findActiveSieve(level, left) == null, "no borrowed mesh");
        helper.assertTrue(BasinProcessRequirements.findActiveSieve(level, right) == mesh, "right basin owns the mesh");
        helper.assertFalse(DustPurification.findNearby(level, left.above(2)).contains(mesh), "no wear from left");
        helper.assertTrue(DustPurification.findNearby(level, right.above(2)).contains(mesh), "right mixer sees mesh");
        helper.succeed();
    }

    @GameTest(template = "test_geode", batch = "basin_feeder", timeoutTicks = 550)
    public static void deployerReplacesLastUseAndRestartsWaitingMixer(GameTestHelper helper) {
        var pos = new BlockPos(8, 6, 8);
        var mixer = pos.above(2);
        var deployer = pos.south(3);
        helper.setBlock(pos, AllBlocks.BASIN.getDefaultState());
        helper.setBlock(mixer, AllBlocks.MECHANICAL_MIXER.getDefaultState());
        helper.setBlock(mixer.north(), AllBlocks.COGWHEEL.getDefaultState().setValue(AXIS, Direction.Axis.Y));
        helper.setBlock(deployer, AllBlocks.DEPLOYER.getDefaultState().setValue(FACING, Direction.NORTH)
                .setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, false));
        helper.setBlock(deployer.south(), Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, Direction.NORTH));
        helper.setBlock(pos.south().below(), Blocks.BARREL);
        BasinBlockEntity basin = helper.getBlockEntity(pos);
        HopperBlockEntity hopper = helper.getBlockEntity(deployer.south());
        Fluid raw = COIFluids.MOLTEN_ORIGINIUM.getSource();
        Fluid filtered = COIFluids.FILTERED_MOLTEN_ORIGINIUM.getSource();
        helper.runAfterDelay(12, () -> {
            MachineDrive.power(helper, mixer.north().above(), Direction.DOWN, 64);
            MachineDrive.power(helper, deployer.above(), Direction.DOWN, 64);
            basin.inputTank.getCapability().fill(new FluidStack(raw, 200), IFluidHandler.FluidAction.EXECUTE);
        });
        helper.runAfterDelay(85, () -> {
            helper.assertValueEqual(amount(basin, raw), 200, "wait for the first mesh");
            var worn = COIBlocks.DUST_SIEVE.asStack();
            SieveKind.STANDARD.pack(worn, 1, 80);
            hopper.setItem(0, worn);
        });
        helper.runAfterDelay(250, () -> {
            helper.assertBlockPresent(Blocks.AIR, pos.south());
            helper.assertValueEqual(amount(basin, raw), 100, "second batch retained");
            helper.assertValueEqual(amount(basin, filtered), 100, "first batch filtered");
            BarrelBlockEntity barrel = helper.getBlockEntity(pos.south().below());
            helper.assertValueEqual(barrel.countItem(COIItems.ORIGINIUM_DUST.get()), 1, "collect the last byproduct");
        });
        helper.runAfterDelay(300, () -> hopper.setItem(0, COIBlocks.DUST_SIEVE.asStack()));
        helper.runAfterDelay(500, () -> {
            helper.assertValueEqual(amount(basin, raw), 0, "restarted without topping up the basin");
            helper.assertValueEqual(amount(basin, filtered), 200, "both batches accounted for");
            ProcessSieveBlockEntity mesh = helper.getBlockEntity(pos.south());
            helper.assertValueEqual(mesh.durability(), SieveKind.STANDARD.durability() - 1, "one use on new mesh");
            helper.assertValueEqual(mesh.byproductStored(), 32, "40% of 80 dust captured once");
            helper.succeed();
        });
    }

    private static int amount(BasinBlockEntity basin, Fluid fluid) {
        int amount = 0;
        for (var group : basin.getTanks()) {
            var tanks = group.getCapability();
            for (int i = 0; i < tanks.getTanks(); i++) {
                var stack = tanks.getFluidInTank(i);
                if (stack.getFluid() == fluid) amount += stack.getAmount();
            }
        }
        return amount;
    }
}
