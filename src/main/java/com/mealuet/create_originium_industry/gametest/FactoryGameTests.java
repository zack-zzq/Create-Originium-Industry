package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.block.ProcessSieveBlockEntity;
import com.mealuet.create_originium_industry.core.oridust.DustByproduct;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.schematic.WorkshopBlueprint;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.logistics.chute.ChuteBlockEntity;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;

/** Print empty, prime once and observe a real load for longer than all starter fuel can last. */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class FactoryGameTests {
    private static final int PRINT = 7200;
    private static final int CHARGES = 16;

    private FactoryGameTests() {}

    @GameTest(template = "test_geode", batch = "factory", timeoutTicks = 34000)
    public static void printedFactoryRunsPastStartupWithExternalPress(GameTestHelper helper) throws IOException {
        var line = new WorkshopLine(helper, new BlockPos(24, 2, 6), Rotation.CLOCKWISE_90);
        ExamplePrinter.print(line, WorkshopBlueprint.FACTORY, parts(), 2, PRINT - 1);
        helper.runAfterDelay(PRINT, () -> {
            helper.assertValueEqual(line.core().fuelCount(), 0, "no free fuel");
            helper.assertValueEqual(line.core().condensate(), 0, "empty header");
            helper.setBlock(line.at(18, 2, 2), AllBlocks.MECHANICAL_PRESS.getDefaultState().setValue(
                    BlockStateProperties.HORIZONTAL_FACING, line.rotation().rotate(Direction.EAST)));
            helper.setBlock(line.at(6, 1, -5), Blocks.WATER);
            helper.setBlock(line.at(6, 1, -3), Blocks.WATER);
            line.fill(line.at(12, 1, -1), COIFluids.ORIGINIUM_COOLANT.getSource(), 3000);
            stock(line, 14, 1, -1, Items.BLUE_ICE.getDefaultInstance());
            stock(line, 12, 3, 0, COIItems.PUREST_ORIGINIUM.asStack(CHARGES));
        });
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
            var world = helper.getLevel();
            var area = new AABB(helper.absolutePos(line.anchor()))
                    .minmax(new AABB(helper.absolutePos(line.at(17, 13, 7))));
            helper.assertTrue(world.getEntitiesOfClass(ItemEntity.class, area).isEmpty(), "no loose items");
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

    private static void stock(WorkshopLine line, int x, int y, int z, ItemStack stack) {
        Container bin = (Container) line.helper().getBlockEntity(line.at(x, y, z));
        line.helper().assertTrue(bin.isEmpty(), "empty at start");
        bin.setItem(0, stack);
        bin.setChanged();
    }

    private static ItemStack[] parts() {
        return new ItemStack[]{
                AllBlocks.FLUID_TANK.asStack(37), COIBlocks.CRYSTAL_BED.asStack(16),
                AllBlocks.MECHANICAL_BEARING.asStack(), AllBlocks.LINEAR_CHASSIS.asStack(4),
                AllBlocks.MECHANICAL_HARVESTER.asStack(8), AllBlocks.PORTABLE_STORAGE_INTERFACE.asStack(2),
                AllBlocks.BASIN.asStack(22), AllBlocks.MECHANICAL_MIXER.asStack(18),
                AllBlocks.COGWHEEL.asStack(63), AllBlocks.LARGE_COGWHEEL.asStack(3), AllBlocks.GEARBOX.asStack(4),
                AllBlocks.SHAFT.asStack(64), AllBlocks.SHAFT.asStack(41), AllBlocks.BLAZE_BURNER.asStack(5),
                AllBlocks.DEPLOYER.asStack(6), COIBlocks.COOLING_CHAMBER.asStack(2), AllBlocks.CHUTE.asStack(29),
                COIBlocks.POWER_CORE.asStack(), AllBlocks.MECHANICAL_ARM.asStack(2), AllBlocks.MECHANICAL_PUMP.asStack(6),
                AllBlocks.FLUID_PIPE.asStack(64), AllBlocks.FLUID_PIPE.asStack(48), AllBlocks.BRASS_CASING.asStack(5),
                AllBlocks.ANDESITE_CASING.asStack(32), AllBlocks.ORANGE_NIXIE_TUBE.asStack(12),
                AllBlocks.DISPLAY_LINK.asStack(3), AllBlocks.METAL_GIRDER.asStack(51), new ItemStack(Items.BARREL, 9),
                new ItemStack(Items.HOPPER, 32), AllBlocks.THRESHOLD_SWITCH.asStack(),
                Items.REDSTONE_TORCH.getDefaultInstance(), Items.LEVER.getDefaultInstance(),
                COIBlocks.CONDENSER.asStack(2), AllBlocks.DEPOT.asStack(2), new ItemStack(Items.GLASS, 6),
                new ItemStack(Items.STONE_BRICKS, 5)
        };
    }
}
