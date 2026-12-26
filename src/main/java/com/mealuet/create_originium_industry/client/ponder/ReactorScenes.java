package com.mealuet.create_originium_industry.client.ponder;

import com.mealuet.create_originium_industry.block.CoolingChamberBlock;
import com.mealuet.create_originium_industry.block.PowerCoreBlock;
import com.mealuet.create_originium_industry.core.reactor.CoolingKind;
import com.mealuet.create_originium_industry.block.WorkshopIndicator;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.ponder.COIPonderKeys;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class ReactorScenes {
    private ReactorScenes() {}

    public static void stability(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new IndustryScene(builder, COIPonderKeys.POWER_CORE);
        var core = util.grid().at(3, 2, 2);
        var housing = core.east();
        var chamber = core.below();
        var drive = util.select().fromTo(core, core.south(3));
        Vec3 hatch = util.vector().topOf(core);
        Vec3 face = util.vector().blockSurface(core, Direction.NORTH);

        scene.world().showSection(drive, Direction.DOWN);
        scene.idle(12);
        scene.world().showSection(util.select().position(housing), Direction.WEST);
        scene.idle(10);
        scene.caption(util.vector().topOf(housing));
        scene.overlay().showOutline(PonderPalette.OUTPUT, "support", util.select().position(housing), 44);
        scene.idle(45);
        scene.world().setBlock(housing, COIBlocks.CORE_HOUSING.getDefaultState(), false);
        scene.idle(53);

        scene.world().showSection(util.select().position(chamber), Direction.EAST);
        scene.idle(10);
        var cooler = util.vector().blockSurface(chamber, Direction.NORTH);
        scene.caption(cooler).colored(PonderPalette.INPUT);
        scene.overlay().showControls(cooler, Pointing.LEFT, 24).rightClick().withItem(new ItemStack(Items.ICE));
        scene.idle(12);
        scene.world().modifyBlock(chamber, state -> state.setValue(CoolingChamberBlock.COOLING, CoolingKind.NORMAL), false);
        scene.idle(14);
        for (int i = 0; i < 3; i++) {
            scene.overlay().showControls(hatch, Pointing.DOWN, 26).rightClick()
                    .withItem(new ItemStack(COIFluids.ORIGINIUM_COOLANT.get().getBucket()));
            scene.idle(33);
        }

        scene.caption(hatch);
        scene.overlay().showControls(hatch, Pointing.DOWN, 44)
                .rightClick().withItem(COIItems.PUREST_ORIGINIUM.asStack());
        scene.idle(24);
        scene.world().modifyBlock(core, state -> state.setValue(PowerCoreBlock.INDICATOR, WorkshopIndicator.STABLE), false);
        scene.world().setKineticSpeed(drive, COIConfig.DEFAULT_REACTOR_GENERATED_RPM);
        scene.effects().rotationSpeedIndicator(core.south(3));
        scene.idle(74);

        scene.overlay().showControls(hatch, Pointing.DOWN, 52).rightClick();
        scene.caption(face);
        scene.idle(98);

        scene.caption(face).colored(PonderPalette.GREEN);
        scene.idle(98);

        scene.world().setBlock(chamber, Blocks.AIR.defaultBlockState(), false);
        scene.world().modifyBlock(core, state -> state.setValue(PowerCoreBlock.INDICATOR, WorkshopIndicator.ALARM), false);
        scene.caption(face).colored(PonderPalette.RED);
        scene.effects().emitParticles(hatch,
                scene.effects().simpleParticleEmitter(ParticleTypes.SMOKE, new Vec3(0, 0.06, 0)), 0.4f, 60);
        scene.idle(98);

        scene.caption(hatch).colored(PonderPalette.OUTPUT);
        scene.overlay().showControls(hatch, Pointing.DOWN, 60).whileSneaking().rightClick();
        scene.idle(40);
        scene.world().setKineticSpeed(drive, 0);
        scene.world().modifyBlock(core, state -> state.setValue(PowerCoreBlock.INDICATOR, WorkshopIndicator.INDUSTRIAL), false);
        scene.effects().indicateSuccess(core);
        scene.idle(58);

        // Rewind to the alarm and show the consequence of leaving fuel in the core.
        scene.caption(face).colored(PonderPalette.RED);
        scene.world().modifyBlock(core, state -> state.setValue(PowerCoreBlock.INDICATOR, WorkshopIndicator.ALARM), false);
        scene.world().setKineticSpeed(drive, COIConfig.DEFAULT_REACTOR_GENERATED_RPM);
        scene.idle(30);
        scene.world().setKineticSpeed(drive, 0);
        var leak = core.above();
        scene.world().showSection(util.select().position(leak), Direction.DOWN);
        scene.overlay().showControls(util.vector().topOf(leak), Pointing.DOWN, 52)
                .withItem(new ItemStack(COIFluids.PUREST_MOLTEN_ORIGINIUM.get().getBucket()));
        scene.effects().emitParticles(util.vector().topOf(leak),
                scene.effects().simpleParticleEmitter(ParticleTypes.WHITE_ASH, new Vec3(0, 0.06, 0)), 0.6f, 52);
        scene.finish(30);
    }
}
