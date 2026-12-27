package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.PowerCoreBlock;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.mealuet.create_originium_industry.gametest.ReactorRig.*;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE;
import static net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.SIMULATE;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class CondensateGameTests {
    private static final BlockPos ROOF = TANK.above(2);

    private CondensateGameTests() {}

    private static IFluidHandler mount(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, COIBlocks.CONDENSER.getDefaultState());
        var world = helper.getLevel();
        var here = helper.absolutePos(pos);
        helper.assertTrue(FluidPipeBlock.canConnectTo(world, here, world.getBlockState(here), Direction.DOWN),
                "Create pipes can discover the outlet");
        helper.assertTrue(world.getCapability(Capabilities.FluidHandler.BLOCK, here, Direction.NORTH) == null,
                "the sides are closed");
        return world.getCapability(Capabilities.FluidHandler.BLOCK, here, Direction.UP);
    }

    private static void burn(PowerCoreBlockEntity core, GameTestHelper helper, int ticks) {
        for (int i = 0; i < ticks; i++) core.tickReactor(helper.getLevel());
    }

    @GameTest(template = "test_workshop", batch = "condensate")
    public static void twoFittingsShareOneExhaustAndCannotDrainTheTank(GameTestHelper helper) {
        for (var p : BlockPos.betweenClosed(TANK, TANK.offset(1, 1, 1)))
            helper.setBlock(p, AllBlocks.FLUID_TANK.getDefaultState());
        form(helper, TANK);
        cool(helper, COOLER);
        helper.setBlock(CORE.east(), COIBlocks.POWER_CORE.getDefaultState().setValue(PowerCoreBlock.FACING, Direction.EAST));
        helper.setBlock(SHAFT.east(), AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Direction.Axis.Z));
        PowerCoreBlockEntity core = helper.getBlockEntity(CORE.east());
        charge(core, 1, 4000);
        var a = mount(helper, ROOF);
        var b = mount(helper, ROOF.south().east());
        burn(core, helper, COIConfig.reactorFuelTicksPerItem());
        helper.assertFalse(core.isRunning(), "exhaust remains after the fuel is spent");
        helper.assertValueEqual(a.drain(3000, SIMULATE).getAmount(), 2400, "one full charge");
        helper.assertTrue(a.drain(new FluidStack(Fluids.WATER, 100), EXECUTE).isEmpty(), "reject wrong fluid");
        var sample = b.drain(640, SIMULATE);
        helper.assertTrue(sample.getFluid() == COIFluids.REACTOR_CONDENSATE.getSource()
                && sample.getFluid().getBucket() == Items.AIR, "pipe-only product");
        helper.assertValueEqual(a.fill(sample, EXECUTE), 0, "no backflow");
        helper.assertValueEqual(a.drain(sample, EXECUTE).getAmount(), 640, "first draw");
        helper.assertValueEqual(b.drain(3000, EXECUTE).getAmount(), 1760, "shared remainder");
        helper.assertTrue(a.getFluidInTank(0).isEmpty(), "no duplicate credit");
        helper.assertValueEqual(tank(helper).getFluidAmount(), 4000, "coolant stays in the vessel");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "condensate")
    public static void holdingAndLostCoolingCannotGenerateCondensate(GameTestHelper helper) {
        var core = place(helper, true);
        charge(core, 2, 4000);
        var pipe = mount(helper, ROOF);
        helper.setBlock(CORE.south(), Blocks.REDSTONE_BLOCK);
        burn(core, helper, 120);
        helper.assertTrue(pipe.getFluidInTank(0).isEmpty(), "no production while held");
        helper.setBlock(CORE.south(), Blocks.AIR);
        burn(core, helper, 100);
        int stable = core.condensate();
        helper.assertTrue(stable > 0, "stable output");
        helper.setBlock(COOLER, Blocks.AIR);
        burn(core, helper, 100);
        helper.assertValueEqual(core.condensate(), stable, "lost cooling");
        helper.setBlock(TANK.above(), Blocks.AIR);
        helper.assertTrue(pipe.drain(2400, EXECUTE).isEmpty(), "cached capability cannot reach a split vessel");
        helper.assertValueEqual(core.condensate(), stable, "no loss to a stale pipe");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "condensate")
    public static void saveRestoresPartialBatchAndFailureVentsTheHeader(GameTestHelper helper) {
        var core = place(helper, true);
        charge(core, 3, 4000);
        var pipe = mount(helper, ROOF);
        var registries = helper.getLevel().registryAccess();
        int period = COIConfig.reactorFuelTicksPerItem();
        burn(core, helper, period / 3 + 1);
        var saved = core.saveWithoutMetadata(registries);
        pipe.drain(2400, EXECUTE);
        core.loadWithComponents(saved, registries);
        burn(core, helper, period - period / 3 - 1);
        helper.assertValueEqual(core.condensate(), 2400, "one charge across a save");
        burn(core, helper, period);
        helper.assertValueEqual(core.condensate(), 2400, "finite buffer");
        helper.assertValueEqual(core.fuelCount(), 1, "a blocked pipe cannot pause the burn");
        helper.setBlock(ROOF, Blocks.AIR);
        helper.assertTrue(pipe.drain(100, EXECUTE).isEmpty(), "broken outlet");
        var replacement = mount(helper, ROOF);
        helper.assertValueEqual(replacement.getFluidInTank(0).getAmount(), 2400, "reconnected");
        core.triggerMeltdown(helper.getLevel());
        helper.assertTrue(core.condensate() == 0 && replacement.getFluidInTank(0).isEmpty(), "trip vents header");
        helper.succeed();
    }
}
