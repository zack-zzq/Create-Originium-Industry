package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.schematic.WorkshopBlueprint;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.logistics.funnel.AbstractFunnelBlock;
import com.simibubi.create.content.redstone.nixieTube.NixieTubeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** X/Z relative to the bearing. Y from the base of the schematic, as in scripts/fuel_line.py. */
record WorkshopLine(GameTestHelper helper, BlockPos anchor, Rotation rotation) {
    // Loading as the GameTest fixture itself would clear the beds' scheduled ticks.
    static WorkshopLine place(GameTestHelper helper, WorkshopBlueprint plan) {
        var level = helper.getLevel();
        var id = ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "example/" + plan.id());
        var template = level.getStructureManager().get(id).orElseThrow();
        var line = new WorkshopLine(helper, new BlockPos(5, 2, 6), Rotation.NONE);
        var base = helper.absolutePos(line.anchor());
        helper.assertTrue(template.placeInWorld(level, base, base, new StructurePlaceSettings(), level.random, 2),
                "place the packaged survival template");
        return line;
    }

    BlockPos at(int x, int y, int z) {
        return anchor.offset(new BlockPos(4 + x, y, 10 + z).rotate(rotation));
    }

    PowerCoreBlockEntity core() {
        return helper.getBlockEntity(at(12, 2, 0));
    }

    boolean held() {
        return helper.getLevel().hasNeighborSignal(helper.absolutePos(at(12, 2, 0)));
    }

    void toggleHold() {
        BlockPos lever = at(12, 1, 1);
        ((LeverBlock) Blocks.LEVER).pull(helper.getBlockState(lever), helper.getLevel(), helper.absolutePos(lever), null);
    }

    String row(int y) {
        NixieTubeBlockEntity tube = helper.getBlockEntity(at(9, y, 2));
        return tube.getFullText().getString();
    }

    void start(boolean stocked) {
        helper.assertValueEqual(core().fuelCount(), 0, "empty core");
        fill(at(4, 1, -6), Fluids.WATER, 4000);
        fill(at(12, 1, -1), COIFluids.ORIGINIUM_COOLANT.getSource(), 3000);
        supply(at(-2, 10, -10), new ItemStack(Items.SUGAR, 32));
        supply(at(-1, 10, -10), new ItemStack(Items.REDSTONE, 32));
        supply(at(0, 10, -10), new ItemStack(Items.LAPIS_LAZULI, 32));
        supply(at(2, 9, -10), Items.COAL_BLOCK.getDefaultInstance());
        for (int i : new int[]{0, 1, 4}) supply(at(6 + i, 10 - i, 4), Items.COAL_BLOCK.getDefaultInstance());
        supply(at(8, 8, 4), AllItems.BLAZE_CAKE.asStack(2));
        supply(at(11, 5, 2), Items.BLUE_ICE.getDefaultInstance());
        supply(at(14, 1, -2), Items.BLUE_ICE.getDefaultInstance());
        if (stocked) loadMesh();
        MachineDrive.power(helper, at(3, 2, 5), rotation.rotate(Direction.NORTH), 32);
    }

    void loadMesh() {
        supply(at(9, 8, 5), COIBlocks.DUST_SIEVE.asStack());
    }

    void fill(BlockPos pos, Fluid fluid, int mb) {
        FluidTankBlockEntity tank = helper.getBlockEntity(pos);
        var storage = tank.getControllerBE().getTankInventory();
        helper.assertTrue(storage.isEmpty(), "empty tank before connection");
        helper.assertValueEqual(storage.fill(new FluidStack(fluid, mb), IFluidHandler.FluidAction.EXECUTE), mb,
                "fill " + pos);
    }

    void supply(BlockPos pos, ItemStack stack) {
        var world = helper.getLevel();
        var port = helper.absolutePos(pos);
        ItemStack wrong = Items.DIRT.getDefaultInstance();
        helper.assertFalse(AbstractFunnelBlock.tryInsert(world, port, wrong, true).isEmpty(), "filter at " + pos);
        helper.assertTrue(AbstractFunnelBlock.tryInsert(world, port, stack, false).isEmpty(), "feed " + pos);
    }

    void assertRunning() {
        MechanicalBearingBlockEntity rotor = helper.getBlockEntity(at(0, 9, 0));
        helper.assertTrue(rotor.isRunning() && Math.abs(rotor.getSpeed()) == 16, "rotor at half speed");
        KineticBlockEntity output = helper.getBlockEntity(at(15, 2, 2));
        helper.assertTrue(core().isGenerating() && core().burnSeconds() > 0
                && core().instability() == 0 && !core().shutdown(), "stable burn");
        helper.assertValueEqual(Math.abs(output.getSpeed()), 32f, "independent shaft is turning");
    }
}
