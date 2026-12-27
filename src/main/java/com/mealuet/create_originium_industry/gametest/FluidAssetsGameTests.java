package com.mealuet.create_originium_industry.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.util.NoColorFluidAttributes;
import com.tterrag.registrate.util.entry.FluidEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;

/**
 * Coverage for issue #42: every COI world fluid has a {@code LiquidBlock},
 * {@code level=0..15} blockstates, still-particle models, and atlas sprites.
 */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class FluidAssetsGameTests {

    private FluidAssetsGameTests() {}

    @GameTest(template = "empty", batch = "fluid_assets")
    public static void allFluidsRegisterLiquidBlocks(GameTestHelper helper) {
        helper.assertValueEqual(COIFluids.ALL.size(), 7, "seven world fluids");
        for (FluidEntry<BaseFlowingFluid.Flowing> fluid : COIFluids.ALL) {
            String id = blockId(fluid);
            Block block = liquidBlock(fluid);
            helper.assertTrue(block instanceof LiquidBlock, id + " is LiquidBlock");
            helper.assertTrue(
                    BuiltInRegistries.BLOCK.containsKey(id(id)),
                    "block registry " + id
            );
            helper.assertTrue(
                    block.defaultBlockState().hasProperty(LiquidBlock.LEVEL),
                    id + " has level"
            );
            helper.assertValueEqual(
                    LiquidBlock.LEVEL.getPossibleValues().size(),
                    16,
                    id + " level count"
            );
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "fluid_assets")
    public static void fluidBlocksPlaceEveryLevel(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 2, 1);
        for (FluidEntry<BaseFlowingFluid.Flowing> fluid : COIFluids.ALL) {
            LiquidBlock block = (LiquidBlock) liquidBlock(fluid);
            String id = blockId(fluid);
            for (int level = 0; level <= 15; level++) {
                BlockState state = block.defaultBlockState().setValue(LiquidBlock.LEVEL, level);
                helper.setBlock(pos, state);
                BlockState placed = helper.getBlockState(pos);
                helper.assertTrue(placed.getBlock() == block, id + " placed level " + level);
                helper.assertValueEqual(placed.getValue(LiquidBlock.LEVEL), level, id + " level " + level);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "fluid_assets")
    public static void blockstatesCoverLevelZeroToFifteen(GameTestHelper helper) {
        for (FluidEntry<BaseFlowingFluid.Flowing> fluid : COIFluids.ALL) {
            String id = blockId(fluid);
            JsonObject root = TestResources.readJson("/assets/create_originium_industry/blockstates/" + id + ".json");
            JsonObject variants = root.getAsJsonObject("variants");
            helper.assertTrue(variants != null, id + " variants");
            for (int level = 0; level <= 15; level++) {
                String key = "level=" + level;
                helper.assertTrue(variants.has(key), id + " missing " + key);
                helper.assertValueEqual(
                        variants.getAsJsonObject(key).get("model").getAsString(),
                        CreateOriginiumIndustry.MODID + ":block/" + id,
                        id + " " + key + " model"
                );
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "fluid_assets")
    public static void blockModelsAndTexturesExist(GameTestHelper helper) {
        for (FluidEntry<BaseFlowingFluid.Flowing> fluid : COIFluids.ALL) {
            String id = blockId(fluid);
            JsonObject model = TestResources.readJson("/assets/create_originium_industry/models/block/" + id + ".json");
            helper.assertValueEqual(
                    model.getAsJsonObject("textures").get("particle").getAsString(),
                    CreateOriginiumIndustry.MODID + ":fluid/" + id + "_still",
                    id + " particle"
            );
            assertPng(helper, "/assets/create_originium_industry/textures/fluid/" + id + "_still.png");
            assertPng(helper, "/assets/create_originium_industry/textures/fluid/" + id + "_flow.png");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "fluid_assets")
    public static void fluidsUseVisibleTintAndMatchingBuckets(GameTestHelper helper) {
        for (var entry : COIFluids.ALL) {
            var source = entry.getSource();
            String id = blockId(entry);
            var type = (NoColorFluidAttributes) source.getFluidType();
            helper.assertValueEqual(type.getTintColor(source.defaultFluidState(), helper.getLevel(), BlockPos.ZERO),
                    0xFFFFFFFF, id + " world sprite has full alpha and unchanged colours");
            String bucket = BuiltInRegistries.ITEM.getKey(source.getBucket()).getPath();
            helper.assertValueEqual(bucket, id + "_bucket", id);
            var model = TestResources.readJson(TestResources.ASSETS + "models/item/" + bucket + ".json");
            helper.assertValueEqual(model.get("parent").getAsString(), "minecraft:item/generated", bucket);
            var textures = model.getAsJsonObject("textures");
            helper.assertValueEqual(textures.get("layer0").getAsString(), "minecraft:item/bucket", bucket);
            helper.assertValueEqual(textures.get("layer1").getAsString(),
                    CreateOriginiumIndustry.MODID + ":item/" + bucket, bucket);
            checkLiquidOverlay(helper, bucket);
        }
        helper.succeed();
    }

    private static void checkLiquidOverlay(GameTestHelper helper, String bucket) {
        String path = TestResources.ASSETS + "textures/item/" + bucket + ".png";
        helper.assertValueEqual(TestResources.pngSize(path), new TestResources.PngSize(16, 16), bucket);
        try (var input = FluidAssetsGameTests.class.getResourceAsStream(path)) {
            var image = ImageIO.read(input);
            Set<Integer> colours = new HashSet<>();
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                boolean inside = switch (y) {
                    case 2, 5 -> x >= 5 && x <= 10;
                    case 3, 4 -> x >= 3 && x <= 12;
                    default -> false;
                };
                int pixel = image.getRGB(x, y);
                helper.assertValueEqual(pixel >>> 24, inside ? 255 : 0, bucket + " pixel " + x + "," + y);
                if (inside) colours.add(pixel);
            }
            helper.assertTrue(colours.size() >= 3, bucket + " shading");
        } catch (IOException e) {
            throw new IllegalStateException(path, e);
        }
    }

    @GameTest(template = "empty", batch = "fluid_assets")
    public static void blocksAtlasListsEveryFluidSprite(GameTestHelper helper) {
        JsonObject atlas = TestResources.readJson("/assets/minecraft/atlases/blocks.json");
        Set<String> resources = new HashSet<>();
        for (JsonElement source : atlas.getAsJsonArray("sources")) {
            resources.add(source.getAsJsonObject().get("resource").getAsString());
        }
        for (FluidEntry<BaseFlowingFluid.Flowing> fluid : COIFluids.ALL) {
            String id = blockId(fluid);
            helper.assertTrue(
                    resources.contains(CreateOriginiumIndustry.MODID + ":fluid/" + id + "_still"),
                    "atlas still " + id
            );
            helper.assertTrue(
                    resources.contains(CreateOriginiumIndustry.MODID + ":fluid/" + id + "_flow"),
                    "atlas flow " + id
            );
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "fluid_assets")
    public static void fluidBlockLangKeysExist(GameTestHelper helper) {
        Language language = Language.getInstance();
        for (FluidEntry<BaseFlowingFluid.Flowing> fluid : COIFluids.ALL) {
            String id = blockId(fluid);
            String key = "block." + CreateOriginiumIndustry.MODID + "." + id;
            helper.assertTrue(language.has(key), "en_us loaded " + key);
            helper.assertFalse(language.getOrDefault(key).equals(key), "en_us translates " + key);
        }
        helper.succeed();
    }

    /**
     * Registrate registers the flowing fluid as {@code flowing_<id>} and the
     * {@link LiquidBlock} under the source id. {@link FluidEntry#getBlock()}
     * looks up a sibling named after the flowing fluid and is empty.
     */
    private static Block liquidBlock(FluidEntry<BaseFlowingFluid.Flowing> fluid) {
        ResourceLocation sourceId = BuiltInRegistries.FLUID.getKey(fluid.getSource());
        if (sourceId == null || !BuiltInRegistries.BLOCK.containsKey(sourceId)) {
            throw new IllegalStateException("no LiquidBlock for fluid " + sourceId);
        }
        Block block = BuiltInRegistries.BLOCK.get(sourceId);
        if (block.defaultBlockState().isAir()) {
            throw new IllegalStateException("air instead of LiquidBlock for " + sourceId);
        }
        return block;
    }

    private static String blockId(FluidEntry<BaseFlowingFluid.Flowing> fluid) {
        return BuiltInRegistries.BLOCK.getKey(liquidBlock(fluid)).getPath();
    }

    private static void assertPng(GameTestHelper helper, String resource) {
        var size = TestResources.pngSize(resource);
        // Flowing faces sample one quadrant, so they need twice the still sprite's resolution.
        int edge = resource.endsWith("_flow.png") ? 32 : 16;
        helper.assertValueEqual(size, new TestResources.PngSize(edge, edge * 16), resource + " sixteen frames");
        var animation = TestResources.readJson(resource + ".mcmeta").getAsJsonObject("animation");
        helper.assertTrue(animation.get("frametime").getAsInt() > 0, resource + " animation");
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, path);
    }
}
