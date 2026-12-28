package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIStructures;
import com.mealuet.create_originium_industry.worldgen.TideChart;
import com.mealuet.create_originium_industry.worldgen.TideChartFunction;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class TideChartGameTests {
    private TideChartGameTests() {}

    @GameTest(template = "empty", batch = "coast_data")
    public static void soundingsFollowVanillaForBothAegirCharts(GameTestHelper h) {
        var level = h.getLevel();
        var origin = h.absolutePos(BlockPos.ZERO);
        var ctx = new LootContext.Builder(new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(origin))
                .create(LootContextParamSets.CHEST)).create(Optional.empty());
        for (String tag : List.of("aegir_landmarks", "aegir_ruins")) {
            var sites = TagKey.create(Registries.STRUCTURE,
                    ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, tag));
            var function = new TideChartFunction(List.of(), sites, 2, 0, false);
            var blank = new ItemStack(Items.MAP);
            var result = function.apply(blank, ctx);
            var expected = level.findNearestMapStructure(sites, origin, 0, false);
            if (expected == null) {
                h.assertTrue(result == blank && !result.has(DataComponents.MAP_ID), tag + " empty sector");
                continue;
            }
            h.assertTrue(result.is(Items.FILLED_MAP), tag + " has a chart");
            var cross = result.get(DataComponents.MAP_DECORATIONS).decorations().get("+");
            var reference = TideChart.create(level, expected, (byte) 2);
            h.assertTrue(cross.x() == expected.getX() && cross.z() == expected.getZ()
                    && Arrays.equals(MapItem.getSavedData(result, level).colors,
                            MapItem.getSavedData(reference, level).colors), tag + " target and ink");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "coast_data")
    public static void chartSamplesSharedCornersAtSeaLevel(GameTestHelper h) {
        var biomes = h.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        var land = biomes.getHolderOrThrow(Biomes.PLAINS);
        var sea = biomes.getHolderOrThrow(Biomes.OCEAN);
        var deep = biomes.getHolderOrThrow(Biomes.DEEP_OCEAN);
        var data = MapItemSavedData.createFresh(-800, 200, (byte) 2, true, true, Level.OVERWORLD);
        int[] calls = {0};
        TideChart.survey(data, 71, pos -> {
            calls[0]++;
            h.assertTrue(pos.getY() == 71 && Math.abs(pos.getX() - data.centerX) <= 256
                    && Math.abs(pos.getZ() - data.centerZ) <= 256, "sample within the sheet at local sea level");
            return pos.getX() < data.centerX ? land : pos.getZ() < data.centerZ ? sea : deep;
        });
        h.assertValueEqual(calls[0], 33 * 33, "one lookup per shared corner");
        h.assertValueEqual(data.colors[0], (byte) 0, "northwest stays parchment");
        byte shelf = data.colors[127];
        byte abyss = data.colors[127 * 128 + 127];
        h.assertTrue(shelf != 0 && abyss != 0 && shelf != abyss, "shallow and deep water differ at the eastern edge");
        h.assertTrue(data.colors[62] != 0 && data.colors[62] != shelf, "interpolated shoreline");
        h.assertTrue(data.colors[60] == 0 && data.colors[64] == shelf, "edge and scale align with map pixels");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "coast_data")
    public static void chartTracksPlayersAndPreservesTheExactCross(GameTestHelper h) {
        var level = h.getLevel();
        var target = new BlockPos(440, 0, -568);
        var chart = TideChart.create(level, target, (byte) 2);
        var data = MapItem.getSavedData(chart, level);
        h.assertTrue(chart.is(Items.FILLED_MAP) && data != null, "vanilla map and id");
        var tag = data.save(new CompoundTag(), level.registryAccess());
        h.assertTrue(!data.locked && tag.getBoolean("trackingPosition") && tag.getBoolean("unlimitedTracking"),
                "players outside the sheet still have a pointer and can explore");
        var copy = MapItemSavedData.load(tag, level.registryAccess());
        h.assertTrue(copy.centerX == 192 && copy.centerZ == -320 && copy.scale == 2
                && Arrays.equals(copy.colors, data.colors), "same sheet and ink on reload");
        var cross = chart.get(DataComponents.MAP_DECORATIONS).decorations().get("+");
        h.assertTrue(cross.type().equals(MapDecorationTypes.RED_X) && cross.x() == target.getX()
                && cross.z() == target.getZ(), "marker near the map edge stays on the target chunk");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "coast_data")
    public static void noTargetKeepsAnOrdinaryBlankMap(GameTestHelper h) {
        var level = h.getLevel();
        var absent = ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "missing_test_group");
        var fn = new TideChartFunction(List.of(), TagKey.create(Registries.STRUCTURE, absent), 2, 6, false);
        var ctx = new LootContext.Builder(new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST)).create(Optional.empty());
        var missing = new LootContext.Builder(new LootParams.Builder(level)
                .create(LootContextParamSets.EMPTY)).create(Optional.empty());
        var paper = new ItemStack(Items.PAPER);
        var blank = new ItemStack(Items.MAP);
        h.assertTrue(fn.apply(paper, ctx) == paper && fn.apply(blank, ctx) == blank && fn.apply(blank, missing) == blank
                && !blank.has(DataComponents.MAP_ID) && !blank.has(DataComponents.ITEM_NAME), "never mislabel a fallback");
        var source = TestResources.readJson("/data/create_originium_industry/loot_table/chests/iberian_chart_case.json")
                .getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0)
                .getAsJsonObject().getAsJsonArray("functions").get(0).getAsJsonObject();
        h.assertValueEqual(source.get("function").getAsString(), COIStructures.TIDE_CHART.getId().toString(),
                "only the chart case opts in");
        var codec = COIStructures.TIDE_CHART.get().codec();
        h.assertTrue(codec.codec().parse(JsonOps.INSTANCE, source).isSuccess(), "shipped chart settings");
        source.addProperty("zoom", 5);
        h.assertTrue(codec.codec().parse(JsonOps.INSTANCE, source).isError(), "reject scales above the vanilla range");
        h.succeed();
    }
}
