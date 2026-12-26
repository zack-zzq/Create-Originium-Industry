package com.mealuet.create_originium_industry.client.ponder;

import com.mealuet.create_originium_industry.block.CoolingChamberBlock;
import com.mealuet.create_originium_industry.core.reactor.CoolingKind;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.ponder.COIPonderKeys;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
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
        scene.world().setBlock(burner, COIBlocks.COOLING_CHAMBER.getDefaultState(), false);
        Vec3 grille = util.vector().blockSurface(burner, Direction.NORTH);
        scene.overlay().showControls(grille, Pointing.LEFT, 38).rightClick().withItem(new ItemStack(Items.SNOWBALL));
        scene.idle(16);
        scene.world().modifyBlock(burner, state -> state.setValue(CoolingChamberBlock.COOLING, CoolingKind.NORMAL), false);
        scene.idle(44);

        scene.caption(grille).colored(PonderPalette.GREEN);
        cool(scene, station, burner, grille, COIFluids.CULTURED_ORIGINIUM.getSource());
        scene.idle(AFTER_MIX);

        // Rewind to the culture, then show the alternative route in the same basin.
        scene.world().setBlock(burner, AllBlocks.BLAZE_BURNER.getDefaultState()
                .setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SEETHING), false);
        scene.caption(util.vector().centerOf(burner)).colored(PonderPalette.RED);
        station.mix(ItemStack.EMPTY, COIFluids.CULTURED_ORIGINIUM.getSource());
        station.contents(ItemStack.EMPTY, COIFluids.PUREST_MOLTEN_ORIGINIUM.getSource());
        station.showItem(new ItemStack(COIFluids.PUREST_MOLTEN_ORIGINIUM.get().getBucket()));
        scene.idle(AFTER_MIX);

        scene.world().setBlock(burner, COIBlocks.COOLING_CHAMBER.getDefaultState(), false);
        scene.caption(grille).colored(PonderPalette.BLUE);
        cool(scene, station, burner, grille, COIFluids.PUREST_MOLTEN_ORIGINIUM.getSource());
        scene.finish(MixingStation.MIX_TICKS);
    }

    private static void cool(IndustryScene scene, MixingStation station, net.minecraft.core.BlockPos pos,
                             Vec3 grille, Fluid fluid) {
        scene.overlay().showControls(grille, Pointing.LEFT, 36).rightClick().withItem(new ItemStack(Items.BLUE_ICE));
        scene.idle(16);
        scene.world().modifyBlock(pos, state -> state.setValue(CoolingChamberBlock.COOLING, CoolingKind.SUPER), false);
        station.mix(ItemStack.EMPTY, fluid);
        station.product(COIItems.PUREST_ORIGINIUM.asStack());
    }
}
