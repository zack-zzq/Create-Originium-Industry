package com.mealuet.create_originium_industry.client.ponder;

import com.mealuet.create_originium_industry.block.CoolingChamberBlock;
import com.mealuet.create_originium_industry.block.PowerCoreBlock;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.core.reactor.CoolingKind;
import com.mealuet.create_originium_industry.core.reactor.ReactorShell;
import com.mealuet.create_originium_industry.block.WorkshopIndicator;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.ponder.COIPonderKeys;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public final class ReactorScenes {
    private ReactorScenes() {}

    public static void stability(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new IndustryScene(builder, COIPonderKeys.POWER_CORE);
        var chamber = util.grid().at(3, 1, 4);
        var bottom = chamber.above();
        var top = bottom.above();
        var core = top.north();
        var shaft = core.north(2);
        var drive = util.select().fromTo(shaft, shaft.east(2));
        Vec3 hatch = util.vector().topOf(core);
        Vec3 face = util.vector().blockSurface(core, Direction.NORTH);
        Vec3 fill = util.vector().topOf(top);

        scene.world().setBlock(shaft, Blocks.AIR.defaultBlockState(), false);
        scene.world().showSection(util.select().position(chamber), Direction.DOWN);
        scene.idle(6);
        scene.world().showSection(util.select().fromTo(bottom, top), Direction.DOWN);
        scene.world().modifyBlockEntity(bottom, FluidTankBlockEntity.class, tank -> {
            tank.setHeight(2);
            tank.applyFluidTankSize(2);
        });
        scene.world().modifyBlockEntity(top, FluidTankBlockEntity.class, tank -> tank.setController(bottom));
        scene.idle(15);
        scene.caption(util.vector().blockSurface(top, Direction.NORTH));
        scene.overlay().showControls(fill, Pointing.DOWN, 32).rightClick().withItem(COIBlocks.POWER_CORE.asStack());
        scene.idle(26);
        scene.world().showSection(util.select().position(core), Direction.SOUTH);
        scene.idle(8);
        showShell(scene, new ReactorShell(core, bottom, 1, 2));
        scene.idle(64);

        scene.caption(face);
        scene.overlay().showControls(hatch, Pointing.DOWN, 40).rightClick().withItem(AllBlocks.SHAFT.asStack());
        scene.overlay().showOutline(PonderPalette.OUTPUT, "shaft", util.select().position(shaft), 36);
        scene.idle(35);
        scene.world().setBlock(shaft, AllBlocks.SHAFT.getDefaultState().setValue(ShaftBlock.AXIS, Direction.Axis.X), false);
        scene.world().showSection(drive, Direction.DOWN);
        scene.idle(63);

        var cooler = util.vector().blockSurface(chamber, Direction.NORTH);
        scene.caption(cooler).colored(PonderPalette.INPUT);
        scene.overlay().showControls(cooler, Pointing.LEFT, 24).rightClick().withItem(new ItemStack(Items.ICE));
        scene.idle(12);
        scene.world().modifyBlock(chamber, state -> state.setValue(CoolingChamberBlock.COOLING, CoolingKind.NORMAL), false);
        scene.idle(14);
        for (int i = 0; i < 3; i++) {
            scene.overlay().showControls(fill, Pointing.DOWN, 22).rightClick()
                    .withItem(new ItemStack(COIFluids.ORIGINIUM_COOLANT.get().getBucket()));
            scene.idle(10);
            scene.world().modifyBlockEntity(bottom, FluidTankBlockEntity.class, tank -> tank.getTankInventory()
                    .fill(new FluidStack((Fluid) COIFluids.ORIGINIUM_COOLANT.getSource(), 1000), FluidAction.EXECUTE));
            scene.idle(16);
        }

        scene.caption(hatch);
        scene.overlay().showControls(hatch, Pointing.DOWN, 44)
                .rightClick().withItem(COIItems.PUREST_ORIGINIUM.asStack());
        scene.idle(24);
        scene.world().modifyBlock(core, state -> state.setValue(PowerCoreBlock.INDICATOR, WorkshopIndicator.STABLE), false);
        scene.world().setKineticSpeed(drive, COIConfig.DEFAULT_REACTOR_GENERATED_RPM);
        scene.effects().rotationSpeedIndicator(shaft.east(2));
        scene.idle(74);

        scene.overlay().showControls(hatch, Pointing.DOWN, 52).withItem(AllItems.GOGGLES.asStack());
        scene.caption(face);
        scene.idle(98);

        scene.caption(util.vector().blockSurface(bottom, Direction.WEST)).colored(PonderPalette.GREEN);
        scene.overlay().showControls(hatch, Pointing.DOWN, 40).rightClick().withItem(AllItems.WRENCH.asStack());
        scene.idle(30);
        scene.world().setKineticSpeed(drive, -COIConfig.DEFAULT_REACTOR_GENERATED_RPM);
        scene.effects().rotationSpeedIndicator(shaft.east(2));
        scene.idle(68);

        var hopper = core.east();
        var signal = core.below();
        scene.world().showSection(util.select().position(hopper), Direction.WEST);
        scene.idle(15);
        scene.caption(util.vector().centerOf(hopper)).colored(PonderPalette.INPUT);
        scene.overlay().showControls(util.vector().topOf(hopper), Pointing.DOWN, 52)
                .withItem(COIItems.PUREST_ORIGINIUM.asStack());
        scene.idle(98);

        scene.world().showSection(util.select().position(signal), Direction.UP);
        scene.idle(12);
        scene.caption(util.vector().blockSurface(signal, Direction.NORTH)).colored(PonderPalette.RED);
        // Finish the current charge, then hold the next one until the signal drops.
        scene.idle(47);
        scene.world().setKineticSpeed(drive, 0);
        scene.world().modifyBlock(core, state -> state.setValue(PowerCoreBlock.INDICATOR, WorkshopIndicator.INDUSTRIAL), false);
        scene.idle(51);
        scene.world().hideSection(util.select().position(signal), Direction.DOWN);
        scene.idle(10);
        scene.world().modifyBlock(core, state -> state.setValue(PowerCoreBlock.INDICATOR, WorkshopIndicator.STABLE), false);
        scene.world().setKineticSpeed(drive, -COIConfig.DEFAULT_REACTOR_GENERATED_RPM);
        scene.world().hideSection(util.select().position(hopper), Direction.EAST);
        scene.idle(30);

        scene.world().modifyBlock(chamber, state -> state.setValue(CoolingChamberBlock.COOLING, CoolingKind.IDLE), false);
        scene.world().setKineticSpeed(drive, 0);
        scene.world().modifyBlock(core, state -> state.setValue(PowerCoreBlock.INDICATOR, WorkshopIndicator.ALARM), false);
        scene.caption(face).colored(PonderPalette.RED);
        scene.effects().emitParticles(hatch,
                scene.effects().simpleParticleEmitter(ParticleTypes.SMOKE, new Vec3(0, 0.06, 0)), 0.4f, 60);
        scene.idle(98);

        scene.caption(hatch).colored(PonderPalette.OUTPUT);
        scene.overlay().showControls(hatch, Pointing.DOWN, 60).whileSneaking().rightClick();
        scene.idle(40);
        scene.world().modifyBlock(core, state -> state.setValue(PowerCoreBlock.INDICATOR, WorkshopIndicator.INDUSTRIAL), false);
        scene.effects().indicateSuccess(core);
        scene.idle(58);

        // Rewind to the alarm and show the consequence of leaving fuel in the core.
        scene.caption(face).colored(PonderPalette.RED);
        scene.world().modifyBlock(core, state -> state.setValue(PowerCoreBlock.INDICATOR, WorkshopIndicator.ALARM), false);
        scene.idle(30);
        var leak = core.above();
        scene.world().showSection(util.select().position(leak), Direction.DOWN);
        scene.overlay().showControls(util.vector().topOf(leak), Pointing.DOWN, 52)
                .withItem(new ItemStack(COIFluids.PUREST_MOLTEN_ORIGINIUM.get().getBucket()));
        scene.effects().emitParticles(util.vector().topOf(leak),
                scene.effects().simpleParticleEmitter(ParticleTypes.WHITE_ASH, new Vec3(0, 0.06, 0)), 0.6f, 52);
        scene.finish(30);
    }

    static void showShell(IndustryScene scene, ReactorShell shell) {
        // Ponder has no server simulation. Send its virtual core the same bounds as a real mount.
        scene.world().modifyBlockEntity(shell.owner(), PowerCoreBlockEntity.class, engine -> {
            var registries = engine.getLevel().registryAccess();
            var packet = engine.getUpdateTag(registries);
            packet.putInt("TankSize", shell.width() * shell.width() * shell.height());
            shell.write(packet);
            engine.readClient(packet, registries);
        });
        scene.addInstruction(s -> s.getBaseWorldSection().queueRedraw());
    }
}
