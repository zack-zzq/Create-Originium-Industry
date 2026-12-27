package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.block.ProcessSieveBlockEntity;
import com.mealuet.create_originium_industry.core.oridust.DustByproduct;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.schematic.WorkshopBlueprint;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.logistics.chute.ChuteBlockEntity;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;

import static com.mealuet.create_originium_industry.gametest.FactoryRig.PRINT;

/** Print empty, prime once and observe a real load for longer than all starter fuel can last. */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class FactoryGameTests {
    private FactoryGameTests() {}

    @GameTest(template = "test_geode", batch = "factory", timeoutTicks = 34000)
    public static void printedFactoryRunsPastStartupWithExternalPress(GameTestHelper helper) throws IOException {
        var line = FactoryRig.print(helper, WorkshopBlueprint.FACTORY);
        helper.runAfterDelay(PRINT, () -> FactoryRig.prime(line));
        // No external drive, replenishment, planted buds or recipe calls from here on.
        for (int elapsed = 200; elapsed <= 24000; elapsed += 200) {
            int sample = elapsed;
            helper.runAfterDelay(PRINT + elapsed, () -> {
                KineticBlockEntity press = helper.getBlockEntity(line.at(18, 2, 2));
                helper.assertValueEqual(Math.abs(press.getSpeed()), 32f, "external press at " + sample);
                line.assertRunning();
                helper.assertTrue(!line.held(), "ice arrives before the interlock at " + sample);
            });
        }
        helper.runAfterDelay(PRINT + 24100, () -> {
            line.assertRunning();
            helper.assertTrue(line.core().fuelCount() > 1, "fresh fuel already in reserve");
            ProcessSieveBlockEntity sieve = helper.getBlockEntity(line.at(9, 7, 1));
            helper.assertTrue(sieve.durability() > 0 && sieve.durability() < sieve.sieveKind().durability(), "recovered mesh installed and used");
            CoolingChamberBlockEntity cooler = helper.getBlockEntity(line.at(11, 4, 0));
            helper.assertTrue(cooler.isChamberActive(), "second cooler was never primed by hand");
            FactoryRig.assertNoSpills(line);
            helper.succeed();
        });
    }

    @GameTest(template = "test_geode", batch = "factory_intake", timeoutTicks = 1050)
    public static void fullBasinMakesRoomForSieveDustBeforeTheNextHarvest(GameTestHelper helper) {
        var line = WorkshopLine.place(helper, WorkshopBlueprint.FACTORY);
        BasinBlockEntity basin = helper.getBlockEntity(line.at(6, 10, 0));
        ChuteBlockEntity unload = helper.getBlockEntity(line.at(5, 10, 0));
        DepotBlockEntity harvest = helper.getBlockEntity(line.at(5, 9, 0));
        DepotBlockEntity returns = helper.getBlockEntity(line.at(9, 5, 1));
        Container buffer = (Container) helper.getBlockEntity(line.at(9, 6, 1));
        var dust = COIItems.ORIGINIUM_DUST;
        var input = basin.getInputInventory();
        helper.runAfterDelay(40, () -> {
            // Leave the burners cold. Open exactly one batch of space at a time.
            input.setStackInSlot(0, dust.asStack(64));
            unload.setItem(dust.asStack(16));
            DustByproduct.deliver(helper.getLevel(), helper.absolutePos(line.at(9, 7, 1)), 4, true);
            MachineDrive.power(helper, line.at(18, 2, 2), Direction.WEST, 32);
        });
        helper.runAfterDelay(220, () -> {
            helper.assertValueEqual(harvest.getHeldItem().getCount(), 16, "harvest waits on its own depot");
            helper.assertValueEqual(returns.getHeldItem().getCount(), 1, "one return on the depot");
            helper.assertValueEqual(buffer.getItem(0).getCount(), 3, "the hopper catches later returns");
            input.setStackInSlot(0, dust.asStack(60));
        });
        helper.runAfterDelay(560, () -> {
            helper.assertValueEqual(buffer.getItem(0).getCount(), 2, "tailings took the first vacancy");
            helper.assertValueEqual(harvest.getHeldItem().getCount(), 13, "harvest filled the other three");
            helper.assertValueEqual(input.getStackInSlot(0).getCount(), 64, "returned dust reached the Basin");
            input.setStackInSlot(0, dust.asStack(60));
        });
        helper.runAfterDelay(900, () -> {
            helper.assertValueEqual(buffer.getItem(0).getCount(), 1, "tailings still have a route");
            helper.assertValueEqual(harvest.getHeldItem().getCount(), 10, "harvest still has a route");
            helper.assertValueEqual(input.getStackInSlot(0).getCount(), 64, "harvest reached the same Basin");
            helper.succeed();
        });
    }
}
