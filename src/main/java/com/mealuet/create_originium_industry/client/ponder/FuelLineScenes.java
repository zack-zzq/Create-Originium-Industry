package com.mealuet.create_originium_industry.client.ponder;

import com.mealuet.create_originium_industry.block.CoolingChamberBlock;
import com.mealuet.create_originium_industry.block.PowerCoreBlock;
import com.mealuet.create_originium_industry.block.WorkshopIndicator;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.reactor.CoolingKind;
import com.mealuet.create_originium_industry.core.reactor.ReactorShell;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.ponder.COIPonderKeys;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlock;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

import java.util.List;

/** Close-ups of the parts of the full-size schematic that are hard to see from the floor. */
public final class FuelLineScenes {
    private FuelLineScenes() {}

    public static void catalyst(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new IndustryScene(builder, COIPonderKeys.CATALYST_SUPPLY);
        var basin = util.grid().at(3, 2, 3);
        var station = new MixingStation(scene, basin);
        var buffer = basin.below().north();
        var pump = buffer.west();
        var tank = pump.west();
        var bed = tank.above();
        var catalyst = COIFluids.ORIGINIUM_CATALYST.getSource();
        var bucket = new ItemStack(COIFluids.ORIGINIUM_CATALYST.get().getBucket());
        station.show(util);
        var face = util.vector().blockSurface(basin, Direction.WEST);
        scene.caption(face);
        scene.overlay().showControls(face, Pointing.LEFT, 42).rightClick().withItem(bucket);
        scene.idle(22);
        scene.world().setFilterData(util.select().position(basin), BasinBlockEntity.class, bucket);
        scene.effects().indicateSuccess(basin);
        scene.idle(76);

        scene.caption(util.vector().topOf(basin));
        var mix = List.of(Items.SUGAR.getDefaultInstance(), Items.REDSTONE.getDefaultInstance(),
                Items.LAPIS_LAZULI.getDefaultInstance());
        for (ItemStack ingredient : mix) {
            scene.overlay().showControls(face, Pointing.LEFT, 16).withItem(ingredient);
            scene.idle(18);
        }
        station.mix(mix, Fluids.WATER);
        station.contents(ItemStack.EMPTY, catalyst);
        scene.caption(util.vector().centerOf(pump)).colored(PonderPalette.INPUT);
        scene.world().showSection(util.select().fromTo(tank, buffer), Direction.DOWN);
        scene.world().showSection(util.select().position(pump.north()), Direction.SOUTH);
        scene.idle(22);
        station.contents(ItemStack.EMPTY);
        var catchBasin = new MixingStation(scene, buffer);
        catchBasin.contents(ItemStack.EMPTY, catalyst);
        scene.world().setKineticSpeed(util.select().fromTo(pump, pump.north()), 32);
        scene.effects().rotationSpeedIndicator(pump.north());
        scene.idle(27);
        scene.world().modifyBlockEntity(tank, FluidTankBlockEntity.class,
                be -> be.getTankInventory().fill(new FluidStack(catalyst, 100), FluidAction.EXECUTE));
        catchBasin.contents(ItemStack.EMPTY);
        scene.effects().indicateSuccess(tank);
        scene.idle(49);

        scene.world().showSection(util.select().position(bed), Direction.DOWN);
        scene.caption(util.vector().topOf(bed));
        scene.overlay().showOutline(PonderPalette.GREEN, "space", util.select().position(bed.above()), 60);
        scene.idle(98);
        scene.world().showSection(util.select().position(bed.above()), Direction.UP);
        scene.caption(util.vector().centerOf(bed.above())).colored(PonderPalette.OUTPUT);
        FieldScenes.growCrystal(scene, bed.above());
        scene.world().modifyBlockEntity(tank, FluidTankBlockEntity.class,
                be -> be.getTankInventory().drain(25, FluidAction.EXECUTE));
        scene.effects().indicateSuccess(bed.above());
        scene.idle(15);
        scene.caption(util.vector().centerOf(buffer));
        scene.overlay().showOutline(PonderPalette.BLUE, "outlet", util.select().fromTo(tank, buffer), 68);
        station.showItem(bucket);
        scene.finish();
    }

    public static void sieves(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new IndustryScene(builder, COIPonderKeys.SIEVE_FEEDING);
        var basin = util.grid().at(3, 2, 3);
        var sieve = basin.north();
        var hand = basin.north(3);
        var bin = hand.above(2);
        var station = new MixingStation(scene, basin);
        station.show(util);
        scene.caption(util.vector().topOf(basin));
        for (var step : List.of(COIItems.ORIGINIUM_DUST.asStack(16), COIItems.ORIGINIUM_SHARD.asStack(4),
                COIItems.ORIGINIUM.asStack())) {
            scene.overlay().showControls(util.vector().centerOf(basin), Pointing.LEFT, 30).withItem(step);
            scene.idle(33);
        }
        var melt = COIFluids.MOLTEN_ORIGINIUM.getSource();
        var filtered = COIFluids.FILTERED_MOLTEN_ORIGINIUM.getSource();
        var culture = COIFluids.CULTURED_ORIGINIUM.getSource();
        scene.caption(util.vector().centerOf(basin));
        station.contents(ItemStack.EMPTY, melt);
        station.showItem(new ItemStack(COIFluids.MOLTEN_ORIGINIUM.get().getBucket()));
        scene.idle(98);
        scene.world().showSection(util.select().position(sieve.below()), Direction.DOWN);
        var drive = util.select().fromTo(hand, hand.east());
        scene.world().showSection(drive, Direction.SOUTH);
        scene.world().setKineticSpeed(drive, 32);
        scene.caption(util.vector().centerOf(hand));
        scene.overlay().showOutline(PonderPalette.INPUT, "reach", util.select().fromTo(hand.south(), sieve), 75);
        scene.idle(98);

        scene.world().showSection(util.select().fromTo(hand.above(), bin), Direction.DOWN);
        scene.caption(util.vector().centerOf(bin));
        scene.overlay().showControls(util.vector().topOf(bin), Pointing.DOWN, 42).withItem(COIBlocks.DUST_SIEVE.asStack());
        scene.idle(23);
        var deployer = util.select().position(hand);
        scene.world().modifyBlockEntityNBT(deployer, DeployerBlockEntity.class, nbt ->
                nbt.put("HeldItem", COIBlocks.DUST_SIEVE.asStack().saveOptional(scene.world().getHolderLookupProvider())));
        scene.world().moveDeployer(hand, 1, 18);
        scene.idle(19);
        scene.world().showSection(util.select().position(sieve), Direction.SOUTH);
        scene.world().modifyBlockEntityNBT(deployer, DeployerBlockEntity.class, nbt ->
                nbt.put("HeldItem", ItemStack.EMPTY.saveOptional(scene.world().getHolderLookupProvider())));
        scene.world().moveDeployer(hand, -1, 18);
        scene.effects().indicateSuccess(sieve);
        scene.idle(56);

        scene.caption(util.vector().centerOf(sieve.below())).colored(PonderPalette.OUTPUT);
        station.mix(ItemStack.EMPTY, melt);
        station.contents(ItemStack.EMPTY, filtered);
        scene.overlay().showControls(util.vector().centerOf(sieve.below()), Pointing.LEFT, 40)
                .withItem(COIItems.ORIGINIUM_DUST.asStack());
        scene.idle(48);

        // Show the two final stations in place of the filtration cutaway.
        scene.world().hideSection(util.select().fromTo(hand, bin).add(drive)
                .add(util.select().fromTo(sieve.below(), sieve)), Direction.NORTH);
        scene.idle(18);
        scene.caption(util.vector().centerOf(basin.below()));
        scene.world().setBlock(basin.below(), AllBlocks.BLAZE_BURNER.getDefaultState()
                .setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.KINDLED), false);
        station.mix(ItemStack.EMPTY, filtered, COIFluids.ORIGINIUM_CATALYST.getSource());
        scene.world().setBlock(basin.below(), COIBlocks.COOLING_CHAMBER.getDefaultState()
                .setValue(CoolingChamberBlock.COOLING, CoolingKind.SUPER), false);
        scene.overlay().showControls(util.vector().centerOf(basin.below()), Pointing.LEFT, 38)
                .withItem(Items.BLUE_ICE.getDefaultInstance());
        station.mix(ItemStack.EMPTY, culture);
        station.product(COIItems.PUREST_ORIGINIUM.asStack());
        scene.idle(55);
        scene.markAsFinished();
    }

    public static void reactor(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new IndustryScene(builder, COIPonderKeys.FUEL_SUPPLY);
        var cooler = util.grid().at(4, 1, 4);
        var sensor = cooler.north();
        var torch = sensor.west();
        var core = torch.above(2);
        var origin = cooler.above().west();
        var shaft = core.north(2);
        var drive = util.select().fromTo(shaft, shaft.east(2));

        var iceFeed = util.select().fromTo(cooler.east(), cooler.east().above());
        scene.world().showSection(iceFeed.add(util.select().position(cooler)), Direction.DOWN);
        scene.idle(14);
        scene.caption(util.vector().centerOf(cooler)).colored(PonderPalette.INPUT);
        scene.overlay().showOutline(PonderPalette.BLUE, "cooler", util.select().position(cooler), 65);
        scene.idle(40);
        scene.world().showSection(util.select().position(sensor), Direction.SOUTH);
        scene.idle(58);

        // Give the torch its own view before adding the casing and lever over it.
        scene.world().showSection(util.select().position(torch), Direction.EAST);
        scene.caption(util.vector().centerOf(torch)).colored(PonderPalette.RED);
        scene.idle(12);
        scene.effects().indicateRedstone(torch);
        scene.idle(34);
        scene.world().showSection(util.select().position(torch.above()), Direction.DOWN);
        scene.world().showSection(util.select().position(core.below().north()), Direction.SOUTH);
        scene.idle(14);
        var vessel = util.select().fromTo(origin, origin.offset(1, 1, 1));
        scene.world().showSection(vessel, Direction.DOWN);
        scene.world().modifyBlockEntity(origin, FluidTankBlockEntity.class, tank -> {
            tank.setWidth(2);
            tank.setHeight(2);
            tank.applyFluidTankSize(8);
        });
        for (BlockPos tank : BlockPos.betweenClosed(origin, origin.offset(1, 1, 1))) {
            if (!tank.equals(origin))
                scene.world().modifyBlockEntity(tank.immutable(), FluidTankBlockEntity.class,
                        part -> part.setController(origin));
        }
        scene.idle(18);
        scene.world().showSection(util.select().position(core), Direction.SOUTH);
        ReactorScenes.showShell(scene, new ReactorShell(core, origin, 2, 2));
        scene.world().showSection(drive, Direction.DOWN);
        scene.idle(20);

        scene.caption(util.vector().centerOf(core.above()));
        scene.overlay().showControls(util.vector().topOf(origin.above()), Pointing.DOWN, 38)
                .withItem(new ItemStack(COIFluids.ORIGINIUM_COOLANT.get().getBucket()));
        scene.world().modifyBlockEntity(origin, FluidTankBlockEntity.class, tank -> tank.getTankInventory()
                .fill(new FluidStack((Fluid) COIFluids.ORIGINIUM_COOLANT.getSource(), 3000), FluidAction.EXECUTE));
        scene.idle(28);
        scene.world().showSection(util.select().fromTo(core.above(), core.above(2)), Direction.DOWN);
        scene.idle(18);
        scene.overlay().showControls(util.vector().topOf(core.above(2)), Pointing.DOWN, 46)
                .withItem(COIItems.PUREST_ORIGINIUM.asStack());
        scene.idle(52);

        scene.caption(util.vector().centerOf(cooler)).colored(PonderPalette.GREEN);
        scene.overlay().showControls(util.vector().topOf(cooler.east().above()), Pointing.DOWN, 42)
                .withItem(Items.BLUE_ICE.getDefaultInstance());
        scene.idle(24);
        scene.world().modifyBlock(cooler, state -> state.setValue(CoolingChamberBlock.COOLING, CoolingKind.SUPER), false);
        scene.world().modifyBlock(sensor, state -> state.setValue(ThresholdSwitchBlock.LEVEL, 3), false);
        scene.world().modifyBlock(torch, state -> state.setValue(BlockStateProperties.LIT, false), false);
        scene.world().modifyBlock(core, state -> state.setValue(PowerCoreBlock.INDICATOR, WorkshopIndicator.STABLE), false);
        scene.world().setKineticSpeed(drive, COIConfig.DEFAULT_REACTOR_GENERATED_RPM);
        scene.effects().rotationSpeedIndicator(shaft.east(2));
        scene.idle(74);

        scene.caption(util.vector().centerOf(torch)).colored(PonderPalette.RED);
        scene.world().modifyBlock(sensor, state -> state.setValue(ThresholdSwitchBlock.LEVEL, 1), false);
        scene.world().modifyBlock(torch, state -> state.setValue(BlockStateProperties.LIT, true), false);
        scene.effects().indicateRedstone(torch);
        scene.overlay().showOutline(PonderPalette.RED, "manual", util.select().position(core.below().north()), 55);
        scene.idle(52);
        scene.world().setKineticSpeed(drive, 0);
        scene.world().modifyBlock(core, state -> state.setValue(PowerCoreBlock.INDICATOR,
                WorkshopIndicator.INDUSTRIAL), false);
        scene.idle(46);
        scene.caption(util.vector().centerOf(core));
        scene.overlay().showControls(util.vector().topOf(core.above(2)), Pointing.DOWN, 62)
                .withItem(AllBlocks.SCHEMATIC_TABLE.asStack());
        scene.finish();
    }
}
