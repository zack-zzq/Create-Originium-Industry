package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.ProcessSieveBlockEntity;
import com.mealuet.create_originium_industry.core.oridust.SieveKind;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.schematic.WorkshopBlueprint;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;

/** Real ticks from raw supplies to a turning shaft. No seeded crops, intermediate goods or forced recipe calls. */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class FuelLineGameTests {
    private static final WorkshopBlueprint EXAMPLE = WorkshopBlueprint.FUEL_LINE;

    private FuelLineGameTests() {}

    @GameTest(template = "test_geode", batch = "fuel_line", timeoutTicks = 7200)
    public static void continuousSupplyPausesAndRestartsWithIce(GameTestHelper helper) {
        // Loading as the GameTest fixture itself would clear the beds' scheduled ticks.
        var level = helper.getLevel();
        var id = ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "example/" + EXAMPLE.id());
        var template = level.getStructureManager().get(id).orElseThrow();
        var line = new WorkshopLine(helper, new BlockPos(5, 2, 6), Rotation.NONE);
        var base = helper.absolutePos(line.anchor());
        helper.assertTrue(template.placeInWorld(level, base, base, new StructurePlaceSettings(), level.random, 2),
                "place the packaged survival template");
        helper.runAfterDelay(40, () -> line.start(true));
        // Sample for longer than a charge lasts. The next delivery varies with the docking phase.
        for (int t = 2850; t <= 4350; t += 100) {
            helper.runAfterDelay(t, line::assertRunning);
        }
        helper.startSequence().thenIdle(4400).thenWaitUntil(() -> {
            line.assertRunning();
            helper.assertTrue(line.core().fuelCount() >= 2, "new charge burning with another already in reserve");
            ProcessSieveBlockEntity mesh = helper.getBlockEntity(line.at(9, 7, 1));
            helper.assertTrue(mesh.durability() <= SieveKind.STANDARD.durability() - 3, "three filtered batches");
        }).thenExecute(() -> {
            helper.assertFalse(line.held(), "sufficient ice allows the next charge");
        }).thenExecuteAfter(550, () -> {
            helper.assertTrue(line.held(), "64 seconds left: inhibit new charges");
            helper.assertValueEqual(line.core().instability(), 0.0, "cold remains for the current charge");
        }).thenExecuteAfter(1350, () -> {
            var core = line.core();
            helper.assertTrue(line.held() && !core.isRunning() && !core.shutdown(), "safe idle without ice");
            helper.assertTrue(core.fuelCount() > 0 && core.instability() == 0, "save charges without overheating");
            helper.assertValueEqual(line.row(3), "ICE 0", "timer reached zero");
            line.supply(line.at(14, 1, -2), Items.BLUE_ICE.getDefaultInstance());
        }).thenExecuteAfter(200, () -> {
            helper.assertFalse(line.held(), "restocking the cooler releases the interlock");
            line.assertRunning();
        }).thenSucceed();
    }

    @GameTest(template = "test_geode", batch = "fuel_line", timeoutTicks = 10500)
    public static void survivalPrintRetainsArmFiltersAndControlPanel(GameTestHelper helper) throws IOException {
        var line = new WorkshopLine(helper, new BlockPos(23, 2, 8), Rotation.CLOCKWISE_90);
        ExamplePrinter.print(line, EXAMPLE, parts(), 1, 4999);
        helper.runAfterDelay(5000, () -> {
            line.toggleHold();
            line.start(false);
        });
        helper.runAfterDelay(7550, () -> {
            // The mesh supply arrived late. The first melt must still be in the filtration Basin.
            BasinBlockEntity filter = helper.getBlockEntity(line.at(9, 7, 0));
            var raw = filter.inputTank.getCapability().getFluidInTank(0);
            helper.assertTrue(raw.getFluid() == COIFluids.MOLTEN_ORIGINIUM.getSource() && raw.getAmount() >= 100,
                    "wait for a mesh without losing the melt");
            helper.assertValueEqual(line.core().fuelCount(), 0, "cannot bypass filtration");
            line.loadMesh();
        });
        helper.runAfterDelay(8850, () -> {
            var core = line.core();
            helper.assertTrue(core.fuelCount() >= 2 && !core.isRunning(), "hold ignition but continue stocking");
            helper.assertTrue(line.row(3).matches("ICE [1-9][0-9]*"), "cold timer updates while held");
            helper.assertTrue(line.row(2).matches("FUEL [2-9]"), "fuel in stock");
            helper.assertValueEqual(line.row(1), "ALARM 0", "no trip");
            helper.assertTrue(line.held(), "the lever holds even with plenty of ice");
            line.toggleHold();
        });
        helper.runAfterDelay(9000, () -> {
            line.assertRunning();
            helper.succeed();
        });
    }

    private static ItemStack[] parts() {
        // This list is the player's bill of materials. Normal orange tubes take the colours in the file.
        return new ItemStack[]{
                AllBlocks.FLUID_TANK.asStack(37), COIBlocks.CRYSTAL_BED.asStack(16),
                AllBlocks.MECHANICAL_BEARING.asStack(), AllBlocks.LINEAR_CHASSIS.asStack(4),
                AllBlocks.MECHANICAL_HARVESTER.asStack(8), AllBlocks.PORTABLE_STORAGE_INTERFACE.asStack(2),
                AllBlocks.BASIN.asStack(11), AllBlocks.MECHANICAL_MIXER.asStack(7),
                AllBlocks.COGWHEEL.asStack(45), AllBlocks.LARGE_COGWHEEL.asStack(3), AllBlocks.GEARBOX.asStack(),
                AllBlocks.SHAFT.asStack(64), AllBlocks.SHAFT.asStack(3), AllBlocks.BLAZE_BURNER.asStack(5),
                AllBlocks.DEPLOYER.asStack(6), COIBlocks.COOLING_CHAMBER.asStack(2), AllBlocks.CHUTE.asStack(),
                COIBlocks.POWER_CORE.asStack(), AllBlocks.MECHANICAL_ARM.asStack(), AllBlocks.MECHANICAL_PUMP.asStack(2),
                AllBlocks.FLUID_PIPE.asStack(35), AllBlocks.BRASS_FUNNEL.asStack(11), AllBlocks.BRASS_CASING.asStack(5),
                AllBlocks.ANDESITE_CASING.asStack(32), AllBlocks.ORANGE_NIXIE_TUBE.asStack(12),
                AllBlocks.DISPLAY_LINK.asStack(3), AllBlocks.METAL_GIRDER.asStack(52), new ItemStack(Items.BARREL, 13),
                new ItemStack(Items.HOPPER, 13), AllBlocks.THRESHOLD_SWITCH.asStack(),
                Items.REDSTONE_TORCH.getDefaultInstance(), Items.LEVER.getDefaultInstance()
        };
    }
}
