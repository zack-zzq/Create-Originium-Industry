package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.schematic.WorkshopBlueprint;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;

import static com.mealuet.create_originium_industry.gametest.FactoryRig.PRINT;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class DispatchGameTests {
    private DispatchGameTests() {}

    @GameTest(template = "test_geode", batch = "dispatch", timeoutTicks = 90000)
    public static void rotatedSurvivalPrintFuelsItselfBeforeExporting(GameTestHelper helper) throws IOException {
        var line = FactoryRig.print(helper, WorkshopBlueprint.DISPATCH);
        helper.runAfterDelay(PRINT, () -> {
            ThresholdSwitchBlockEntity sensor = helper.getBlockEntity(line.at(13, 2, 0));
            helper.assertValueEqual(sensor.onWhenAbove, 24, "printed high threshold");
            helper.assertValueEqual(sensor.offWhenBelow, 16, "printed low threshold");
            helper.assertTrue(locked(line), "empty plant starts with the export funnel locked");
            helper.assertTrue(barrel(line).isEmpty(), "no free output");
            FactoryRig.prime(line);
        });

        // Run the actual printed factory through startup with no more fuel, power or ingredients.
        for (int elapsed = 200; elapsed <= 80000; elapsed += 200) {
            int tick = elapsed;
            helper.runAfterDelay(PRINT + elapsed, () -> {
                line.assertRunning();
                KineticBlockEntity arm = helper.getBlockEntity(line.at(12, 4, 2));
                helper.assertValueEqual(Math.abs(arm.getSpeed()), 32f, "dispatch arm powered at " + tick);
                KineticBlockEntity press = helper.getBlockEntity(line.at(18, 2, 2));
                helper.assertValueEqual(Math.abs(press.getSpeed()), 32f, "shaft tap at " + tick);
                if (tick <= 24000) {
                    helper.assertTrue(locked(line) && barrel(line).isEmpty(), "keep all startup fuel at " + tick);
                }
                if (tick % 2000 == 0) FactoryRig.assertNoSpills(line);
            });
        }
        helper.runAfterDelay(PRINT + 80050, () -> {
            helper.assertTrue(line.row(2).matches("SPARE [0-9]+"), "reserve displayed from roof: " + line.row(2));
            helper.assertTrue(barrel(line).countItem(COIItems.PUREST_ORIGINIUM.get()) > 0, "surplus reached the barrel");
            helper.assertTrue(line.core().fuelReserve() >= 16, "kept a restart reserve");
            helper.succeed();
        });
    }

    @GameTest(template = "test_geode", batch = "dispatch_gate", timeoutTicks = 1150)
    public static void surplusFallsBackToTheHopperAndLocksAgainAtSixteen(GameTestHelper helper) {
        var line = WorkshopLine.place(helper, WorkshopBlueprint.DISPATCH);
        helper.runAfterDelay(40, () -> FactoryRig.prime(line));
        helper.runAfterDelay(230, () -> {
            line.assertRunning();
            KineticBlockEntity arm = helper.getBlockEntity(line.at(12, 4, 2));
            helper.assertValueEqual(Math.abs(arm.getSpeed()), 32f, "arm drive");
            helper.assertValueEqual(line.core().fuelReserve(), 15, "starter charge in use");
            helper.assertTrue(locked(line), "below lower threshold");
            finishedCharge(line);
        });
        helper.runAfterDelay(380, () -> {
            helper.assertValueEqual(line.core().fuelReserve(), 16, "first delivery returns to the core");
            helper.assertTrue(barrel(line).isEmpty(), "no early exports");
            for (int i = 0; i < 8; i++)
                helper.assertTrue(line.core().insertFuel(COIItems.PUREST_ORIGINIUM.asStack(), false), "top up");
        });
        helper.runAfterDelay(420, () -> {
            helper.assertFalse(locked(line), "unlock once the core holds 24 spare charges");
            helper.assertValueEqual(line.row(2), "SPARE 24", "read reserve through the condenser");
            finishedCharge(line);
        });
        helper.runAfterDelay(560, () -> finishedCharge(line));
        helper.runAfterDelay(700, () -> {
            var barrel = barrel(line);
            helper.assertValueEqual(barrel.countItem(COIItems.PUREST_ORIGINIUM.get()), 1, "one exported");
            helper.assertValueEqual(line.core().fuelReserve(), 25, "one returned");
            for (int slot = 0; slot < barrel.getContainerSize(); slot++)
                barrel.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            finishedCharge(line);
        });
        helper.runAfterDelay(850, () -> {
            helper.assertValueEqual(line.core().fuelReserve(), 26, "full barrel never blocks refuelling");
            barrel(line).clearContent();
            for (int i = 0; i < 10; i++)
                helper.assertTrue(line.core().extractFuel().is(COIItems.PUREST_ORIGINIUM.get()), "withdraw spare");
        });
        helper.runAfterDelay(900, () -> {
            helper.assertTrue(locked(line), "relock at 16");
            finishedCharge(line);
        });
        helper.runAfterDelay(1080, () -> {
            helper.assertValueEqual(line.core().fuelReserve(), 17, "returned above the lower threshold");
            helper.assertTrue(locked(line) && barrel(line).isEmpty(), "wait for another full reserve");
            FactoryRig.assertNoSpills(line);
            helper.succeed();
        });
    }

    private static boolean locked(WorkshopLine line) {
        return line.helper().getBlockState(line.at(13, 3, 1)).getValue(BlockStateProperties.POWERED);
    }

    private static Container barrel(WorkshopLine line) {
        return (Container) line.helper().getBlockEntity(line.at(13, 3, 0));
    }

    // Isolate the gate by simulating one finished batch at a time. The arm, funnels and hopper are real.
    private static void finishedCharge(WorkshopLine line) {
        BasinBlockEntity basin = line.helper().getBlockEntity(line.at(11, 5, 0));
        var output = basin.getOutputInventory();
        line.helper().assertTrue(output.isEmpty(), "previous batch cleared");
        output.setStackInSlot(0, COIItems.PUREST_ORIGINIUM.asStack());
    }
}
