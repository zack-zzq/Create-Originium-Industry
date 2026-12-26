package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.internal.CrystalClusterGrowth;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COITags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class ContaminatedGrassGameTests {
    private ContaminatedGrassGameTests() {}

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void grassContaminatesAndRegrowsOneStagePerHit(GameTestHelper helper) {
        try (var plot = new CrystalPlot(helper)) {
            int high = COIConfig.DUST_LEVEL_HIGH.get();
            int cost = COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get();
            var soil = plot.site.below();
            plot.level.setBlockAndUpdate(soil, Blocks.GRASS_BLOCK.defaultBlockState());
            plot.dust(high - 1);
            helper.assertValueEqual(plot.grow(), 0, "clean turf");
            helper.assertTrue(plot.level.getBlockState(soil).is(Blocks.GRASS_BLOCK), "grass unchanged");
            plot.dust(high);
            helper.assertValueEqual(plot.grow(), 1, "contamination at the threshold");
            helper.assertTrue(COIBlocks.CONTAMINATED_GRASS.has(plot.level.getBlockState(soil)), "soil changes first");
            helper.assertTrue(plot.state().isAir(), "no instant deposit on turf");
            helper.assertValueEqual(plot.dust(), high, "no harvest yet");
            for (int harvest = 0; harvest < 2; harvest++) {
                for (var stage : List.of(COIBlocks.SMALL_ORIGINIUM_BUD, COIBlocks.MEDIUM_ORIGINIUM_BUD,
                        COIBlocks.LARGE_ORIGINIUM_BUD, COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER)) {
                    var current = plot.state();
                    plot.dust(high - 1);
                    helper.assertValueEqual(plot.grow(), 0, "air cleanup pauses each stage");
                    helper.assertValueEqual(plot.state(), current, "paused stage retained");
                    plot.dust(high);
                    helper.assertValueEqual(plot.grow(), 1, "one step");
                    helper.assertValueEqual(plot.state(), stage.getDefaultState(), "upright " + stage.getId());
                    int expected = COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.has(plot.state()) ? high - cost : high;
                    helper.assertValueEqual(plot.dust(), expected, "only the mature stage costs dust");
                }
                plot.dust(high);
                helper.assertValueEqual(plot.grow(), 0, "mature cluster blocks further growth");
                helper.assertValueEqual(plot.dust(), high, "no double charge");
                plot.level.removeBlock(plot.site, false);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void contaminationRespectsVegetationSnowAndMachinery(GameTestHelper helper) {
        try (var plot = new CrystalPlot(helper)) {
            plot.dust(8000);
            var soil = plot.site.below();
            plot.level.setBlockAndUpdate(soil, Blocks.GRASS_BLOCK.defaultBlockState());
            for (Block occupied : List.of(Blocks.SHORT_GRASS, Blocks.POPPY, Blocks.SNOW, Blocks.CHEST,
                    COIBlocks.ALLOY_CASING.get(), Blocks.WATER)) {
                plot.level.setBlockAndUpdate(plot.site, occupied.defaultBlockState());
                helper.assertValueEqual(plot.grow(), 0, "covered grass");
                helper.assertTrue(plot.level.getBlockState(soil).is(Blocks.GRASS_BLOCK), "no hidden conversion");
                helper.assertTrue(plot.state().is(occupied), "preserve " + occupied);
            }
            plot.level.removeBlock(plot.site, false);
            Vec3 center = Vec3.atBottomCenterOf(plot.site);
            var stand = new ArmorStand(plot.level, center.x, center.y, center.z);
            helper.assertTrue(plot.level.addFreshEntity(stand), "entity in the way");
            try {
                helper.assertValueEqual(plot.grow(), 0, "occupied area");
            } finally {
                stand.discard();
            }
            helper.assertValueEqual(plot.dust(), 8000, "blocked");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void turfOnlyAdvancesItsOwnDryBuds(GameTestHelper helper) {
        try (var plot = new CrystalPlot(helper)) {
            plot.dust(8000);
            plot.level.setBlockAndUpdate(plot.site.below(), COIBlocks.CONTAMINATED_GRASS.getDefaultState());
            var bud = COIBlocks.LARGE_ORIGINIUM_BUD.getDefaultState();
            for (BlockState other : List.of(Blocks.WATER.defaultBlockState(),
                    bud.setValue(AmethystClusterBlock.WATERLOGGED, true),
                    bud.setValue(AmethystClusterBlock.FACING, Direction.WEST),
                    Blocks.MEDIUM_AMETHYST_BUD.defaultBlockState(), Blocks.POPPY.defaultBlockState())) {
                plot.level.setBlockAndUpdate(plot.site, other);
                helper.assertValueEqual(plot.grow(), 0, "unrelated block");
                helper.assertValueEqual(plot.state(), other, "preserve " + other);
            }
            plot.level.setBlockAndUpdate(plot.site, bud);
            int interval = COIConfig.CLUSTER_GROWTH_INTERVAL.get();
            int missed = CrystalClusterGrowth.growNearPlayers(plot.level, List.of(plot.player), interval,
                    new CrystalPlot.FixedRoll(COIConfig.CLUSTER_GROWTH_CHANCE.get()));
            helper.assertValueEqual(missed, 0, "growth chance applies to existing buds");
            helper.assertValueEqual(plot.state(), bud, "unchanged");
            helper.assertValueEqual(plot.dust(), 8000, "no charge");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void turfAndBudsRespectTheLiveServerControls(GameTestHelper helper) {
        boolean enabled = COIConfig.ENABLE_CRYSTAL_CLUSTERS.get();
        int cost = COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get();
        int min = COIConfig.CLUSTER_MIN_DUST.get();
        try (var plot = new CrystalPlot(helper)) {
            var soil = plot.site.below();
            plot.level.setBlockAndUpdate(soil, Blocks.GRASS_BLOCK.defaultBlockState());
            plot.dust(7800);
            COIConfig.ENABLE_CRYSTAL_CLUSTERS.set(false);
            helper.assertValueEqual(plot.grow(), 0, "disabled before contamination");
            COIConfig.ENABLE_CRYSTAL_CLUSTERS.set(true);
            COIConfig.CLUSTER_MIN_DUST.set(7801);
            helper.assertValueEqual(plot.grow(), 0, "custom threshold");
            helper.assertTrue(plot.level.getBlockState(soil).is(Blocks.GRASS_BLOCK), "still clean");
            COIConfig.CLUSTER_MIN_DUST.set(7800);
            helper.assertValueEqual(plot.grow(), 1, "contaminate");
            COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.set(0);
            helper.assertValueEqual(plot.grow(), 0, "no growth if byproducts are off");
            helper.assertTrue(plot.state().isAir(), "no free buds");
            COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.set(777);
            for (int stage = 0; stage < 3; stage++) plot.grow();
            helper.assertTrue(COIBlocks.LARGE_ORIGINIUM_BUD.has(plot.state()), "large bud");
            COIConfig.ENABLE_CRYSTAL_CLUSTERS.set(false);
            helper.assertValueEqual(plot.grow(), 0, "disabled before maturity");
            helper.assertValueEqual(plot.dust(), 7800, "no charge yet");
            COIConfig.ENABLE_CRYSTAL_CLUSTERS.set(true);
            helper.assertValueEqual(plot.grow(), 1, "mature");
            helper.assertValueEqual(plot.dust(), 7800 - 777, "custom yield cost");
        } finally {
            COIConfig.ENABLE_CRYSTAL_CLUSTERS.set(enabled);
            COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.set(cost);
            COIConfig.CLUSTER_MIN_DUST.set(min);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void contaminatedGrassCanBeReclaimed(GameTestHelper helper) {
        var level = helper.getLevel();
        var soil = COIBlocks.CONTAMINATED_GRASS.getDefaultState();
        helper.assertTrue(soil.is(BlockTags.MINEABLE_WITH_SHOVEL), "shovel");
        helper.assertTrue(soil.is(COITags.Blocks.CRYSTAL_CLUSTER_SUBSTRATES), "valid site");
        helper.assertFalse(soil.isRandomlyTicking() || soil.hasBlockEntity(), "only the bounded dust checks advance turf");
        var shovel = new ItemStack(Items.IRON_SHOVEL);
        var silk = shovel.copy();
        silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        for (var tool : List.of(shovel, silk)) {
            var drops = Block.getDrops(soil, level, helper.absolutePos(BlockPos.ZERO), null, null, tool);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(tool == silk ? Items.GRASS_BLOCK : Items.DIRT),
                    "reclaim uncontaminated soil");
        }
        helper.succeed();
    }
}
