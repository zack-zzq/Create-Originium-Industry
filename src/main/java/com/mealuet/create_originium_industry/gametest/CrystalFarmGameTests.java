package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.internal.CrystalClusterGrowth;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.actors.harvester.HarvesterMovementBehaviour;
import com.simibubi.create.content.contraptions.bearing.BearingContraption;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class CrystalFarmGameTests {
    private CrystalFarmGameTests() {}

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void matrixFitsACasingAndSchedulesGrowth(GameTestHelper helper) {
        try (var plot = new CrystalPlot(helper)) {
            var pos = plot.site.below();
            plot.level.setBlockAndUpdate(pos, COIBlocks.ALLOY_CASING.getDefaultState());
            plot.player.setItemInHand(InteractionHand.MAIN_HAND, COIBlocks.ORIGINIUM_MATRIX.asStack(2));
            NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(plot.player, InteractionHand.MAIN_HAND,
                    pos, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
            var bed = plot.level.getBlockState(pos);
            helper.assertTrue(COIBlocks.CRYSTAL_BED.has(bed), "apply matrix to alloy casing");
            helper.assertValueEqual(plot.player.getMainHandItem().getCount(), 1, "one matrix consumed");
            helper.assertTrue(plot.level.getBlockTicks().hasScheduledTick(pos, bed.getBlock()), "local clock");
            helper.assertTrue(bed.is(BlockTags.MINEABLE_WITH_PICKAXE) && !bed.hasBlockEntity(), "simple bed");
            var drops = Block.getDrops(bed, plot.level, pos, null, plot.player, new ItemStack(Items.IRON_PICKAXE));
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(COIBlocks.CRYSTAL_BED.asItem()),
                    "bed can be relocated");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void bedAndHarvesterCloseTheDustLoop(GameTestHelper helper) {
        try (var plot = new CrystalPlot(helper)) {
            var pos = plot.site.below();
            var bed = COIBlocks.CRYSTAL_BED.getDefaultState();
            plot.level.setBlockAndUpdate(pos, bed);
            int min = CrystalClusterGrowth.minimumDust();
            int cost = COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get();
            var cutter = new HarvesterMovementBehaviour();
            var actor = harvester(plot, true);
            var storage = actor.contraption.getStorage().getAllItems();
            helper.assertTrue(storage.getSlots() > 0, "attached storage");
            for (int harvest = 1; harvest <= 2; harvest++) {
                for (int signal : List.of(3, 7, 11, 15)) {
                    var previous = plot.state();
                    plot.dust(min - 1);
                    bed.tick(plot.level, pos, new CrystalPlot.FixedRoll(0));
                    helper.assertValueEqual(plot.state(), previous, "low dust pauses growth");
                    plot.dust(min);
                    bed.tick(plot.level, pos, new CrystalPlot.FixedRoll(0));
                    helper.assertValueEqual(bed.getAnalogOutputSignal(plot.level, pos), signal, "growth stage");
                    var grown = plot.state();
                    cutter.visitNewPosition(actor, plot.site);
                    if (signal < 15) {
                        helper.assertValueEqual(plot.dust(), min, "no early charge");
                        helper.assertValueEqual(plot.state(), grown, "leave immature buds in place");
                    }
                }
                helper.assertValueEqual(plot.dust(), min - cost, "one dust cost on maturity");
                helper.assertTrue(plot.state().isAir(), "clear for regrowth");
                helper.assertValueEqual(bed.getAnalogOutputSignal(plot.level, pos), 0, "comparator after cut");
                helper.assertTrue(COIBlocks.CRYSTAL_BED.has(plot.level.getBlockState(pos)), "bed survives harvest");
                cutter.visitNewPosition(actor, plot.site);
                ItemStack stack = storage.getStackInSlot(0);
                helper.assertTrue(stack.is(COIItems.ORIGINIUM_DUST.get()), "dust routed to storage");
                helper.assertValueEqual(stack.getCount(), harvest, "one item per harvest");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void bedRespectsDustControlsAndOccupiedSites(GameTestHelper helper) {
        boolean enabled = COIConfig.ENABLE_CRYSTAL_CLUSTERS.get();
        int cost = COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get();
        var dimensions = COIConfig.CLUSTER_DIMENSIONS.get();
        try (var plot = new CrystalPlot(helper)) {
            BlockPos pos = plot.site.below();
            plot.level.setBlockAndUpdate(pos, COIBlocks.CRYSTAL_BED.getDefaultState());
            plot.dust(7800);
            helper.assertValueEqual(plot.grow(), 0, "no extra natural roll");
            var bud = COIBlocks.LARGE_ORIGINIUM_BUD.getDefaultState();
            for (BlockState state : List.of(Blocks.POPPY.defaultBlockState(), Blocks.WATER.defaultBlockState(),
                    Blocks.CHEST.defaultBlockState(), Blocks.SMALL_AMETHYST_BUD.defaultBlockState(),
                    bud.setValue(AmethystClusterBlock.FACING, Direction.SOUTH),
                    bud.setValue(AmethystClusterBlock.WATERLOGGED, true),
                    COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.getDefaultState())) {
                plot.level.setBlockAndUpdate(plot.site, state);
                helper.assertFalse(CrystalClusterGrowth.growOnBed(plot.level, pos, new CrystalPlot.FixedRoll(0)), "blocked");
                helper.assertValueEqual(plot.state(), state, "leave " + state);
            }
            plot.level.setBlockAndUpdate(plot.site, bud);
            var roll = new CrystalPlot.FixedRoll(0);
            helper.assertFalse(CrystalClusterGrowth.growOnBed(plot.level, pos, new CrystalPlot.FixedRoll(
                    COIConfig.CLUSTER_GROWTH_CHANCE.get())), "missed chance");
            COIConfig.ENABLE_CRYSTAL_CLUSTERS.set(false);
            helper.assertFalse(CrystalClusterGrowth.growOnBed(plot.level, pos, roll), "disabled");
            COIConfig.ENABLE_CRYSTAL_CLUSTERS.set(true);
            COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.set(0);
            helper.assertFalse(CrystalClusterGrowth.growOnBed(plot.level, pos, roll), "no free dust");
            COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.set(777);
            COIConfig.CLUSTER_DIMENSIONS.set(List.of());
            helper.assertFalse(CrystalClusterGrowth.growOnBed(plot.level, pos, roll), "dimension denied");
            helper.assertValueEqual(plot.dust(), 7800, "no cost while blocked");
            COIConfig.CLUSTER_DIMENSIONS.set(dimensions);
            helper.assertTrue(CrystalClusterGrowth.growOnBed(plot.level, pos, roll), "resume");
            helper.assertValueEqual(plot.dust(), 7800 - 777, "custom cost");
        } finally {
            COIConfig.ENABLE_CRYSTAL_CLUSTERS.set(enabled);
            COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.set(cost);
            COIConfig.CLUSTER_DIMENSIONS.set(dimensions);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void harvesterLeavesDecorationsAndSourceWater(GameTestHelper helper) {
        try (var plot = new CrystalPlot(helper)) {
            var cutter = new HarvesterMovementBehaviour();
            var actor = harvester(plot, false);
            var pos = plot.site;
            var cluster = COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.getDefaultState();
            for (var state : List.of(cluster, Blocks.AMETHYST_CLUSTER.defaultBlockState())) {
                plot.level.setBlockAndUpdate(pos, state);
                cutter.visitNewPosition(actor, pos);
                helper.assertValueEqual(plot.state(), state, "decorative cluster");
            }
            plot.level.setBlockAndUpdate(pos.below(), COIBlocks.CONTAMINATED_GRASS.getDefaultState());
            helper.assertFalse(cutter.isValidOther(plot.level, pos, cluster), "stained grass is not a farm");
            plot.level.setBlockAndUpdate(pos.below(), COIBlocks.BUDDING_ORIGINIUM.getDefaultState());
            plot.level.setBlockAndUpdate(pos, cluster.setValue(AmethystClusterBlock.WATERLOGGED, true));
            cutter.visitNewPosition(actor, pos);
            helper.assertTrue(plot.state().is(Blocks.WATER) && plot.state().getFluidState().isSource(), "source restored");
            helper.assertTrue(COIBlocks.BUDDING_ORIGINIUM.has(plot.level.getBlockState(pos.below())), "wall survives");
            var drops = plot.level.getEntitiesOfClass(ItemEntity.class, new AABB(pos),
                    entity -> entity.getItem().is(COIItems.RAW_ORIGINIUM.get()));
            helper.assertTrue(drops.size() == 1 && drops.getFirst().getItem().getCount() == 1, "overflow drop");
            drops.forEach(ItemEntity::discard);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystal_clusters")
    public static void fullCarriageLeavesRipeCropUntilItCanUnload(GameTestHelper helper) {
        try (var plot = new CrystalPlot(helper)) {
            var cutter = new HarvesterMovementBehaviour();
            var actor = harvester(plot, true);
            var storage = actor.contraption.getStorage().getAllItems();
            for (int i = 0; i < storage.getSlots(); i++)
                storage.insertItem(i, new ItemStack(Items.STONE, 64), false);
            plot.level.setBlockAndUpdate(plot.site.below(), COIBlocks.CRYSTAL_BED.getDefaultState());
            plot.level.setBlockAndUpdate(plot.site, COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.getDefaultState());
            cutter.visitNewPosition(actor, plot.site);
            helper.assertTrue(COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.has(plot.state()), "leave mature crop");
            helper.assertTrue(plot.level.getEntitiesOfClass(ItemEntity.class, new AABB(plot.site)).isEmpty(),
                    "no overflow on the ground");
            storage.extractItem(0, 64, false);
            cutter.visitNewPosition(actor, plot.site);
            helper.assertTrue(plot.state().isAir(), "harvest after unloading");
            var result = storage.getStackInSlot(0);
            helper.assertTrue(result.is(COIItems.ORIGINIUM_DUST.get()) && result.getCount() == 1, "one dust");
        }
        helper.succeed();
    }

    private static MovementContext harvester(CrystalPlot plot, boolean storage) {
        var rig = new BearingContraption(false, Direction.UP);
        if (storage) {
            var pos = plot.sites[1];
            plot.level.setBlockAndUpdate(pos, Blocks.BARREL.defaultBlockState());
            rig.getStorage().addBlock(plot.level, plot.level.getBlockState(pos), pos, BlockPos.ZERO,
                    plot.level.getBlockEntity(pos));
        }
        rig.getStorage().initialize();
        var head = new StructureBlockInfo(BlockPos.ZERO.north(), AllBlocks.MECHANICAL_HARVESTER.getDefaultState(), null);
        var actor = new MovementContext(plot.level, head, rig);
        actor.position = Vec3.atCenterOf(plot.site);
        return actor;
    }
}
