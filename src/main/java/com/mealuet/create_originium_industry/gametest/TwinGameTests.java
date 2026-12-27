package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.gametest.StationGameTests.Station;
import com.mealuet.create_originium_industry.schematic.WorkshopBlueprint;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.schematics.SchematicPrinter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class TwinGameTests {
    private static final int PRINT = 8200;
    private static final int RUN = 90000;

    private TwinGameTests() {}

    @GameTest(template = "empty", batch = "twin_orientations")
    public static void driveDirectionFollowsPrintedShafts(GameTestHelper helper) throws IOException {
        ExamplePrinter.withBlueprint(helper, BlockPos.ZERO, WorkshopBlueprint.TWIN, blueprint -> {
            for (Mirror mirror : Mirror.values()) {
                for (Rotation rotation : Rotation.values()) {
                    blueprint.set(AllDataComponents.SCHEMATIC_MIRROR, mirror);
                    blueprint.set(AllDataComponents.SCHEMATIC_ROTATION, rotation);
                    var printer = new SchematicPrinter();
                    printer.loadSchematic(blueprint, helper.getLevel(), true);
                    helper.assertTrue(printer.isLoaded() && !printer.isErrored(), "loaded twin layout");
                    var drives = new ArrayList<Boolean>();
                    while (printer.advanceCurrentPos()) {
                        printer.handleCurrentTarget((pos, state, blockEntity) -> {
                            if (blockEntity instanceof PowerCoreBlockEntity core) {
                                core.configureForGameTest(7, 1000, 1000, 500, 5);
                                var settings = new CompoundTag();
                                core.writeSafe(settings, helper.getLevel().registryAccess());
                                helper.assertTrue(settings.contains("Reversed") && settings.size() == 1,
                                        "only the drive setting may be copied");
                                drives.add(settings.getBoolean("Reversed"));
                            }
                        }, (pos, entity) -> {});
                    }
                    // Both shafts run along X in the original. Reflecting the
                    // belt across Z keeps the shaft ends but reverses handedness.
                    boolean reverse = rotation == Rotation.CLOCKWISE_180 || rotation == Rotation.COUNTERCLOCKWISE_90;
                    if (mirror == Mirror.LEFT_RIGHT) reverse = !reverse;
                    helper.assertValueEqual(drives, List.of(reverse, reverse), rotation + " " + mirror);
                }
            }
        });
        helper.succeed();
    }

    @GameTest(template = "test_geode", batch = "twin", timeoutTicks = 102000)
    public static void printedBeltStartsAColdWorkshop(GameTestHelper helper) throws IOException {
        var line = new WorkshopLine(helper, new BlockPos(33, 2, 24), Rotation.CLOCKWISE_180);
        // The distant workshop faces the other way. Its press and depot are already printed.
        var station = new Station(new WorkshopLine(helper, line.at(28, 0, 2),
                line.rotation().getRotated(Rotation.CLOCKWISE_180)));
        var bill = new ArrayList<>(List.of(FactoryRig.parts(WorkshopBlueprint.DISPATCH)));
        bill.addAll(List.of(StationGameTests.parts()));
        bill.addAll(List.of(AllBlocks.GEARBOX.asStack(), AllBlocks.COGWHEEL.asStack(2), AllBlocks.SHAFT.asStack(3),
                AllItems.BELT_CONNECTOR.asStack(), AllBlocks.ANDESITE_FUNNEL.asStack(2),
                AllBlocks.MECHANICAL_PRESS.asStack(), AllBlocks.DEPOT.asStack()));
        helper.assertValueEqual(bill.stream().mapToInt(ItemStack::getCount).sum(), 689, "construction cost");
        ExamplePrinter.print(line, WorkshopBlueprint.TWIN, bill.toArray(ItemStack[]::new), 2, PRINT - 1);
        helper.runAfterDelay(PRINT, () -> {
            station.fillCoolant();
            station.addWater();
            station.addIce();
            helper.assertTrue(station.depot().getHeldItem().isEmpty(), "empty workshop depot");
            station.depot().setHeldItem(Items.COPPER_INGOT.getDefaultInstance());
            FactoryRig.startPlant(line);
        });

        // Only the main plant receives fuel. Monitor real deliveries, including the
        // quiet intervals when the workshop stops but the main belt must keep moving.
        var deliveries = new Deliveries();
        for (int elapsed = 200; elapsed <= RUN; elapsed += 200) {
            int tick = elapsed;
            helper.runAfterDelay(PRINT + elapsed, () -> {
                line.assertRunning();
                BeltBlockEntity belt = helper.getBlockEntity(line.at(19, 2, 0));
                helper.assertValueEqual(Math.abs(belt.getSpeed()), 32f, "main belt");
                helper.assertValueEqual(belt.getMovementFacing(), line.rotation().rotate(Direction.EAST),
                        "from export barrel to workshop");
                helper.assertValueEqual(belt.getOrCreateNetwork().calculateStress(), 4096f, "main plant only");
                if (tick <= 24000) {
                    station.assertColdStart();
                    KineticBlockEntity press = helper.getBlockEntity(line.at(21, 2, 2));
                    helper.assertValueEqual(press.getSpeed(), 0f, "no cross-drive");
                    helper.assertTrue(station.depot().getHeldItem().is(Items.COPPER_INGOT), "waiting for fuel");
                }
                deliveries.sample(station);
                if (tick % 2000 == 0) FactoryRig.assertNoSpills(line, 28);
            });
        }
        helper.runAfterDelay(PRINT + RUN + 1, () -> {
            helper.assertTrue(deliveries.starts >= 3, "repeated automatic restarts");
            helper.assertTrue(AllItems.COPPER_SHEET.isIn(station.depot().getHeldItem()), "workshop pressed a sheet");
            helper.assertTrue(station.ice().countItem(Items.BLUE_ICE) > 0, "next ice made locally");
            helper.assertTrue(line.core().fuelReserve() >= 16, "main plant protected");
            helper.succeed();
        });
    }

    private static final class Deliveries {
        private int consecutiveSamples;
        private int starts;

        void sample(Station station) {
            var core = station.core();
            station.line().helper().assertTrue(core.instability() == 0 && !core.shutdown(), "safe workshop");
            if (!core.isGenerating()) {
                consecutiveSamples = 0;
            } else if (++consecutiveSamples == 2) {
                // Allow time for the rod to engage and the stress network to settle.
                station.assertRunning();
                starts++;
            }
        }
    }
}
