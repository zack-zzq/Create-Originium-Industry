package com.mealuet.create_originium_industry.client.ponder;

import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.ponder.COIPonderKeys;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

public final class PurestScenes {
    private static final int MIX_TICKS = 54;
    private static final int STEP_TICKS = 100;

    private PurestScenes() {}

    public static void supercooling(SceneBuilder builder, SceneBuildingUtil util) {
        var scene = new IndustryScene(builder, COIPonderKeys.PUREST_SUPERCOOLING);
        var basin = util.grid().at(3, 2, 3);
        var mixer = basin.above(2);
        var burner = basin.below();
        var attachment = basin.north();
        Vec3 lip = util.vector().topOf(basin);
        Vec3 input = lip.add(-0.5, 0, 0.3);

        // Start cold. A hidden, live burner would contradict the actual basin gate.
        scene.world().setBlock(burner, Blocks.AIR.defaultBlockState(), false);
        scene.world().showSection(util.select().position(basin), Direction.DOWN);
        scene.world().showSection(util.select().position(burner), Direction.DOWN);
        scene.idle(8);
        var drive = util.select().fromTo(mixer.east(), burner.east());
        scene.world().showSection(drive, Direction.DOWN);
        scene.world().showSection(util.select().position(mixer), Direction.DOWN);
        scene.world().setKineticSpeed(drive, -64);
        scene.world().setKineticSpeed(util.select().position(mixer), 64);
        scene.idle(8);
        scene.world().showSection(util.select().position(attachment), Direction.SOUTH);
        scene.idle(10);

        scene.caption(util.vector().blockSurface(basin, Direction.NORTH));
        contents(scene, basin, Items.AIR, COIFluids.MOLTEN_ORIGINIUM.getSource());
        scene.overlay().showControls(input, Pointing.LEFT, 40)
                .withItem(new ItemStack(COIFluids.MOLTEN_ORIGINIUM.get().getBucket()));
        mix(scene, mixer);
        contents(scene, basin, Items.AIR, COIFluids.FILTERED_MOLTEN_ORIGINIUM.getSource());
        scene.idle(STEP_TICKS - MIX_TICKS);

        scene.world().setBlock(burner, AllBlocks.BLAZE_BURNER.getDefaultState()
                .setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.KINDLED), false);
        scene.caption(util.vector().centerOf(burner)).colored(PonderPalette.OUTPUT);
        contents(scene, basin, Items.AIR, COIFluids.FILTERED_MOLTEN_ORIGINIUM.getSource(),
                COIFluids.ORIGINIUM_CATALYST.getSource());
        scene.overlay().showControls(input, Pointing.LEFT, 40)
                .withItem(new ItemStack(COIFluids.ORIGINIUM_CATALYST.get().getBucket()));
        mix(scene, mixer);
        contents(scene, basin, Items.AIR, COIFluids.CULTURED_ORIGINIUM.getSource());
        scene.idle(STEP_TICKS - MIX_TICKS);

        scene.world().setBlock(burner, Blocks.AIR.defaultBlockState(), false);
        scene.caption(util.vector().centerOf(burner)).colored(PonderPalette.INPUT);
        scene.overlay().showOutline(PonderPalette.RED, "heat", util.select().position(burner), 38);
        scene.idle(38);
        scene.world().setBlock(attachment, COIBlocks.COOLING_CHAMBER.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.NORTH), false);
        scene.overlay().showOutline(PonderPalette.BLUE, "chamber", util.select().position(attachment), 52);
        scene.idle(60);

        scene.caption(lip).colored(PonderPalette.GREEN);
        cool(scene, basin, input, Items.PACKED_ICE, COIFluids.CULTURED_ORIGINIUM.getSource());
        scene.idle(STEP_TICKS - MIX_TICKS);

        // Rewind to the culture, then show the alternative route in the same basin.
        scene.world().setBlock(burner, AllBlocks.BLAZE_BURNER.getDefaultState()
                .setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SEETHING), false);
        contents(scene, basin, Items.AIR, COIFluids.CULTURED_ORIGINIUM.getSource());
        scene.caption(util.vector().centerOf(burner)).colored(PonderPalette.RED);
        mix(scene, mixer);
        contents(scene, basin, Items.AIR, COIFluids.PUREST_MOLTEN_ORIGINIUM.getSource());
        scene.overlay().showControls(input, Pointing.LEFT, 40)
                .withItem(new ItemStack(COIFluids.PUREST_MOLTEN_ORIGINIUM.get().getBucket()));
        scene.idle(STEP_TICKS - MIX_TICKS);

        scene.world().setBlock(burner, Blocks.AIR.defaultBlockState(), false);
        scene.caption(lip).colored(PonderPalette.BLUE);
        cool(scene, basin, input, Items.BLUE_ICE, COIFluids.PUREST_MOLTEN_ORIGINIUM.getSource());
        scene.finish(MIX_TICKS);
    }

    private static void cool(IndustryScene scene, BlockPos basin, Vec3 input, Item ice, Fluid fluid) {
        scene.overlay().showControls(input, Pointing.LEFT, 45).withItem(new ItemStack(ice));
        contents(scene, basin, ice, fluid);
        mix(scene, basin.above(2));
        contents(scene, basin, COIItems.PUREST_ORIGINIUM.get());
        scene.effects().indicateSuccess(basin);
        scene.overlay().showControls(input, Pointing.LEFT, 42).withItem(COIItems.PUREST_ORIGINIUM.asStack());
    }

    private static void mix(IndustryScene scene, BlockPos mixer) {
        scene.world().modifyBlockEntity(mixer, MechanicalMixerBlockEntity.class, motor -> {
            motor.startProcessingBasin();
            motor.processingTicks = 12;
        });
        scene.idle(MIX_TICKS);
    }

    private static void contents(IndustryScene scene, BlockPos basin, Item solid, Fluid... fluids) {
        scene.world().modifyBlockEntity(basin, BasinBlockEntity.class, be -> {
            var tank = be.inputTank.getCapability();
            for (int i = 0; i < tank.getTanks(); i++) tank.drain(1000, FluidAction.EXECUTE);
            for (Fluid fluid : fluids) tank.fill(new FluidStack(fluid, 100), FluidAction.EXECUTE);
            be.inputInventory.setStackInSlot(0, solid == Items.AIR ? ItemStack.EMPTY : new ItemStack(solid));
        });
    }
}
