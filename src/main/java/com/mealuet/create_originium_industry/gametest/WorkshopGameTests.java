package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIBlocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.stream.Collectors;

import static com.mealuet.create_originium_industry.gametest.TestResources.ASSETS;
import static com.mealuet.create_originium_industry.gametest.TestResources.readJson;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class WorkshopGameTests {
    private WorkshopGameTests() {}

    @GameTest(template = "empty", batch = "workshop")
    public static void machinesHaveModelsForEveryState(GameTestHelper helper) {
        for (Block block : new Block[] {COIBlocks.DUST_FILTER.get(), COIBlocks.DUST_METER.get(),
                COIBlocks.POWER_CORE.get(), COIBlocks.DUST_NOZZLE.get(), COIBlocks.DUST_SIEVE.get(),
                COIBlocks.ALLOY_SIEVE.get(), COIBlocks.COOLING_CHAMBER.get(), COIBlocks.SUPER_COOLING_CHAMBER.get(),
                COIBlocks.CORE_HOUSING.get(), COIBlocks.ALLOY_CASING.get()}) {
            String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
            var variants = readJson(ASSETS + "blockstates/" + id + ".json").getAsJsonObject("variants");
            var item = readJson(ASSETS + "models/item/" + id + ".json");
            helper.assertValueEqual(item.get("parent").getAsString(), "create_originium_industry:block/" + id, id);
            var models = new HashSet<String>();
            for (var state : block.getStateDefinition().getPossibleStates()) {
                String key = state.getProperties().stream()
                        .map(property -> property.getName() + "=" + serialized(state, property))
                        .sorted().collect(Collectors.joining(","));
                helper.assertTrue(variants.has(key), id + " missing variant " + key);
                String model = variants.getAsJsonObject(key).get("model").getAsString();
                if (models.add(model)) {
                    checkModel(helper, model);
                }
            }
        }
        helper.succeed();
    }

    private static <T extends Comparable<T>> String serialized(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    private static void checkModel(GameTestHelper helper, String model) {
        String prefix = CreateOriginiumIndustry.MODID + ":";
        var parents = new HashSet<String>();
        while (model.startsWith(prefix)) {
            helper.assertTrue(parents.add(model), "cyclic model " + model);
            var json = readJson(ASSETS + "models/" + model.substring(prefix.length()) + ".json");
            for (var texture : json.getAsJsonObject("textures").entrySet()) {
                String name = texture.getValue().getAsString();
                if (name.startsWith(prefix)) {
                    var size = TestResources.pngSize(ASSETS + "textures/" + name.substring(prefix.length()) + ".png");
                    helper.assertValueEqual(size.width(), 32, name);
                    helper.assertValueEqual(size.height(), 32, name);
                }
            }
            model = json.get("parent").getAsString();
        }
    }
}
