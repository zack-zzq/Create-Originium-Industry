package com.mealuet.create_originium_industry.client.ponder;

import com.mealuet.create_originium_industry.block.CoolingChamberBlock;
import com.mealuet.create_originium_industry.block.PowerCoreBlock;
import com.mealuet.create_originium_industry.block.WorkshopIndicator;
import com.mealuet.create_originium_industry.core.reactor.CoolingKind;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.ponder.COIPonderKeys;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity.Phase;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlockEntity;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlock;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.Selection;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** A working cutaway of the dispatch arm with its drive on the far side of the two funnels. */
public final class DispatchScenes {
    private DispatchScenes() {}

    public static void surplus(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new IndustryScene(builder, COIPonderKeys.SURPLUS_FUEL);
        var base = util.grid().at(3, 2, 4);
        var core = base.north();
        var shaft = core.north(2);
        var sensor = core.west();
        var torch = sensor.north();
        var export = torch.above();
        var intake = export.east();
        var barrel = export.south();
        var arm = shaft.above(2);
        var basin = core.east().above(3);
        var gauge = torch.west().below();
        var tube = util.select().position(gauge);
        var fuel = COIItems.PUREST_ORIGINIUM.asStack();

        FactoryScenes.showVessel(scene, util, base);
        scene.world().modifyBlock(base.below(), state -> state.setValue(CoolingChamberBlock.COOLING, CoolingKind.SUPER), false);
        scene.world().modifyBlock(core, state -> state.setValue(PowerCoreBlock.INDICATOR, WorkshopIndicator.STABLE), false);
        var axle = util.select().fromTo(shaft, shaft.east(2));
        scene.world().showSection(axle, Direction.DOWN);
        scene.world().setKineticSpeed(axle, 32);
        scene.world().showSection(util.select().position(core.above()), Direction.DOWN);
        scene.idle(14);
        scene.caption(util.vector().topOf(core.above())).colored(PonderPalette.INPUT);
        scene.overlay().showControls(util.vector().topOf(core.above()), Pointing.DOWN, 32)
                .withItem(COIItems.PUREST_ORIGINIUM.asStack(16));
        scene.idle(35);
        scene.world().showSection(util.select().fromTo(base.above(), base.above().west()), Direction.DOWN);
        scene.world().showSection(tube, Direction.DOWN);
        display(scene, tube, 15);
        scene.effects().indicateSuccess(gauge);
        scene.idle(64);

        scene.world().showSection(util.select().position(sensor), Direction.EAST);
        scene.idle(12);
        scene.caption(util.vector().centerOf(sensor));
        scene.overlay().showControls(util.vector().blockSurface(sensor, Direction.WEST), Pointing.LEFT, 40).rightClick();
        scene.world().modifyBlock(sensor, state -> state.setValue(ThresholdSwitchBlock.LEVEL, 1), false);
        scene.idle(98);

        scene.world().showSection(util.select().position(torch), Direction.SOUTH);
        scene.effects().indicateRedstone(torch);
        scene.idle(12);
        scene.caption(util.vector().centerOf(torch)).colored(PonderPalette.RED);
        scene.world().showSection(util.select().position(barrel), Direction.DOWN);
        scene.idle(12);
        scene.world().showSection(util.select().fromTo(export, intake), Direction.SOUTH);
        scene.overlay().showOutline(PonderPalette.RED, "locked", util.select().position(export), 66);
        scene.idle(86);

        scene.world().showSection(util.select().fromTo(basin.below(), basin), Direction.DOWN);
        scene.world().modifyBlock(basin.below(), state -> state.setValue(CoolingChamberBlock.COOLING, CoolingKind.SUPER), false);
        scene.idle(12);
        scene.caption(util.vector().topOf(basin));
        scene.overlay().showControls(util.vector().topOf(basin), Pointing.DOWN, 35)
                .rightClick().withItem(AllBlocks.MECHANICAL_ARM.asStack());
        scene.overlay().showOutline(PonderPalette.INPUT, "take", util.select().position(basin), 40);
        scene.idle(41);
        scene.overlay().showOutline(PonderPalette.OUTPUT, "put", util.select().fromTo(intake, export), 49);
        scene.idle(22);
        var gears = util.select().fromTo(arm.east().below(), arm.east());
        scene.world().showSection(gears, Direction.DOWN);
        scene.world().setKineticSpeed(gears, -32);
        scene.world().showSection(util.select().position(arm), Direction.DOWN);
        scene.world().setKineticSpeed(util.select().position(arm), 32);
        scene.effects().rotationSpeedIndicator(arm);
        scene.idle(36);

        scene.caption(util.vector().centerOf(intake)).colored(PonderPalette.GREEN);
        deliver(scene, basin, arm, intake, 0, fuel);
        display(scene, tube, 16);
        scene.idle(22);

        // Skip ahead through the rest of the warm-up. The export torch goes dark at 24.
        for (int spare = 17; spare <= 24; spare++) {
            display(scene, tube, spare);
            scene.idle(4);
        }
        scene.world().modifyBlock(sensor, state -> state.setValue(ThresholdSwitchBlock.LEVEL, 2), false);
        lock(scene, torch, false);
        scene.caption(util.vector().centerOf(barrel)).colored(PonderPalette.OUTPUT);
        deliver(scene, basin, arm, export, 1, fuel);
        scene.overlay().showControls(util.vector().topOf(barrel), Pointing.DOWN, 30).withItem(fuel);
        scene.idle(36);

        scene.caption(util.vector().centerOf(gauge));
        scene.idle(12);
        for (int spare = 23; spare >= 16; spare--) {
            display(scene, tube, spare);
            scene.idle(4);
        }
        lock(scene, torch, true);
        scene.effects().indicateRedstone(torch);
        scene.overlay().showOutline(PonderPalette.GREEN, "return", util.select().position(intake), 55);
        scene.finish(44);
    }

    private static void display(IndustryScene scene, Selection tube, int spare) {
        // Ponder runs on a client level. Feed it the same resolved text as a Display Link update.
        scene.world().modifyBlockEntityNBT(tube, NixieTubeBlockEntity.class, nbt -> {
            var text = Component.Serializer.toJson(Component.literal(Integer.toString(spare)),
                    scene.world().getHolderLookupProvider());
            nbt.putString("RawCustomText", text);
            nbt.putString("CustomText", text);
            nbt.putInt("CustomTextIndex", 0);
        });
    }

    private static void lock(IndustryScene scene, BlockPos torch, boolean locked) {
        scene.world().modifyBlock(torch, state -> state.setValue(BlockStateProperties.LIT, locked), false);
        scene.world().modifyBlock(torch.above(), state -> state.setValue(BlockStateProperties.POWERED, locked), false);
    }

    private static void deliver(IndustryScene scene, BlockPos basin, BlockPos arm, BlockPos funnel,
                                int output, ItemStack fuel) {
        var batch = new MixingStation(scene, basin);
        batch.contents(fuel);
        scene.world().instructArm(arm, Phase.MOVE_TO_INPUT, ItemStack.EMPTY, 0);
        scene.idle(33);
        batch.contents(ItemStack.EMPTY);
        scene.world().instructArm(arm, Phase.SEARCH_OUTPUTS, fuel, -1);
        scene.idle(16);
        scene.world().instructArm(arm, Phase.MOVE_TO_OUTPUT, fuel, output);
        scene.idle(33);
        scene.world().flapFunnel(funnel, false);
        scene.world().instructArm(arm, Phase.SEARCH_INPUTS, ItemStack.EMPTY, -1);
        scene.effects().indicateSuccess(funnel);
    }
}
