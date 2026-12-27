package com.mealuet.create_originium_industry.client.ponder;

import com.mealuet.create_originium_industry.block.CoolingChamberBlock;
import com.mealuet.create_originium_industry.block.PowerCoreBlock;
import com.mealuet.create_originium_industry.block.WorkshopIndicator;
import com.mealuet.create_originium_industry.core.reactor.CoolingKind;
import com.mealuet.create_originium_industry.core.reactor.ReactorShell;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.ponder.COIPonderKeys;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** A visible return circuit, small enough to rebuild from the Ponder scene. */
public final class FactoryScenes {
    private FactoryScenes() {}

    public static void recovery(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new IndustryScene(builder, COIPonderKeys.FACTORY_RECOVERY);
        var base = util.grid().at(3, 2, 4);
        var core = base.north();
        var cooler = base.below();
        var shaft = core.north(2);
        var socket = base.east().above();
        var pump = socket.above();
        var basin = base.west().above();
        var mix = new MixingStation(scene, basin);
        var ice = Items.BLUE_ICE.getDefaultInstance();

        showVessel(scene, util, base);
        scene.world().showSection(util.select().position(shaft), Direction.DOWN);
        scene.idle(15);
        scene.caption(util.vector().centerOf(cooler)).colored(PonderPalette.INPUT);
        scene.overlay().showControls(util.vector().centerOf(cooler), Pointing.DOWN, 36).rightClick().withItem(ice);
        scene.idle(25);
        scene.world().modifyBlock(cooler, state -> state.setValue(CoolingChamberBlock.COOLING, CoolingKind.SUPER), false);
        scene.world().modifyBlock(core, state -> state.setValue(PowerCoreBlock.INDICATOR, WorkshopIndicator.STABLE), false);
        scene.world().setKineticSpeed(util.select().position(shaft), 32);
        scene.effects().rotationSpeedIndicator(shaft);
        scene.idle(73);

        scene.caption(util.vector().topOf(base.east()));
        scene.overlay().showControls(util.vector().topOf(base.east()), Pointing.DOWN, 38)
                .rightClick().withItem(COIBlocks.CONDENSER.asStack());
        scene.idle(25);
        scene.world().showSection(util.select().position(socket), Direction.DOWN);
        scene.effects().indicateSuccess(socket);
        scene.idle(73);

        var returnDrive = util.select().fromTo(shaft.east(), shaft.east().above(2))
                .add(util.select().fromTo(pump, pump.north(2)));
        scene.world().showSection(returnDrive, Direction.DOWN);
        scene.world().setKineticSpeed(returnDrive, 32);
        scene.world().setKineticSpeed(util.select().position(pump.north(2)).add(util.select().position(pump)), -32);
        scene.caption(util.vector().centerOf(pump)).colored(PonderPalette.OUTPUT);
        scene.effects().rotationSpeedIndicator(pump);
        scene.idle(44);
        var pipe = util.select().fromTo(pump.above(), pump.above().west())
                .add(util.select().fromTo(base.above(), base.above(2)));
        scene.world().showSection(pipe, Direction.DOWN);
        scene.overlay().showOutline(PonderPalette.OUTPUT, "outlet", pipe, 44);
        scene.idle(54);

        var mixer = basin.above(2);
        var train = util.select().fromTo(mixer.north(2), mixer.north(2).east(2))
                .add(util.select().fromTo(mixer.north(), mixer));
        var feed = util.select().fromTo(basin.below(2), basin.below());
        scene.world().showSection(feed.add(util.select().position(basin)), Direction.DOWN);
        scene.world().showSection(train, Direction.DOWN);
        scene.world().setKineticSpeed(train, -32);
        scene.world().setKineticSpeed(util.select().position(mixer.north(2).east())
                .add(util.select().position(mixer.north())), 32);
        scene.idle(18);
        var filter = util.vector().blockSurface(basin, Direction.WEST);
        scene.caption(filter);
        scene.overlay().showControls(filter, Pointing.LEFT, 40).rightClick().withItem(ice);
        scene.idle(22);
        scene.world().setFilterData(util.select().position(basin), BasinBlockEntity.class, ice);
        scene.effects().indicateSuccess(basin);
        scene.idle(76);

        scene.caption(util.vector().topOf(basin)).colored(PonderPalette.INPUT);
        scene.overlay().showControls(filter, Pointing.DOWN, 32).withItem(Items.WATER_BUCKET.getDefaultInstance());
        scene.idle(22);
        Fluid condensate = COIFluids.REACTOR_CONDENSATE.getSource();
        mix.mixFluids(new FluidStack(condensate, 300), new FluidStack(Fluids.WATER, 1000));
        mix.product(ice);
        scene.idle(26);
        scene.caption(util.vector().centerOf(cooler.west())).colored(PonderPalette.GREEN);
        mix.contents(ItemStack.EMPTY);
        scene.overlay().showOutline(PonderPalette.GREEN, "return", feed, 55);
        scene.effects().indicateSuccess(cooler);
        scene.finish();
    }

    static void showVessel(IndustryScene scene, SceneBuildingUtil util, BlockPos base) {
        var cooler = base.below();
        var core = base.north();
        scene.world().showSection(util.select().position(cooler), Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(util.select().fromTo(base, base.south().east()), Direction.DOWN);
        scene.world().modifyBlockEntity(base, FluidTankBlockEntity.class, tank -> {
            tank.setWidth(2);
            tank.setHeight(1);
            tank.applyFluidTankSize(4);
            Fluid coolant = COIFluids.ORIGINIUM_COOLANT.getSource();
            tank.getTankInventory().fill(new FluidStack(coolant, 3000), FluidAction.EXECUTE);
        });
        for (BlockPos tank : BlockPos.betweenClosed(base, base.south().east())) {
            if (!tank.equals(base)) scene.world().modifyBlockEntity(tank.immutable(),
                    FluidTankBlockEntity.class, part -> part.setController(base));
        }
        scene.world().showSection(util.select().position(core), Direction.SOUTH);
        ReactorScenes.showShell(scene, new ReactorShell(core, base, 2, 1));
    }
}
