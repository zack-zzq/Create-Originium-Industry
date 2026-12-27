package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.block.ProcessSieveBlockEntity;
import com.mealuet.create_originium_industry.core.oridust.SieveKind;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.schematic.WorkshopBlueprint;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.logistics.funnel.AbstractFunnelBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlockEntity;
import com.simibubi.create.content.schematics.cannon.SchematicannonBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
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
        var line = new Line(helper, new BlockPos(5, 2, 6), Rotation.NONE);
        var base = helper.absolutePos(line.anchor);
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
        var line = new Line(helper, new BlockPos(23, 2, 8), Rotation.CLOCKWISE_90);
        BlockPos gun = new BlockPos(2, 2, 3);
        helper.setBlock(gun, AllBlocks.SCHEMATICANNON.getDefaultState());
        SchematicannonBlockEntity cannon = helper.getBlockEntity(gun);
        helper.setBlock(gun.east(), Blocks.BARREL);
        helper.setBlock(gun.west(), Blocks.BARREL);
        BarrelBlockEntity parts = helper.getBlockEntity(gun.east());
        BarrelBlockEntity extra = helper.getBlockEntity(gun.west());
        supplyParts(parts, extra);
        cannon.inventory.setStackInSlot(4, Items.GUNPOWDER.getDefaultInstance());
        ExamplePrinter.load(helper, cannon, line.anchor, EXAMPLE, line.rotation);
        cannon.state = SchematicannonBlockEntity.State.RUNNING;

        helper.runAfterDelay(5000, () -> {
            helper.assertTrue(AllItems.EMPTY_SCHEMATIC.isIn(cannon.inventory.getStackInSlot(1))
                    && cannon.flyingBlocks.isEmpty(), "one gunpowder completes the print: " + cannon.statusMsg);
            helper.assertTrue(parts.isEmpty() && extra.isEmpty(), "all 399 parts used");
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

    private static void supplyParts(BarrelBlockEntity parts, BarrelBlockEntity extra) {
        // This list is the player's bill of materials. Normal orange tubes take the colours in the file.
        ItemStack[] stacks = {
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
        int slots = parts.getContainerSize();
        for (int i = 0; i < stacks.length; i++) {
            if (i < slots) parts.setItem(i, stacks[i]);
            else extra.setItem(i - slots, stacks[i]);
        }
    }

    /** X/Z relative to the bearing. Y from the base of the schematic, as in scripts/fuel_line.py. */
    private record Line(GameTestHelper helper, BlockPos anchor, Rotation rotation) {
        BlockPos at(int x, int y, int z) {
            return anchor.offset(new BlockPos(4 + x, y, 10 + z).rotate(rotation));
        }

        PowerCoreBlockEntity core() {
            return helper.getBlockEntity(at(12, 2, 0));
        }

        boolean held() {
            return helper.getLevel().hasNeighborSignal(helper.absolutePos(at(12, 2, 0)));
        }

        void toggleHold() {
            BlockPos lever = at(12, 1, 1);
            ((LeverBlock) Blocks.LEVER).pull(helper.getBlockState(lever), helper.getLevel(), helper.absolutePos(lever), null);
        }

        String row(int y) {
            NixieTubeBlockEntity tube = helper.getBlockEntity(at(9, y, 2));
            return tube.getFullText().getString();
        }

        void start(boolean stocked) {
            helper.assertValueEqual(core().fuelCount(), 0, "empty core");
            fill(at(4, 1, -6), Fluids.WATER, 4000);
            fill(at(12, 1, -1), COIFluids.ORIGINIUM_COOLANT.getSource(), 3000);
            supply(at(-2, 10, -10), new ItemStack(Items.SUGAR, 32));
            supply(at(-1, 10, -10), new ItemStack(Items.REDSTONE, 32));
            supply(at(0, 10, -10), new ItemStack(Items.LAPIS_LAZULI, 32));
            supply(at(2, 9, -10), Items.COAL_BLOCK.getDefaultInstance());
            for (int i : new int[]{0, 1, 4}) supply(at(6 + i, 10 - i, 4), Items.COAL_BLOCK.getDefaultInstance());
            supply(at(8, 8, 4), AllItems.BLAZE_CAKE.asStack(2));
            supply(at(11, 5, 2), Items.BLUE_ICE.getDefaultInstance());
            supply(at(14, 1, -2), Items.BLUE_ICE.getDefaultInstance());
            if (stocked) loadMesh();
            MachineDrive.power(helper, at(3, 2, 5), rotation.rotate(Direction.NORTH), 32);
        }

        void loadMesh() {
            supply(at(9, 8, 5), COIBlocks.DUST_SIEVE.asStack());
        }

        void fill(BlockPos pos, Fluid fluid, int mb) {
            FluidTankBlockEntity tank = helper.getBlockEntity(pos);
            var storage = tank.getControllerBE().getTankInventory();
            helper.assertTrue(storage.isEmpty(), "empty tank before connection");
            helper.assertValueEqual(storage.fill(new FluidStack(fluid, mb), IFluidHandler.FluidAction.EXECUTE), mb,
                    "fill " + pos);
        }

        void supply(BlockPos pos, ItemStack stack) {
            var world = helper.getLevel();
            var port = helper.absolutePos(pos);
            ItemStack wrong = Items.DIRT.getDefaultInstance();
            helper.assertFalse(AbstractFunnelBlock.tryInsert(world, port, wrong, true).isEmpty(), "filter at " + pos);
            helper.assertTrue(AbstractFunnelBlock.tryInsert(world, port, stack, false).isEmpty(), "feed " + pos);
        }

        void assertRunning() {
            MechanicalBearingBlockEntity rotor = helper.getBlockEntity(at(0, 9, 0));
            helper.assertTrue(rotor.isRunning() && Math.abs(rotor.getSpeed()) == 16, "rotor at half speed");
            KineticBlockEntity output = helper.getBlockEntity(at(15, 2, 2));
            helper.assertTrue(core().isGenerating() && core().burnSeconds() > 0
                    && core().instability() == 0 && !core().shutdown(), "stable burn");
            helper.assertValueEqual(Math.abs(output.getSpeed()), 32f, "independent shaft is turning");
        }
    }
}
