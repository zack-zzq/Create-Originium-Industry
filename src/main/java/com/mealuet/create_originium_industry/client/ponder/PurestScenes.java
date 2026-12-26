package com.mealuet.create_originium_industry.client.ponder;

import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.ponder.COIPonderKeys;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;

public final class PurestScenes {
    private static final int AFTER_MIX = 100 - MixingStation.MIX_TICKS;

    private PurestScenes() {}

    public static void supercooling(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new IndustryScene(builder, COIPonderKeys.PUREST_SUPERCOOLING);
        var basin = util.grid().at(3, 2, 3);
        var station = new MixingStation(scene, basin);
        var burner = basin.below();
        var attachment = basin.north();
        Vec3 lip = util.vector().topOf(basin);

        // Start cold. A hidden, live burner would contradict the actual basin gate.
        scene.world().setBlock(burner, Blocks.AIR.defaultBlockState(), false);
        station.show(util);
        scene.world().showSection(util.select().position(attachment), Direction.SOUTH);
        scene.idle(10);

        scene.caption(util.vector().blockSurface(basin, Direction.NORTH));
        station.showItem(new ItemStack(COIFluids.MOLTEN_ORIGINIUM.get().getBucket()));
        station.mix(ItemStack.EMPTY, COIFluids.MOLTEN_ORIGINIUM.getSource());
        station.contents(ItemStack.EMPTY, COIFluids.FILTERED_MOLTEN_ORIGINIUM.getSource());
        scene.idle(AFTER_MIX);

        scene.world().setBlock(burner, AllBlocks.BLAZE_BURNER.getDefaultState()
                .setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.KINDLED), false);
        scene.caption(util.vector().centerOf(burner)).colored(PonderPalette.OUTPUT);
        station.showItem(new ItemStack(COIFluids.ORIGINIUM_CATALYST.get().getBucket()));
        station.mix(ItemStack.EMPTY, COIFluids.FILTERED_MOLTEN_ORIGINIUM.getSource(),
                COIFluids.ORIGINIUM_CATALYST.getSource());
        station.contents(ItemStack.EMPTY, COIFluids.CULTURED_ORIGINIUM.getSource());
        scene.idle(AFTER_MIX);

        scene.world().setBlock(burner, Blocks.AIR.defaultBlockState(), false);
        scene.caption(util.vector().centerOf(burner)).colored(PonderPalette.INPUT);
        scene.overlay().showOutline(PonderPalette.RED, "heat", util.select().position(burner), 38);
        scene.idle(38);
        scene.world().setBlock(attachment, COIBlocks.COOLING_CHAMBER.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.NORTH), false);
        scene.overlay().showOutline(PonderPalette.BLUE, "chamber", util.select().position(attachment), 52);
        scene.idle(60);

        scene.caption(lip).colored(PonderPalette.GREEN);
        cool(station, Items.PACKED_ICE, COIFluids.CULTURED_ORIGINIUM.getSource());
        scene.idle(AFTER_MIX);

        // Rewind to the culture, then show the alternative route in the same basin.
        scene.world().setBlock(burner, AllBlocks.BLAZE_BURNER.getDefaultState()
                .setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SEETHING), false);
        scene.caption(util.vector().centerOf(burner)).colored(PonderPalette.RED);
        station.mix(ItemStack.EMPTY, COIFluids.CULTURED_ORIGINIUM.getSource());
        station.contents(ItemStack.EMPTY, COIFluids.PUREST_MOLTEN_ORIGINIUM.getSource());
        station.showItem(new ItemStack(COIFluids.PUREST_MOLTEN_ORIGINIUM.get().getBucket()));
        scene.idle(AFTER_MIX);

        scene.world().setBlock(burner, Blocks.AIR.defaultBlockState(), false);
        scene.caption(lip).colored(PonderPalette.BLUE);
        cool(station, Items.BLUE_ICE, COIFluids.PUREST_MOLTEN_ORIGINIUM.getSource());
        scene.finish(MixingStation.MIX_TICKS);
    }

    private static void cool(MixingStation station, Item ice, Fluid fluid) {
        var stack = new ItemStack(ice);
        station.showItem(stack);
        station.mix(stack, fluid);
        station.product(COIItems.PUREST_ORIGINIUM.asStack());
    }
}
