package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.block.ReactorShaftBlock;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlockEntity;
import com.simibubi.create.content.schematics.SchematicItem;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.file.Files;
import java.util.Objects;

/** Load the actual player-facing schematic. Let Create form the tanks, crank and links unaided. */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class ReactorExampleGameTests {
    // GameTest's origin is the structure block one block below the template.
    private static final BlockPos BASE = new BlockPos(0, 1, 0);
    private static final BlockPos CORE = BASE.offset(7, 2, 1);
    private static final BlockPos FIRST_COOLER = BASE.offset(5, 0, 0);
    private static final BlockPos LAST_COOLER = BASE.offset(6, 0, 1);

    private ReactorExampleGameTests() {}

    @GameTest(template = "example/originium_reactor", batch = "reactor_example")
    public static void startEmptyAndDriveTheThreeRows(GameTestHelper helper) {
        helper.runAfterDelay(30, () -> {
            PowerCoreBlockEntity core = helper.getBlockEntity(CORE);
            helper.assertTrue(!core.isRunning() && core.fuelCount() == 0, "core starts empty");
            helper.assertTrue(ReactorShaftBlock.belongsTo(helper.getBlockState(CORE.east(2)), core.outward()),
                    "shaft assembled across the gap");
            FluidTankBlockEntity base = helper.getBlockEntity(BASE.offset(5, 1, 0));
            var tank = base.getControllerBE();
            helper.assertTrue(tank.getTotalTankSize() == 12 && tank.getTankInventory().isEmpty(), "12 empty tanks");
            helper.assertValueEqual(row(helper, 3), "RPM 0", "idle speed");
            helper.assertValueEqual(row(helper, 2), "BURN 0", "idle timer");
            helper.assertValueEqual(row(helper, 1), "ALARM 0", "idle alarm");

            for (var pos : BlockPos.betweenClosed(FIRST_COOLER, LAST_COOLER)) {
                CoolingChamberBlockEntity cooler = helper.getBlockEntity(pos);
                helper.assertValueEqual(cooler.remainingTicks(), 0, "empty cooler");
                cooler.feed(Items.BLUE_ICE.getDefaultInstance(), false);
            }
            Fluid coolant = COIFluids.ORIGINIUM_COOLANT.getSource();
            tank.getTankInventory().fill(new FluidStack(coolant, 3000), IFluidHandler.FluidAction.EXECUTE);
            core.insertFuel(COIItems.PUREST_ORIGINIUM.asStack(), false);
        });
        helper.runAfterDelay(57, () -> {
            helper.assertValueEqual(row(helper, 3), "RPM 32", "running speed");
            helper.assertTrue(row(helper, 2).matches("BURN (59|60)"), "active one-minute charge");
            helper.assertValueEqual(row(helper, 1), "ALARM 0", "stable");
            for (var pos : BlockPos.betweenClosed(FIRST_COOLER, LAST_COOLER)) helper.setBlock(pos, Blocks.AIR);
        });
        helper.runAfterDelay(84, () -> {
            helper.assertValueEqual(row(helper, 3), "RPM 0", "shaft stops when cooling fails");
            helper.assertTrue(row(helper, 2).matches("BURN (58|59)"), "charge is still hot");
            helper.assertValueEqual(row(helper, 1), "ALARM 1", "lost cooling");
            helper.succeed();
        });
    }

    @GameTest(template = "test_geode", batch = "reactor_print", timeoutTicks = 900)
    public static void cannonBuildsRotatedConsoleAfterMachines(GameTestHelper helper) throws IOException {
        var anchor = new BlockPos(12, 2, 12);
        var pos = new BlockPos(4, 2, 4);
        helper.setBlock(pos, AllBlocks.SCHEMATICANNON.getDefaultState());
        SchematicannonBlockEntity cannon = helper.getBlockEntity(pos);
        helper.setBlock(pos.east(), Blocks.BARREL);
        BarrelBlockEntity parts = helper.getBlockEntity(pos.east());
        parts.setItem(0, AllBlocks.ANDESITE_CASING.asStack(16));
        parts.setItem(1, AllBlocks.BRASS_CASING.asStack(4));
        parts.setItem(2, AllBlocks.ORANGE_NIXIE_TUBE.asStack(12));
        parts.setItem(3, AllBlocks.FLUID_TANK.asStack(12));
        parts.setItem(4, AllBlocks.DISPLAY_LINK.asStack(3));
        parts.setItem(5, AllBlocks.SHAFT.asStack(2));
        parts.setItem(6, AllBlocks.LARGE_COGWHEEL.asStack());
        parts.setItem(7, COIBlocks.POWER_CORE.asStack());
        parts.setItem(8, COIBlocks.COOLING_CHAMBER.asStack(4));
        cannon.inventory.setStackInSlot(4, Items.GUNPOWDER.getDefaultInstance());
        loadRotatedExample(helper, cannon, anchor);
        cannon.state = SchematicannonBlockEntity.State.RUNNING;

        helper.succeedWhen(() -> {
            helper.assertTrue(AllItems.EMPTY_SCHEMATIC.isIn(cannon.inventory.getStackInSlot(1))
                    && cannon.flyingBlocks.isEmpty(), "waiting for cannon: " + cannon.statusMsg);
            helper.assertTrue(parts.isEmpty(), "all 55 parts used");
            // The bottom link would lose its source if allowed to refresh a layer before the core.
            helper.assertValueEqual(tubeText(helper, anchor.offset(-1, 1, 2)), "ALARM 0", "rotated alarm");
            helper.assertValueEqual(tubeText(helper, anchor.offset(-1, 2, 2)), "BURN 0", "rotated timer");
            helper.assertValueEqual(tubeText(helper, anchor.offset(-1, 3, 2)), "RPM 0", "rotated speed");
        });
    }

    private static void loadRotatedExample(GameTestHelper helper, SchematicannonBlockEntity cannon,
                                           BlockPos anchor) throws IOException {
        // Create reads uploaded files from disk. Use a unique test owner and remove just this fixture.
        var uploads = Files.createDirectories(FMLPaths.GAMEDIR.get().resolve("schematics/uploaded"));
        var owner = Files.createTempDirectory(uploads, "coi-test-");
        var file = owner.resolve("originium_reactor.nbt");
        try (var stream = ReactorExampleGameTests.class.getResourceAsStream(
                "/data/create_originium_industry/structure/example/originium_reactor.nbt")) {
            Files.copy(Objects.requireNonNull(stream), file);
            var blueprint = SchematicItem.create(helper.getLevel(), file.getFileName().toString(),
                    owner.getFileName().toString());
            blueprint.set(AllDataComponents.SCHEMATIC_ANCHOR, helper.absolutePos(anchor));
            blueprint.set(AllDataComponents.SCHEMATIC_ROTATION, Rotation.CLOCKWISE_90);
            blueprint.set(AllDataComponents.SCHEMATIC_DEPLOYED, true);
            cannon.inventory.setStackInSlot(0, blueprint);
            cannon.tick();
            helper.assertTrue(cannon.printer.isLoaded() && !cannon.printer.isErrored(), "load schematic");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(owner);
        }
    }

    private static String row(GameTestHelper helper, int y) {
        return tubeText(helper, BASE.offset(2, y, 1));
    }

    private static String tubeText(GameTestHelper helper, BlockPos pos) {
        NixieTubeBlockEntity tube = helper.getBlockEntity(pos);
        return tube.getFullText().getString();
    }
}
