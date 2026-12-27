package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.BuddingOriginiumBlock;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class OriginiumGeodeGameTests {
    private static final ResourceLocation GEODE =
            ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "originium_geode");
    private static final BlockPos WALL = new BlockPos(4, 3, 4);

    private OriginiumGeodeGameTests() {}

    private static List<AmethystClusterBlock> stages() {
        return List.of(COIBlocks.SMALL_ORIGINIUM_BUD.get(), COIBlocks.MEDIUM_ORIGINIUM_BUD.get(),
                COIBlocks.LARGE_ORIGINIUM_BUD.get(), COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.get());
    }

    @GameTest(template = "empty", batch = "worldgen")
    public static void vanillaGeodeFeatureIsWiredIntoOverworldBiomes(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        var placed = registries.lookupOrThrow(Registries.PLACED_FEATURE)
                .getOrThrow(ResourceKey.create(Registries.PLACED_FEATURE, GEODE)).value();
        helper.assertTrue(placed.feature().is(ResourceKey.create(Registries.CONFIGURED_FEATURE, GEODE)), "configured id");
        helper.assertTrue(placed.feature().value().feature() == Feature.GEODE, "vanilla geode generator");
        var biomes = registries.lookupOrThrow(Registries.BIOME);
        for (var key : List.of(Biomes.PLAINS, Biomes.DRIPSTONE_CAVES, Biomes.LUSH_CAVES)) {
            helper.assertTrue(biomes.getOrThrow(key).value().getGenerationSettings().hasFeature(placed), key.location().toString());
        }
        for (var key : List.of(Biomes.NETHER_WASTES, Biomes.END_HIGHLANDS)) {
            helper.assertFalse(biomes.getOrThrow(key).value().getGenerationSettings().hasFeature(placed), key.location().toString());
        }
        helper.succeed();
    }

    @GameTest(template = "test_geode", batch = "geode_placement", timeoutTicks = 150)
    public static void configuredGeodeCarvesAChamberAndSeedsBuds(GameTestHelper helper) {
        var world = helper.getLevel();
        var origin = helper.absolutePos(new BlockPos(17, 17, 17));
        var feature = world.registryAccess().lookupOrThrow(Registries.CONFIGURED_FEATURE)
                .getOrThrow(ResourceKey.create(Registries.CONFIGURED_FEATURE, GEODE)).value();
        // Supply rock at every possible distribution point. The surrounding region
        // is reserved by the test template, so the feature cannot touch a neighbour.
        for (BlockPos p : BlockPos.betweenClosed(origin.offset(4, 4, 4), origin.offset(6, 6, 6))) {
            world.setBlock(p, Blocks.DEEPSLATE.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        helper.assertTrue(feature.place(world, world.getChunkSource().getGenerator(), RandomSource.create(61L), origin),
                "placed geode");
        helper.assertTrue(world.isEmptyBlock(origin.offset(5, 5, 5)), "excavated hollow");
        int basalt = 0, calcite = 0, matrix = 0, growing = 0, crystals = 0;
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-16, -16, -16), origin.offset(16, 16, 16))) {
            var state = world.getBlockState(pos);
            if (state.is(Blocks.SMOOTH_BASALT)) basalt++;
            if (state.is(Blocks.CALCITE)) calcite++;
            if (state.is(COIBlocks.ORIGINIUM_MATRIX.get())) matrix++;
            if (state.is(COIBlocks.BUDDING_ORIGINIUM.get())) growing++;
            if (state.getBlock() instanceof AmethystClusterBlock) {
                crystals++;
                helper.assertTrue(stages().contains(state.getBlock()), "only originium crystals");
                Direction face = state.getValue(AmethystClusterBlock.FACING);
                helper.assertTrue(world.getBlockState(pos.relative(face.getOpposite())).is(COIBlocks.BUDDING_ORIGINIUM.get()),
                        "seeded crystal points away from a budding wall");
            }
        }
        helper.assertTrue(basalt > 0 && calcite > 0 && matrix > 0 && growing > 0 && crystals > 0, "all geode layers");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "geode_growth")
    public static void buddingWallsRegrowOnEveryFaceWithoutDust(GameTestHelper helper) {
        var world = helper.getLevel();
        var source = COIBlocks.BUDDING_ORIGINIUM.getDefaultState();
        helper.assertTrue(source.isRandomlyTicking(), "mother block receives random ticks");
        helper.assertFalse(COIBlocks.ORIGINIUM_MATRIX.getDefaultState().isRandomlyTicking(), "ordinary lining is inert");
        helper.setBlock(WALL, source);
        var random = RandomSource.create(621L);
        for (int harvest = 0; harvest < 2; harvest++) {
            for (int i = 0; i < 1024; i++) source.randomTick(world, helper.absolutePos(WALL), random);
            for (Direction face : Direction.values()) {
                BlockPos next = WALL.relative(face);
                BlockState result = helper.getBlockState(next);
                helper.assertTrue(COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.has(result), "mature " + face);
                helper.assertValueEqual(result.getValue(AmethystClusterBlock.FACING), face, "rooted on wall");
                helper.setBlock(next, Blocks.AIR);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "geode_growth")
    public static void underwaterBudsKeepTheirSourceAtEachStage(GameTestHelper helper) {
        helper.setBlock(WALL, COIBlocks.BUDDING_ORIGINIUM.getDefaultState());
        for (Direction face : Direction.values()) {
            BlockPos tip = WALL.relative(face);
            helper.setBlock(tip, Blocks.WATER);
            for (Block stage : stages()) {
                BlockState next = BuddingOriginiumBlock.nextStage(helper.getBlockState(tip), face);
                helper.assertTrue(next != null && next.is(stage), "one stage per attempt");
                helper.assertTrue(next.getFluidState().is(Fluids.WATER) && next.getFluidState().isSource(), "waterlogged");
                helper.assertTrue(next.canSurvive(helper.getLevel(), helper.absolutePos(tip)), "sturdy support");
                helper.setBlock(tip, next);
            }
            helper.assertTrue(BuddingOriginiumBlock.nextStage(helper.getBlockState(tip), face) == null, "stops at maturity");
        }
        helper.setBlock(WALL, Blocks.AIR);
        for (Direction face : Direction.values()) {
            helper.assertTrue(helper.getBlockState(WALL.relative(face)).is(Blocks.WATER), "removal returns water");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "geode_growth")
    public static void crystalGrowthDoesNotOverwriteOtherBlocks(GameTestHelper helper) {
        var wrongFace = COIBlocks.SMALL_ORIGINIUM_BUD.getDefaultState().setValue(AmethystClusterBlock.FACING, Direction.EAST);
        for (BlockState obstacle : List.of(Blocks.SHORT_GRASS.defaultBlockState(), Blocks.CHEST.defaultBlockState(),
                Blocks.SMALL_AMETHYST_BUD.defaultBlockState(), Blocks.LAVA.defaultBlockState(),
                Fluids.FLOWING_WATER.getFlowing(5, false).createLegacyBlock(), wrongFace)) {
            helper.assertTrue(BuddingOriginiumBlock.nextStage(obstacle, Direction.UP) == null, obstacle.toString());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "geode_growth")
    public static void crystalModelsFollowTheGrowthAndPickingShapes(GameTestHelper helper) {
        int previousLight = 0;
        double previousHeight = 0;
        for (Block stage : stages()) {
            String id = BuiltInRegistries.BLOCK.getKey(stage).getPath();
            var state = stage.defaultBlockState();
            var variants = TestResources.readJson(TestResources.ASSETS + "blockstates/" + id + ".json")
                    .getAsJsonObject("variants");
            for (Direction face : Direction.values()) {
                var variant = variants.getAsJsonObject("facing=" + face.getSerializedName());
                helper.assertValueEqual(variant.get("model").getAsString(), CreateOriginiumIndustry.MODID + ":block/" + id,
                        "model for " + face);
            }
            var model = TestResources.readJson(TestResources.ASSETS + "models/block/" + id + ".json");
            double height = 0;
            for (var element : model.getAsJsonArray("elements")) {
                var piece = element.getAsJsonObject();
                if (!piece.has("rotation")) {
                    height = Math.max(height, piece.getAsJsonArray("to").get(1).getAsDouble());
                }
            }
            var shape = state.getShape(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
            helper.assertTrue(height > previousHeight && height == shape.max(Direction.Axis.Y) * 16,
                    "central spire reaches the picking height of " + id);
            int light = state.getLightEmission(helper.getLevel(), helper.absolutePos(BlockPos.ZERO));
            helper.assertTrue(light > previousLight, "brighter with each stage");
            previousLight = light;
            previousHeight = height;
        }
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "geode_growth")
    public static void onlyTheAttachedMotherYieldsRawOriginium(GameTestHelper helper) {
        var level = helper.getLevel();
        var source = helper.absolutePos(WALL);
        var pick = new ItemStack(Items.IRON_PICKAXE);
        var silk = pick.copy();
        silk.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        level.setBlockAndUpdate(source, COIBlocks.BUDDING_ORIGINIUM.getDefaultState());
        for (Direction face : Direction.values()) {
            BlockPos pos = source.relative(face);
            for (boolean wet : List.of(true, false)) {
                var cluster = COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.getDefaultState()
                        .setValue(AmethystClusterBlock.FACING, face)
                        .setValue(AmethystClusterBlock.WATERLOGGED, wet);
                level.setBlockAndUpdate(pos, cluster);
                var raw = Block.getDrops(cluster, level, pos, null, null, pick);
                helper.assertTrue(raw.size() == 1 && raw.getFirst().getCount() == 1
                        && COIItems.RAW_ORIGINIUM.isIn(raw.getFirst()), "one milling input on " + face);
                var intact = Block.getDrops(cluster, level, pos, null, null, silk);
                helper.assertTrue(intact.size() == 1 && COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.isIn(intact.getFirst()),
                        "silk wins on " + face);
                var otherRoot = cluster.setValue(AmethystClusterBlock.FACING, face.getOpposite());
                var dust = Block.getDrops(otherRoot, level, pos, null, null, pick);
                helper.assertTrue(dust.size() == 1 && COIItems.ORIGINIUM_DUST.isIn(dust.getFirst()),
                        "an adjacent non-root mother cannot upgrade a deposit");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "geode_growth")
    public static void silkCanRecoverBudsButNotTheirSource(GameTestHelper helper) {
        var world = helper.getLevel();
        var pos = helper.absolutePos(WALL);
        var pick = new ItemStack(Items.IRON_PICKAXE);
        var silk = pick.copy();
        silk.enchant(world.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        var mother = COIBlocks.BUDDING_ORIGINIUM.getDefaultState();
        helper.assertTrue(mother.getPistonPushReaction() == PushReaction.DESTROY, "cannot piston the source");
        helper.assertTrue(Block.getDrops(mother, world, pos, null, null, silk).isEmpty(), "mother stays in the geode");
        var matrix = COIBlocks.ORIGINIUM_MATRIX.getDefaultState();
        var stone = Block.getDrops(matrix, world, pos, null, null, pick);
        helper.assertTrue(stone.size() == 1 && COIBlocks.ORIGINIUM_MATRIX.isIn(stone.getFirst()), "decorative lining");
        for (Block stage : stages()) {
            var state = stage.defaultBlockState();
            helper.assertTrue(state.is(BlockTags.MINEABLE_WITH_PICKAXE), "mineable");
            var drops = Block.getDrops(state, world, pos, null, null, silk);
            helper.assertTrue(drops.size() == 1 && drops.getFirst().is(stage.asItem()), "silk preserves size");
            if (stage != COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.get()) {
                helper.assertTrue(Block.getDrops(state, world, pos, null, null, pick).isEmpty(), "no immature yield");
            }
        }
        helper.succeed();
    }
}
