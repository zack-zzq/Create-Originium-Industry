package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.CrystalBedBlock;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.internal.CrystalClusterGrowth;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class CatalystBedGameTests {
    private CatalystBedGameTests() {}

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void catalystGrowsInCleanAirAndOnlyPaysOnce(GameTestHelper h) {
        try (var plot = new CrystalPlot(h)) {
            var tank = install(plot);
            tank.fill(catalyst(25), FluidAction.EXECUTE);
            for (int signal : new int[]{3, 7, 11, 15}) {
                h.assertTrue(grow(plot), "advance on each supplied interval");
                var bed = plot.level.getBlockState(plot.site.below());
                h.assertValueEqual(bed.getAnalogOutputSignal(plot.level, plot.site.below()), signal, "stage");
                h.assertValueEqual(tank.getFluidAmount(), signal == 15 ? 0 : 25, "one dose on maturity");
                h.assertValueEqual(plot.dust(), 0, "no pollution generated or required");
            }
            tank.fill(catalyst(25), FluidAction.EXECUTE);
            h.assertFalse(grow(plot), "mature cluster blocks the next batch");
            h.assertValueEqual(tank.getFluidAmount(), 25, "ready crop does not drain the supply");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void refillResumesWithoutLosingBudsOrSpendingTwice(GameTestHelper h) {
        try (var plot = new CrystalPlot(h)) {
            var tank = install(plot);
            tank.fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE);
            h.assertFalse(grow(plot), "wrong fluid");
            h.assertValueEqual(tank.drain(1000, FluidAction.EXECUTE).getAmount(), 1000, "water untouched");
            plot.level.setBlockAndUpdate(plot.site, COIBlocks.LARGE_ORIGINIUM_BUD.getDefaultState());
            tank.fill(catalyst(24), FluidAction.EXECUTE);
            h.assertFalse(grow(plot), "one mB short");
            h.assertTrue(COIBlocks.LARGE_ORIGINIUM_BUD.has(plot.state()), "keep the bud");
            h.assertValueEqual(tank.getFluidAmount(), 24, "no partial debit");
            plot.dust(6000);
            tank.fill(catalyst(1), FluidAction.EXECUTE);
            h.assertTrue(grow(plot), "refill completes the same bud");
            h.assertValueEqual(plot.dust(), 6000, "no double charge");
            h.assertTrue(tank.isEmpty(), "prefer a full dose");
            plot.level.setBlockAndUpdate(plot.site, COIBlocks.LARGE_ORIGINIUM_BUD.getDefaultState());
            h.assertTrue(CrystalClusterGrowth.growOnBed(plot.level, plot.site.below(), new CrystalPlot.FixedRoll(0)),
                    "dry bed still uses the dust roll");
            h.assertValueEqual(plot.dust(), 5900, "one cluster's worth of dust");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void irrigationHonoursBlockedSitesAndConfig(GameTestHelper h) {
        int cost = COIConfig.CRYSTAL_BED_CATALYST_MB.get();
        var enabled = COIConfig.ENABLE_CRYSTAL_CLUSTERS.get();
        try (var plot = new CrystalPlot(h)) {
            var tank = install(plot);
            tank.fill(catalyst(50), FluidAction.EXECUTE);
            plot.level.setBlockAndUpdate(plot.site, Blocks.STONE.defaultBlockState());
            h.assertFalse(grow(plot), "solid obstruction");
            plot.level.setBlockAndUpdate(plot.site, COIBlocks.LARGE_ORIGINIUM_BUD.getDefaultState());
            var item = new ItemEntity(plot.level, plot.site.getX() + .5, plot.site.getY() + .25,
                    plot.site.getZ() + .5, Items.IRON_INGOT.getDefaultInstance());
            plot.level.addFreshEntity(item);
            h.assertFalse(grow(plot), "occupied site");
            item.discard();
            COIConfig.ENABLE_CRYSTAL_CLUSTERS.set(false);
            h.assertFalse(grow(plot), "growth disabled");
            COIConfig.ENABLE_CRYSTAL_CLUSTERS.set(true);
            COIConfig.CRYSTAL_BED_CATALYST_MB.set(0);
            h.assertFalse(grow(plot), "irrigation disabled");
            h.assertValueEqual(tank.getFluidAmount(), 50, "blocked attempts are free");
            COIConfig.CRYSTAL_BED_CATALYST_MB.set(32);
            h.assertTrue(grow(plot), "custom dose");
            h.assertValueEqual(tank.getFluidAmount(), 18, "custom cost debited");
        } finally {
            COIConfig.CRYSTAL_BED_CATALYST_MB.set(cost);
            COIConfig.ENABLE_CRYSTAL_CLUSTERS.set(enabled);
        }
        h.succeed();
    }

    @GameTest(template = "test_workshop", batch = "crystal_supply")
    public static void adjacentBedsShareOnlyTheControllerInventory(GameTestHelper h) {
        var base = new BlockPos(1, 1, 1);
        for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) {
            var pos = base.offset(x, 0, z);
            h.setBlock(pos, AllBlocks.FLUID_TANK.getDefaultState());
            h.setBlock(pos.above(), COIBlocks.CRYSTAL_BED.getDefaultState());
            h.setBlock(pos.above(2), COIBlocks.LARGE_ORIGINIUM_BUD.getDefaultState());
        }
        h.runAfterDelay(15, () -> {
            FluidTankBlockEntity part = h.getBlockEntity(base);
            var tank = part.getControllerBE().getTankInventory();
            tank.fill(catalyst(49), FluidAction.EXECUTE);
            var one = h.absolutePos(base.above().south().east());
            var two = h.absolutePos(base.above());
            h.assertTrue(CrystalBedBlock.catalystTank(h.getLevel(), one) == tank, "remote part resolves controller");
            h.assertTrue(CrystalClusterGrowth.growOnBed(h.getLevel(), one, new CrystalPlot.FixedRoll(.99)), "first");
            h.assertFalse(CrystalClusterGrowth.growOnBed(h.getLevel(), two, new CrystalPlot.FixedRoll(.99)), "second");
            h.assertValueEqual(tank.getFluidAmount(), 24, "no overdraft");
            tank.fill(catalyst(1), FluidAction.EXECUTE);
            h.assertTrue(CrystalClusterGrowth.growOnBed(h.getLevel(), two, new CrystalPlot.FixedRoll(.99)), "refill");
            h.assertTrue(tank.isEmpty(), "two beds paid two doses");
            h.succeed();
        });
    }

    private static FluidTank install(CrystalPlot plot) {
        plot.level.setBlockAndUpdate(plot.site.below(), COIBlocks.CRYSTAL_BED.getDefaultState());
        return plot.addTank();
    }

    private static boolean grow(CrystalPlot plot) {
        return CrystalClusterGrowth.growOnBed(plot.level, plot.site.below(), new CrystalPlot.FixedRoll(.99));
    }

    private static FluidStack catalyst(int amount) {
        Fluid type = COIFluids.ORIGINIUM_CATALYST.getSource();
        return new FluidStack(type, amount);
    }
}
