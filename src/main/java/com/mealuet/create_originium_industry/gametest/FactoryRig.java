package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.schematic.WorkshopBlueprint;
import com.simibubi.create.AllBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.Container;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Both factory blueprints ship empty. Test them with the same survival startup and press load. */
final class FactoryRig {
    static final int PRINT = 7200;

    private FactoryRig() {}

    static WorkshopLine print(GameTestHelper helper, WorkshopBlueprint plan) throws IOException {
        var line = new WorkshopLine(helper, new BlockPos(24, 2, 6), Rotation.CLOCKWISE_90);
        ExamplePrinter.print(line, plan, parts(plan), 2, PRINT - 1);
        return line;
    }

    static void prime(WorkshopLine line) {
        var helper = line.helper();
        helper.setBlock(line.at(18, 2, 2), AllBlocks.MECHANICAL_PRESS.getDefaultState().setValue(
                BlockStateProperties.HORIZONTAL_FACING, line.rotation().rotate(Direction.EAST)));
        startPlant(line);
    }

    static void startPlant(WorkshopLine line) {
        var helper = line.helper();
        helper.assertValueEqual(line.core().fuelCount(), 0, "no free fuel");
        helper.assertValueEqual(line.core().condensate(), 0, "empty header");
        helper.setBlock(line.at(6, 1, -5), Blocks.WATER);
        helper.setBlock(line.at(6, 1, -3), Blocks.WATER);
        line.fill(line.at(12, 1, -1), COIFluids.ORIGINIUM_COOLANT.getSource(), 3000);
        stock(line, 14, 1, -1, Items.BLUE_ICE.getDefaultInstance());
        stock(line, 12, 3, 0, COIItems.PUREST_ORIGINIUM.asStack(16));
    }

    private static void stock(WorkshopLine line, int x, int y, int z, ItemStack stack) {
        Container bin = (Container) line.helper().getBlockEntity(line.at(x, y, z));
        line.helper().assertTrue(bin.isEmpty(), "empty at start");
        bin.setItem(0, stack);
        bin.setChanged();
    }

    static void assertNoSpills(WorkshopLine line) {
        assertNoSpills(line, 17);
    }

    static void assertNoSpills(WorkshopLine line, int lastX) {
        var helper = line.helper();
        var area = new AABB(helper.absolutePos(line.anchor()))
                .minmax(new AABB(helper.absolutePos(line.at(lastX, 13, 7))));
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).isEmpty(), "no loose items");
    }

    static ItemStack[] parts(WorkshopBlueprint plan) {
        var parts = new ArrayList<>(List.of(
                AllBlocks.FLUID_TANK.asStack(37), COIBlocks.CRYSTAL_BED.asStack(16),
                AllBlocks.MECHANICAL_BEARING.asStack(), AllBlocks.LINEAR_CHASSIS.asStack(4),
                AllBlocks.MECHANICAL_HARVESTER.asStack(8), AllBlocks.PORTABLE_STORAGE_INTERFACE.asStack(2),
                AllBlocks.BASIN.asStack(22), AllBlocks.MECHANICAL_MIXER.asStack(18), AllBlocks.GEARBOX.asStack(4),
                AllBlocks.SHAFT.asStack(64), AllBlocks.SHAFT.asStack(41), AllBlocks.BLAZE_BURNER.asStack(5),
                AllBlocks.DEPLOYER.asStack(6), COIBlocks.COOLING_CHAMBER.asStack(2),
                COIBlocks.POWER_CORE.asStack(), AllBlocks.MECHANICAL_PUMP.asStack(6),
                AllBlocks.FLUID_PIPE.asStack(64), AllBlocks.FLUID_PIPE.asStack(48), AllBlocks.BRASS_CASING.asStack(5),
                AllBlocks.ANDESITE_CASING.asStack(32), AllBlocks.ORANGE_NIXIE_TUBE.asStack(12),
                AllBlocks.DISPLAY_LINK.asStack(3), AllBlocks.METAL_GIRDER.asStack(51), new ItemStack(Items.HOPPER, 32),
                Items.LEVER.getDefaultInstance(), COIBlocks.CONDENSER.asStack(2), AllBlocks.DEPOT.asStack(2),
                new ItemStack(Items.GLASS, 6), new ItemStack(Items.STONE_BRICKS, 5)));
        parts.addAll(switch (plan) {
            case FACTORY -> List.of(
                    AllBlocks.COGWHEEL.asStack(63), AllBlocks.LARGE_COGWHEEL.asStack(3), AllBlocks.CHUTE.asStack(29),
                    AllBlocks.MECHANICAL_ARM.asStack(2), new ItemStack(Items.BARREL, 9),
                    AllBlocks.THRESHOLD_SWITCH.asStack(), Items.REDSTONE_TORCH.getDefaultInstance());
            case DISPATCH -> List.of(
                    AllBlocks.COGWHEEL.asStack(64), AllBlocks.LARGE_COGWHEEL.asStack(4), AllBlocks.CHUTE.asStack(28),
                    AllBlocks.MECHANICAL_ARM.asStack(3), new ItemStack(Items.BARREL, 10),
                    AllBlocks.THRESHOLD_SWITCH.asStack(2), new ItemStack(Items.REDSTONE_TORCH, 2),
                    AllBlocks.ANDESITE_FUNNEL.asStack(2));
            default -> throw new IllegalArgumentException("Expected a self-powered factory");
        });
        return parts.toArray(ItemStack[]::new);
    }
}
