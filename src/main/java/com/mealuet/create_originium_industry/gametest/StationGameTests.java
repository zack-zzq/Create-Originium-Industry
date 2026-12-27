package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.schematic.WorkshopBlueprint;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.logistics.chute.SmartChuteBlockEntity;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;

/** A delivery is allowed to arrive after all cold in the chamber has expired. */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class StationGameTests {
    private static final int PRINT = 1100;

    private StationGameTests() {}

    @GameTest(template = "test_geode", batch = "station", timeoutTicks = 30000)
    public static void rotatedPrintMakesItsNextIceOnOneCharge(GameTestHelper helper) throws IOException {
        var line = new WorkshopLine(helper, new BlockPos(15, 2, 6), Rotation.CLOCKWISE_90);
        ExamplePrinter.print(line, WorkshopBlueprint.STATION, parts(), 1, PRINT - 1);
        var station = new Station(line);
        helper.runAfterDelay(PRINT, () -> {
            station.prepare();
            station.addWater();
            station.addIce();
        });
        // Create 6.0.4 can finish an in-flight mix after the shaft stops. Allow the
        // cooler's full two-ice capacity (12,000 ticks) to expire between deliveries.
        for (int arrival : new int[]{PRINT + 120, PRINT + 13120, PRINT + 26120}) {
            helper.runAfterDelay(arrival, () -> {
                station.assertColdStart();
                station.deliver(1);
                station.depot().setHeldItem(Items.COPPER_INGOT.getDefaultInstance());
            });
            helper.runAfterDelay(arrival + 440, () -> {
                station.assertRunning();
                helper.assertTrue(AllItems.COPPER_SHEET.isIn(station.depot().getHeldItem()), "press ran under load");
                station.depot().setHeldItem(ItemStack.EMPTY);
            });
            helper.runAfterDelay(arrival + 1170, () -> {
                station.assertRunning();
                helper.assertTrue(station.ice().countItem(Items.BLUE_ICE) > 0, "ice ready before power cuts out");
            });
            helper.runAfterDelay(arrival + 1500, () -> {
                helper.assertValueEqual(station.core().fuelCount(), 0, "delivery consumed");
                helper.assertTrue(station.ice().countItem(Items.BLUE_ICE) > 0, "next blue ice in reserve");
                helper.assertFalse(station.core().isGenerating(), "idle between deliveries");
            });
        }
        helper.runAfterDelay(PRINT + 27700, helper::succeed);
    }

    @GameTest(template = "test_geode", batch = "station", timeoutTicks = 15000)
    public static void drySpringStopsIgnitionUntilWaterAndIceReturn(GameTestHelper helper) {
        var station = new Station(WorkshopLine.place(helper, WorkshopBlueprint.STATION));
        helper.runAfterDelay(45, () -> {
            station.prepare();
            station.deliver(10);
        });
        helper.runAfterDelay(155, () -> {
            helper.assertValueEqual(station.core().fuelCount(), 10, "no ignition without ice");
            station.addIce();
        });
        helper.runAfterDelay(550, station::assertRunning);
        helper.runAfterDelay(6500, () -> {
            helper.assertTrue(helper.getLevel().hasNeighborSignal(helper.absolutePos(station.at(4, 2, 2))),
                    "cold interlock holds ignition");
            helper.assertValueEqual(station.core().fuelCount(), 6, "stop before a fifth charge");
            helper.assertFalse(station.core().isGenerating(), "stopped safely");
            station.addWater();
            station.addIce();
        });
        for (int t = 7000; t <= 13500; t += 500) helper.runAfterDelay(t, station::assertRunning);
        helper.runAfterDelay(14000, () -> {
            helper.assertValueEqual(station.core().fuelCount(), 0, "all six charges ran after repair");
            helper.assertTrue(station.ice().countItem(Items.BLUE_ICE) > 0, "ice production recovered");
            helper.succeed();
        });
    }

    @GameTest(template = "test_geode", batch = "station", timeoutTicks = 15100)
    public static void pressQueuesCopperAndReleasesOnlySheets(GameTestHelper helper) {
        var station = new Station(WorkshopLine.place(helper, WorkshopBlueprint.STATION));
        var depot = station.at(7, 0, 0);
        helper.runAfterDelay(48, () -> {
            station.prepare();
            station.addWater();
            station.addIce();
            helper.setBlock(depot.below(2), Blocks.BARREL);
            // Smart Chutes default to powered. Hand placement reads the actual redstone signal.
            boolean locked = helper.getLevel().hasNeighborSignal(helper.absolutePos(depot.below()));
            helper.setBlock(depot.below(), AllBlocks.SMART_CHUTE.getDefaultState()
                    .setValue(BlockStateProperties.POWERED, locked));
            SmartChuteBlockEntity chute = helper.getBlockEntity(depot.below());
            chute.getBehaviour(FilteringBehaviour.TYPE).setFilter(AllItems.COPPER_SHEET.asStack());
            helper.setBlock(depot.east(), Blocks.HOPPER.defaultBlockState()
                    .setValue(BlockStateProperties.FACING_HOPPER, Direction.WEST));
            Container feeder = (Container) helper.getBlockEntity(depot.east());
            feeder.setItem(0, new ItemStack(Items.COPPER_INGOT, 8));
            feeder.setChanged();
        });
        helper.runAfterDelay(180, () -> {
            station.assertColdStart();
            Container barrel = (Container) helper.getBlockEntity(depot.below(2));
            helper.assertTrue(barrel.isEmpty(), "the chute leaves unpressed ingots in place");
            helper.assertTrue(station.depot().getHeldItem().is(Items.COPPER_INGOT), "queued before delivery");
            station.deliver(1);
        });
        helper.runAfterDelay(1500, () -> {
            Container barrel = (Container) helper.getBlockEntity(depot.below(2));
            helper.assertValueEqual(barrel.countItem(AllItems.COPPER_SHEET.get()), 8, "first shipment");
            helper.assertValueEqual(barrel.countItem(Items.COPPER_INGOT), 0, "no ingot bypass");
            // Collect the first order and leave no space for the second.
            barrel.clearContent();
            for (int slot = 0; slot < barrel.getContainerSize(); slot++) {
                barrel.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            }
            barrel.setChanged();
            Container feeder = (Container) helper.getBlockEntity(depot.east());
            feeder.setItem(0, new ItemStack(Items.COPPER_INGOT, 8));
            feeder.setChanged();
        });
        helper.runAfterDelay(13200, () -> {
            station.assertColdStart();
            station.deliver(1);
        });
        helper.runAfterDelay(13500, () -> {
            station.assertRunning();
            Container barrel = (Container) helper.getBlockEntity(depot.below(2));
            helper.assertValueEqual(barrel.countItem(AllItems.COPPER_SHEET.get()), 0, "storage full");
            SmartChuteBlockEntity chute = helper.getBlockEntity(depot.below());
            helper.assertTrue(AllItems.COPPER_SHEET.isIn(chute.getItem()), "finished sheet waits above the barrel");
            barrel.removeItem(0, 64);
            barrel.setChanged();
        });
        helper.runAfterDelay(14700, () -> {
            Container barrel = (Container) helper.getBlockEntity(depot.below(2));
            helper.assertValueEqual(barrel.countItem(AllItems.COPPER_SHEET.get()), 8, "all queued sheets recovered");
            SmartChuteBlockEntity chute = helper.getBlockEntity(depot.below());
            helper.assertTrue(chute.getItem().isEmpty(), "chute drained");
            helper.assertTrue(station.depot().getHeldItem().isEmpty(), "depot drained");
            helper.assertTrue(((Container) helper.getBlockEntity(depot.east())).isEmpty(), "feeder drained");
            helper.succeed();
        });
    }

    record Station(WorkshopLine line) {
        BlockPos at(int x, int y, int z) {
            return line.anchor().offset(new BlockPos(x, y, z).rotate(line.rotation()));
        }

        PowerCoreBlockEntity core() {
            return line.helper().getBlockEntity(at(4, 2, 2));
        }

        DepotBlockEntity depot() {
            return line.helper().getBlockEntity(at(7, 0, 0));
        }

        Container ice() {
            return (Container) line.helper().getBlockEntity(at(3, 1, 3));
        }

        void prepare() {
            var helper = line.helper();
            helper.setBlock(at(7, 0, 0), AllBlocks.DEPOT.getDefaultState());
            helper.setBlock(at(7, 2, 0), AllBlocks.MECHANICAL_PRESS.getDefaultState().setValue(
                    BlockStateProperties.HORIZONTAL_FACING, line.rotation().rotate(Direction.EAST)));
            fillCoolant();
        }

        void fillCoolant() {
            line.helper().assertTrue(ice().isEmpty() && core().fuelCount() == 0 && core().condensate() == 0,
                    "nothing preloaded");
            line.fill(at(4, 2, 3), COIFluids.ORIGINIUM_COOLANT.getSource(), 3000);
        }

        void addWater() {
            line.helper().setBlock(at(3, 1, 4), Blocks.WATER);
            line.helper().setBlock(at(2, 1, 5), Blocks.WATER);
        }

        void addIce() {
            line.helper().assertTrue(ice().isEmpty(), "expected an empty ice hopper");
            ice().setItem(0, Items.BLUE_ICE.getDefaultInstance());
            ice().setChanged();
        }

        void deliver(int count) {
            Container inlet = (Container) line.helper().getBlockEntity(at(5, 3, 2));
            line.helper().assertTrue(inlet.isEmpty(), "delivery port clear");
            inlet.setItem(0, COIItems.PUREST_ORIGINIUM.asStack(count));
            inlet.setChanged();
        }

        void assertColdStart() {
            var helper = line.helper();
            CoolingChamberBlockEntity cooler = helper.getBlockEntity(at(4, 1, 3));
            helper.assertValueEqual(cooler.remainingTicks(), 0, "no active cold");
            helper.assertFalse(helper.getBlockState(at(3, 1, 3)).getValue(BlockStateProperties.ENABLED),
                    "no spare fuel locks the ice hopper");
            helper.assertTrue(ice().countItem(Items.BLUE_ICE) > 0, "unspent ice survives the wait");
            helper.assertValueEqual(core().fuelCount(), 0, "waiting for a delivery");
        }

        void assertRunning() {
            var helper = line.helper();
            KineticBlockEntity press = helper.getBlockEntity(at(7, 2, 0));
            KineticBlockEntity mixer = helper.getBlockEntity(at(2, 5, 3));
            helper.assertTrue(core().isGenerating() && core().instability() == 0 && !core().shutdown(),
                    "stable generation");
            helper.assertValueEqual(Math.abs(press.getSpeed()), 32f, "external press");
            helper.assertValueEqual(Math.abs(mixer.getSpeed()), 256f, "three speed increases");
            var network = press.getOrCreateNetwork();
            helper.assertValueEqual(network.calculateCapacity(), 8192f, "reactor output");
            helper.assertValueEqual(network.calculateStress(), 1920f, "pumps, mixer and press");
        }
    }

    static ItemStack[] parts() {
        return new ItemStack[]{
                AllBlocks.ANDESITE_CASING.asStack(7), AllBlocks.METAL_GIRDER.asStack(3),
                new ItemStack(Items.STONE_BRICKS, 4), new ItemStack(Items.GLASS, 5),
                AllBlocks.MECHANICAL_PUMP.asStack(2), AllBlocks.FLUID_PIPE.asStack(6),
                COIBlocks.COOLING_CHAMBER.asStack(), AllBlocks.THRESHOLD_SWITCH.asStack(2),
                AllBlocks.FLUID_TANK.asStack(4), COIBlocks.POWER_CORE.asStack(),
                new ItemStack(Items.HOPPER, 4), AllBlocks.BRASS_CASING.asStack(),
                Items.LEVER.getDefaultInstance(), Items.REDSTONE_TORCH.getDefaultInstance(),
                AllBlocks.CHUTE.asStack(), AllBlocks.BASIN.asStack(), AllBlocks.MECHANICAL_MIXER.asStack(),
                AllBlocks.SHAFT.asStack(4), AllBlocks.GEARBOX.asStack(2), AllBlocks.COGWHEEL.asStack(8),
                COIBlocks.CONDENSER.asStack(), AllBlocks.LARGE_COGWHEEL.asStack(3)
        };
    }
}
