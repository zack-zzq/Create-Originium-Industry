package com.mealuet.create_originium_industry.client.ponder;

import com.mealuet.create_originium_industry.block.DustMeterBlock;
import com.mealuet.create_originium_industry.core.oridust.DustLevel;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.ponder.COIPonderKeys;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

public final class DustScenes {
    private DustScenes() {}

    public static void generation(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new IndustryScene(builder, COIPonderKeys.DUST_GENERATION);
        var mill = util.grid().at(2, 1, 3);
        var meter = util.grid().at(4, 1, 1);
        var gears = util.select().fromTo(mill, mill.east(2));
        scene.world().showSection(gears, Direction.DOWN);
        scene.idle(12);
        scene.world().setKineticSpeed(gears, 32);
        scene.world().setKineticSpeed(util.select().position(mill.east()), -32);

        Vec3 top = util.vector().topOf(mill);
        scene.caption(top);
        var ore = scene.world().createItemEntity(top.add(0, 0.7, 0), Vec3.ZERO, COIItems.RAW_ORIGINIUM.asStack());
        scene.idle(24);
        scene.world().modifyEntity(ore, Entity::discard);
        scene.overlay().showControls(top, Pointing.DOWN, 45).withItem(COIItems.ORIGINIUM_SHARD.asStack());
        scene.idle(74);

        scene.caption(top).colored(PonderPalette.RED);
        scene.effects().emitParticles(top,
                scene.effects().simpleParticleEmitter(ParticleTypes.WHITE_ASH, new Vec3(0.05, 0.08, -0.04)), 0.5f, 48);
        scene.overlay().showOutline(PonderPalette.RED, "air", util.select().fromTo(1, 1, 1, 5, 1, 5), 62);
        scene.idle(98);

        scene.world().showSection(util.select().position(meter), Direction.DOWN);
        scene.idle(12);
        scene.caption(util.vector().blockSurface(meter, Direction.NORTH));
        scene.overlay().showControls(util.vector().topOf(meter), Pointing.DOWN, 48)
                .withItem(COIItems.ORIGINIUM_RESPIRATOR.asStack());
        for (var band : new DustLevel[]{DustLevel.LOW, DustLevel.MEDIUM, DustLevel.HIGH}) {
            scene.world().modifyBlock(meter, state -> state.setValue(DustMeterBlock.RISK, band), false);
            scene.idle(32);
        }

        scene.caption(util.vector().topOf(meter)).colored(PonderPalette.GREEN);
        scene.overlay().showControls(top, Pointing.DOWN, 75).withItem(COIItems.ORIGINIUM_RESPIRATOR.asStack());
        scene.overlay().showControls(util.vector().topOf(meter), Pointing.DOWN, 75)
                .withItem(COIItems.ORIGINIUM_FILTER_CANISTER.asStack());
        scene.finish();
    }

    public static void filterRecovery(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new IndustryScene(builder, COIPonderKeys.DUST_FILTER);
        var filter = util.grid().at(2, 2, 2);
        var basin = util.grid().at(4, 1, 2);
        var sieve = basin.north();
        var nozzle = basin.south();
        var drive = util.select().fromTo(filter, filter.south(3));
        var process = util.select().fromTo(sieve, basin);
        var fan = util.select().fromTo(nozzle, nozzle.south(2));

        scene.world().showSection(drive, Direction.DOWN);
        scene.idle(12);
        scene.overlay().showControls(util.vector().topOf(filter), Pointing.DOWN, 48)
                .rightClick().withItem(COIBlocks.DUST_SIEVE.asStack());
        scene.caption(util.vector().blockSurface(filter, Direction.NORTH));
        scene.idle(22);
        scene.world().setKineticSpeed(drive, 64);
        scene.effects().rotationSpeedIndicator(filter.south(3));
        scene.idle(76);

        var barrel = filter.below();
        scene.world().showSection(util.select().position(barrel), Direction.UP);
        scene.idle(10);
        scene.caption(util.vector().blockSurface(barrel, Direction.WEST)).colored(PonderPalette.GREEN);
        var output = util.vector().blockSurface(barrel, Direction.NORTH).add(0, 0, -0.3);
        scene.overlay().showControls(output, Pointing.RIGHT, 66)
                .withItem(COIItems.ORIGINIUM_DUST.asStack());
        scene.idle(98);

        var hopper = filter.above();
        var comparator = filter.west();
        scene.world().showSection(util.select().position(hopper), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(comparator.below(), comparator), Direction.EAST);
        scene.idle(12);
        scene.caption(util.vector().centerOf(comparator));
        scene.overlay().showControls(util.vector().topOf(hopper), Pointing.DOWN, 48)
                .withItem(COIBlocks.ALLOY_SIEVE.asStack());
        scene.idle(48);
        scene.overlay().showOutline(PonderPalette.GREEN, "wear", util.select().position(comparator), 42);
        scene.idle(50);
        scene.world().hideSection(util.select().fromTo(comparator.below(), filter.south(3).above()), Direction.UP);
        scene.idle(16);

        scene.world().showSection(util.select().position(basin), Direction.DOWN);
        scene.idle(8);
        scene.world().showSection(util.select().position(sieve), Direction.SOUTH);
        scene.idle(10);
        scene.caption(util.vector().blockSurface(basin, Direction.NORTH));
        scene.overlay().showOutline(PonderPalette.GREEN, "sieve", util.select().position(sieve), 42);
        scene.idle(45);
        scene.world().setBlock(sieve, COIBlocks.ALLOY_SIEVE.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.NORTH), false);
        scene.overlay().showControls(util.vector().topOf(sieve), Pointing.DOWN, 42)
                .withItem(COIBlocks.ALLOY_SIEVE.asStack());
        scene.idle(53);

        // Clear the path in front of the fan before showing the outlet.
        scene.world().hideSection(process, Direction.UP);
        scene.idle(15);
        scene.world().setBlocks(process, Blocks.AIR.defaultBlockState(), false);
        scene.world().showSection(fan, Direction.DOWN);
        scene.idle(15);
        scene.world().setKineticSpeed(fan, -64);
        Vec3 outlet = util.vector().blockSurface(nozzle, Direction.NORTH);
        scene.caption(outlet).colored(PonderPalette.INPUT);
        scene.effects().emitParticles(outlet,
                scene.effects().simpleParticleEmitter(ParticleTypes.CLOUD, new Vec3(0, 0, -0.15)), 0.4f, 52);
        scene.finish();
    }
}
