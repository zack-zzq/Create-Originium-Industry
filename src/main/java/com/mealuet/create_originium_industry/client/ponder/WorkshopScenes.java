package com.mealuet.create_originium_industry.client.ponder;

import com.mealuet.create_originium_industry.block.CoolingChamberBlock;
import com.mealuet.create_originium_industry.block.PowerCoreBlock;
import com.mealuet.create_originium_industry.block.WorkshopIndicator;
import com.mealuet.create_originium_industry.core.reactor.CoolingKind;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.ponder.COIPonderKeys;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlock;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** Cut away the gear train to expose the two interlocks before running the actual station layout. */
public final class WorkshopScenes {
    private WorkshopScenes() {}

    public static void restart(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new IndustryScene(builder, COIPonderKeys.WORKSHOP_RESTART);
        scene.scaleSceneView(.90f * scene.getScene().getScaleFactor());
        scene.setSceneOffsetY(-.4f);
        var base = util.grid().at(3, 3, 3);
        var core = base.north();
        var cold = core.below();
        var torch = base.west();
        var store = torch.below();
        var hopper = core.above().east();
        var basin = torch.west().above();
        var press = core.north(2).east(3);
        var spring = store.south();
        var ice = Items.BLUE_ICE.getDefaultInstance();

        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(util.select().fromTo(0, 2, 4, 4, 2, 6), Direction.DOWN);
        scene.idle(12);
        scene.caption(util.vector().topOf(spring));
        for (var source : new BlockPos[]{spring, spring.west().south()}) {
            scene.overlay().showControls(util.vector().topOf(source), Pointing.DOWN, 26)
                    .rightClick().withItem(Items.WATER_BUCKET.getDefaultInstance());
            scene.idle(10);
            scene.world().setBlock(source, Blocks.WATER.defaultBlockState(), false);
            scene.idle(20);
        }
        scene.world().setBlock(spring.west(), Blocks.WATER.defaultBlockState(), false);
        scene.world().setBlock(spring.south(), Blocks.WATER.defaultBlockState(), false);
        scene.overlay().showOutline(PonderPalette.BLUE, "spring", util.select().fromTo(spring, spring.west().south()), 38);
        scene.idle(38);

        scene.world().showSection(util.select().position(cold), Direction.DOWN);
        FactoryScenes.showVessel(scene, util, base);
        scene.idle(10);
        scene.caption(util.vector().centerOf(cold));
        scene.overlay().showControls(util.vector().topOf(base), Pointing.DOWN, 45)
                .withItem(new ItemStack(COIFluids.ORIGINIUM_COOLANT.get().getBucket(), 3));
        scene.overlay().showOutline(PonderPalette.RED, "cold", util.select().position(cold), 75);
        scene.idle(98);

        // From the south the player can see both the torch and the hopper it powers.
        scene.rotateCameraY(-105);
        scene.idle(27);
        scene.world().showSection(util.select().fromTo(store.west(), store), Direction.EAST);
        scene.world().showSection(util.select().fromTo(torch, torch.north()), Direction.DOWN);
        lock(scene, torch, true);
        scene.idle(12);
        scene.caption(util.vector().centerOf(store)).colored(PonderPalette.INPUT);
        scene.overlay().showControls(util.vector().blockSurface(store, Direction.WEST), Pointing.LEFT, 38).withItem(ice);
        scene.effects().indicateRedstone(torch);
        scene.overlay().showOutline(PonderPalette.RED, "ice", util.select().position(store), 88);
        scene.idle(98);

        scene.world().showSection(util.select().fromTo(hopper.west(), hopper), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(hopper.below(), hopper.below().north()), Direction.SOUTH);
        scene.idle(12);
        scene.caption(util.vector().topOf(hopper));
        deliver(scene, util, hopper, torch);
        run(scene, base, true);
        scene.effects().indicateSuccess(cold);
        scene.idle(28);
        lock(scene, torch, true);
        scene.idle(26);

        scene.rotateCameraY(105);
        scene.idle(26);
        scene.world().showSection(util.select().fromTo(2, 2, 0, 6, 3, 0), Direction.DOWN);
        scene.idle(10);
        scene.caption(util.vector().centerOf(press)).colored(PonderPalette.OUTPUT);
        drive(scene, util, 32);
        scene.effects().rotationSpeedIndicator(press);
        scene.world().showSection(util.select().fromTo(0, 3, 3, 1, 4, 4), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(2, 4, 3, 4, 6, 3), Direction.DOWN);
        var pumpDrive = util.select().fromTo(4, 4, 0, 4, 5, 2).substract(util.select().position(hopper));
        scene.world().showSection(pumpDrive, Direction.DOWN);
        scene.world().setFilterData(util.select().position(basin), BasinBlockEntity.class, ice);
        scene.world().showSection(util.select().fromTo(0, 4, 0, 2, 6, 2), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(0, 5, 3, 1, 6, 3), Direction.DOWN);
        scene.idle(14);
        pressSheet(scene, press);
        scene.effects().rotationSpeedIndicator(basin.above(2));
        scene.idle(54);

        // Look past the large cogs at the mixer's descent into the basin.
        scene.rotateCameraY(-108);
        scene.idle(33);
        scene.caption(util.vector().blockSurface(basin, Direction.SOUTH));
        var mix = new MixingStation(scene, basin);
        Fluid condensate = COIFluids.REACTOR_CONDENSATE.getSource();
        mix.mixFluids(new FluidStack(condensate, 300), new FluidStack(Fluids.WATER, 1000));
        mix.product(ice);
        scene.idle(14);
        mix.contents(ItemStack.EMPTY);
        scene.overlay().showOutline(PonderPalette.GREEN, "spare", util.select().position(store), 40);
        scene.effects().indicateRedstone(torch);
        scene.idle(32);

        // Let the last charge and all its cold expire before the next shipment.
        drive(scene, util, 0);
        run(scene, base, false);
        scene.idle(25);
        scene.caption(util.vector().centerOf(store));
        deliver(scene, util, hopper, torch);
        run(scene, base, true);
        drive(scene, util, 32);
        lock(scene, torch, true);
        scene.rotateCameraY(108);
        scene.idle(26);
        pressSheet(scene, press);
        scene.finishAfter(34);
    }

    private static void lock(IndustryScene scene, BlockPos torch, boolean locked) {
        scene.world().modifyBlock(torch.north(), state -> state.setValue(ThresholdSwitchBlock.LEVEL, locked ? 0 : 1), false);
        scene.world().modifyBlock(torch, state -> state.setValue(BlockStateProperties.LIT, locked), false);
        scene.world().modifyBlock(torch.below(), state -> state.setValue(BlockStateProperties.ENABLED, !locked), false);
    }

    private static void deliver(IndustryScene scene, SceneBuildingUtil util, BlockPos hopper, BlockPos torch) {
        scene.overlay().showControls(util.vector().topOf(hopper), Pointing.DOWN, 28)
                .withItem(COIItems.PUREST_ORIGINIUM.asStack());
        scene.idle(20);
        lock(scene, torch, false);
        scene.overlay().showOutline(PonderPalette.GREEN, "unlock", util.select().position(torch.below()), 24);
        scene.idle(24);
    }

    private static void run(IndustryScene scene, BlockPos base, boolean on) {
        scene.world().modifyBlock(base.below(), state -> state.setValue(CoolingChamberBlock.COOLING,
                on ? CoolingKind.SUPER : CoolingKind.IDLE), false);
        scene.world().modifyBlock(base.north().below(), state -> state.setValue(ThresholdSwitchBlock.LEVEL, on ? 3 : 0), false);
        scene.world().modifyBlock(base.north(), state -> state.setValue(PowerCoreBlock.INDICATOR,
                on ? WorkshopIndicator.STABLE : WorkshopIndicator.INDUSTRIAL), false);
    }

    private static void pressSheet(IndustryScene scene, BlockPos press) {
        scene.world().modifyBlockEntity(press.below(2), DepotBlockEntity.class,
                depot -> depot.setHeldItem(Items.COPPER_INGOT.getDefaultInstance()));
        scene.world().modifyBlockEntity(press, MechanicalPressBlockEntity.class,
                be -> be.getPressingBehaviour().start(PressingBehaviour.Mode.BELT));
        scene.idle(30);
        scene.world().modifyBlockEntity(press.below(2), DepotBlockEntity.class,
                depot -> depot.setHeldItem(AllItems.COPPER_SHEET.asStack()));
        scene.effects().indicateSuccess(press.below(2));
    }

    private static void drive(IndustryScene scene, SceneBuildingUtil util, int rpm) {
        var s = util.select();
        scene.world().setKineticSpeed(s.fromTo(2, 3, 0, 4, 3, 0).add(s.fromTo(4, 4, 0, 4, 5, 0))
                .add(s.position(4, 5, 2)), rpm);
        scene.world().setKineticSpeed(s.fromTo(5, 3, 0, 6, 3, 0).add(s.position(2, 4, 0))
                .add(s.position(4, 5, 1)).add(s.position(4, 5, 3)), -rpm);
        scene.world().setKineticSpeed(s.fromTo(1, 4, 1, 1, 5, 1), 2 * rpm);
        scene.world().setKineticSpeed(s.fromTo(0, 5, 2, 0, 6, 2).add(s.position(0, 3, 4)), -4 * rpm);
        scene.world().setKineticSpeed(s.fromTo(0, 3, 3, 0, 5, 3).add(s.position(1, 3, 4)), 4 * rpm);
        scene.world().setKineticSpeed(s.position(1, 6, 3), 8 * rpm);
    }
}
