package com.mealuet.create_originium_industry.gametest;

import com.google.gson.JsonObject;
import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIItems;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

import static com.mealuet.create_originium_industry.gametest.TestResources.ASSETS;
import static com.mealuet.create_originium_industry.gametest.TestResources.readJson;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class WorkshopGameTests {
    private WorkshopGameTests() {}

    @GameTest(template = "empty", batch = "workshop")
    public static void snowGolemAndEmptyCageShareAnInventoryView(GameTestHelper helper) {
        var empty = readJson(ASSETS + "models/item/empty_snow_golem_cage.json");
        var filled = readJson(ASSETS + "models/item/originium_cooling_chamber.json");
        var display = empty.getAsJsonObject("display");
        helper.assertValueEqual(display, filled.getAsJsonObject("display"), "identical cage angle and scale");
        var gui = display.getAsJsonObject("gui");
        helper.assertValueEqual(gui.getAsJsonArray("rotation").get(0).getAsInt(), 30, "standard elevated view");
        helper.assertValueEqual(gui.getAsJsonArray("rotation").get(1).getAsInt(), 225, "diagonal view");
        var shell = readJson(ASSETS + "models/block/empty_snow_golem_cage.json").getAsJsonArray("elements");
        var occupied = filled.getAsJsonArray("elements");
        for (int i = 0; i < shell.size(); i++) {
            helper.assertValueEqual(occupied.get(i), shell.get(i), "same cage in both states");
        }
        helper.assertTrue(occupied.size() > shell.size(), "visible snow golem");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "workshop")
    public static void machinesHaveModelsForEveryState(GameTestHelper helper) {
        for (Block block : new Block[] {COIBlocks.DUST_FILTER.get(), COIBlocks.DUST_METER.get(),
                COIBlocks.POWER_CORE.get(), COIBlocks.DUST_NOZZLE.get(), COIBlocks.DUST_SIEVE.get(),
                COIBlocks.ALLOY_SIEVE.get(), COIBlocks.COOLING_CHAMBER.get(),
                COIBlocks.EMPTY_COOLING_CAGE.get(), COIBlocks.CRYSTAL_BED.get(),
                COIBlocks.CORE_HOUSING.get(), COIBlocks.ALLOY_CASING.get()}) {
            String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
            var variants = readJson(ASSETS + "blockstates/" + id + ".json").getAsJsonObject("variants");
            var item = readJson(ASSETS + "models/item/" + id + ".json");
            helper.assertValueEqual(item.get("parent").getAsString(), "create_originium_industry:block/" + id, id);
            var models = new HashSet<String>();
            for (var state : block.getStateDefinition().getPossibleStates()) {
                String key = state.getProperties().stream()
                        .filter(property -> !property.getName().equals("waterlogged"))
                        .map(property -> property.getName() + "=" + serialized(state, property))
                        .sorted().collect(Collectors.joining(","));
                helper.assertTrue(variants.has(key), id + " missing variant " + key);
                String model = variants.getAsJsonObject(key).get("model").getAsString();
                if (models.add(model)) {
                    checkModel(helper, model, 16);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "workshop")
    public static void filtersKeepTheMeshAndMovingShaftClear(GameTestHelper helper) {
        for (String part : List.of("template/attachment", "originium_dust_nozzle")) {
            var json = readJson(ASSETS + "models/block/" + part + ".json");
            helper.assertValueEqual(json.get("render_type").getAsString(), "minecraft:cutout", part);
        }
        var filter = readJson(ASSETS + "models/block/originium_dust_filter.json");
        for (var part : filter.getAsJsonArray("elements")) {
            var from = part.getAsJsonObject().getAsJsonArray("from");
            var to = part.getAsJsonObject().getAsJsonArray("to");
            if (from.get(2).getAsFloat() >= 2 && to.get(2).getAsFloat() <= 14) continue;
            // A 4 x 4 shaft rotating through 45 degrees needs a 6 x 6 aperture.
            boolean clear = to.get(0).getAsFloat() <= 5 || from.get(0).getAsFloat() >= 11
                    || to.get(1).getAsFloat() <= 5 || from.get(1).getAsFloat() >= 11;
            helper.assertTrue(clear, "shaft blocked by " + part);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "workshop")
    public static void oreVariantsUseStoneScaleTextures(GameTestHelper helper) {
        for (var block : List.of(COIBlocks.RAW_ORIGINIUM_ORE, COIBlocks.DEEPSLATE_RAW_ORIGINIUM_ORE)) {
            String name = block.getId().getPath();
            var variants = readJson(ASSETS + "blockstates/" + name + ".json")
                    .getAsJsonObject("variants").getAsJsonArray("");
            var models = new HashSet<String>();
            for (var element : variants) {
                String model = element.getAsJsonObject().get("model").getAsString();
                helper.assertTrue(model.startsWith(CreateOriginiumIndustry.MODID + ":block/" + name), model);
                checkModel(helper, model, 16);
                models.add(model);
            }
            helper.assertTrue(models.size() >= 3, name + " needs distinct vein layouts");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "workshop")
    public static void materialStacksAndInventorySprites(GameTestHelper helper) {
        for (var entry : List.of(COIItems.RAW_ORIGINIUM, COIItems.ORIGINIUM_SHARD,
                COIItems.ORIGINIUM_DUST, COIItems.ORIGINIUM, COIItems.PUREST_ORIGINIUM,
                COIItems.ORIGINIUM_ALLOY_INGOT)) {
            String name = entry.getId().getPath();
            helper.assertValueEqual(entry.asStack().getMaxStackSize(), 64, name + " stack limit");
            checkItem(helper, name, entry == COIItems.PUREST_ORIGINIUM ? 20 : 1);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "workshop")
    public static void crystalSpiresShareParticlesWithTheirInventorySprites(GameTestHelper helper) {
        for (var stage : List.of(COIBlocks.SMALL_ORIGINIUM_BUD, COIBlocks.MEDIUM_ORIGINIUM_BUD,
                COIBlocks.LARGE_ORIGINIUM_BUD, COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER)) {
            String name = stage.getId().getPath();
            var block = readJson(ASSETS + "models/block/" + name + ".json");
            var item = readJson(ASSETS + "models/item/" + name + ".json");
            String sprite = CreateOriginiumIndustry.MODID + ":block/" + name;
            helper.assertTrue(block.getAsJsonArray("elements").size() > 1, name + " spires");
            helper.assertValueEqual(block.getAsJsonObject("textures").get("particle").getAsString(), sprite, name);
            helper.assertValueEqual(item.getAsJsonObject("textures").get("layer0").getAsString(), sprite, "item");
            checkModel(helper, sprite, 16);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "workshop")
    public static void handheldToolsHaveDepthAndShareTheirWorkingPoses(GameTestHelper helper) {
        var display = readJson(ASSETS + "models/item/powered_tool.json").getAsJsonObject("display");
        for (String context : List.of("gui", "ground", "fixed", "firstperson_righthand",
                "firstperson_lefthand", "thirdperson_righthand", "thirdperson_lefthand")) {
            helper.assertTrue(display.has(context), "pose " + context);
        }
        String ns = CreateOriginiumIndustry.MODID + ":item/";
        for (String name : List.of("originium_debug_wand", "originium_flywheel_saw", "originium_impact_drill")) {
            var model = readJson(ASSETS + "models/item/" + name + ".json");
            var base = model.getAsJsonObject("base");
            var parts = base.getAsJsonArray("elements");
            helper.assertValueEqual(model.get("loader").getAsString(), "neoforge:separate_transforms", "held only");
            var hands = model.getAsJsonObject("perspectives");
            helper.assertValueEqual(hands.size(), 4, "both hands and views");
            for (var entry : hands.entrySet()) {
                var hand = entry.getValue().getAsJsonObject();
                helper.assertValueEqual(hand.get("parent").getAsString(), "minecraft:builtin/entity", entry.getKey());
                helper.assertTrue(hand.getAsJsonObject("display").has(entry.getKey()), "grip " + entry.getKey());
            }
            String kind = name.substring("originium_".length());
            var assembled = new com.google.gson.JsonArray();
            for (String part : List.of(kind + "_body", kind + "_head", "vents")) {
                if (part.equals("vents") && kind.equals("debug_wand")) continue;
                var elements = readJson(ASSETS + "models/item/motion/" + part + ".json").getAsJsonArray("elements");
                helper.assertTrue(!elements.isEmpty(), "animated " + part);
                assembled.addAll(elements);
            }
            helper.assertValueEqual(assembled, parts, "same geometry assembled on the hand and in inventory");
            helper.assertTrue(parts.size() >= 12, name + " grip, housing and head");
            helper.assertValueEqual(base.get("parent").getAsString(), ns + "powered_tool", "pose parent");
            helper.assertValueEqual(base.getAsJsonObject("textures").get("skin").getAsString(), ns + name, name);
            helper.assertValueEqual(TestResources.pngSize(ASSETS + "textures/item/" + name + ".png"),
                    new TestResources.PngSize(16, 16), name);
            if ("originium_debug_wand".equals(name)) continue;
            var override = model.getAsJsonArray("overrides").get(0).getAsJsonObject();
            helper.assertValueEqual(override.getAsJsonObject("predicate")
                    .get(CreateOriginiumIndustry.MODID + ":overdrive").getAsInt(), 1, "overdrive");
            helper.assertValueEqual(override.get("model").getAsString(), ns + name + "_overdrive", "active model");
            var active = readJson(ASSETS + "models/item/" + name + "_overdrive.json").getAsJsonObject("base");
            helper.assertValueEqual(active.getAsJsonArray("elements"), parts, "no model shift on activation");
            helper.assertValueEqual(active.getAsJsonObject("textures").get("skin").getAsString(),
                    ns + name + "_overdrive", "active skin");
            helper.assertValueEqual(TestResources.pngSize(ASSETS + "textures/item/" + name + "_overdrive.png"),
                    new TestResources.PngSize(16, 16), "active");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "workshop")
    public static void fieldWeaponsAssembleTheirInventorySilhouettes(GameTestHelper helper) {
        checkWeapon(helper, "aegir_tidesplitter", List.of("steel", "guard", "gear", "sapphire",
                "tide_0", "tide_1", "tide_2"));
        checkWeapon(helper, "iberian_watchlight", List.of("steel", "barrel", "hammer", "trigger", "cylinder",
                "crane", "extractor", "casing", "charge", "loader", "flash"));
        checkWeapon(helper, "inquisition_rapier", List.of("steel", "foil", "gem", "upper", "lower"));
        checkWeapon(helper, "inquisition_lantern", List.of("steel", "frame", "panes", "flame"));
        checkWeapon(helper, "aegir_whalefall", List.of("steel", "upper", "lower", "port",
                "starboard", "drum", "piston", "gauge", "cable", "heel", "ring"));
        checkWeapon(helper, "iberian_daybreak", List.of("steel", "upper", "lower", "iris", "carriage", "wick"));
        var gun = readJson(ASSETS + "models/item/iberian_watchlight.json");
        var closed = gun.getAsJsonArray("item_render_order");
        helper.assertValueEqual(closed.size(), 7, "no flash or flying cartridges in the inventory");
        helper.succeed();
    }

    private static void checkWeapon(GameTestHelper helper, String name, List<String> parts) {
        var model = readJson(ASSETS + "models/item/" + name + ".json");
        helper.assertValueEqual(model.get("loader").getAsString(), "neoforge:composite", name);
        var display = model.getAsJsonObject("display");
        for (String view : List.of("gui", "ground", "fixed", "firstperson_righthand", "firstperson_lefthand",
                "thirdperson_righthand", "thirdperson_lefthand"))
            helper.assertTrue(display.has(view), "native fallback view " + view);
        var children = model.getAsJsonObject("children");
        helper.assertValueEqual(children.keySet(), new HashSet<>(parts), "composite declares every animated part");
        String skin = CreateOriginiumIndustry.MODID + ":item/" + name;
        helper.assertValueEqual(model.getAsJsonObject("textures").get("particle").getAsString(), skin, "particle");
        for (String part : parts) {
            var mesh = children.getAsJsonObject(part);
            helper.assertValueEqual(mesh.getAsJsonObject("textures").get("skin").getAsString(), skin, part);
            var elements = mesh.getAsJsonArray("elements");
            helper.assertTrue(!elements.isEmpty(), "visible geometry for " + part);
            for (var element : elements) {
                var faces = element.getAsJsonObject().getAsJsonObject("faces");
                for (var face : faces.entrySet()) {
                    var data = face.getValue().getAsJsonObject();
                    helper.assertValueEqual(data.get("texture").getAsString(), "#skin", part);
                    for (var coordinate : data.getAsJsonArray("uv")) {
                        float uv = coordinate.getAsFloat();
                        helper.assertTrue(uv >= 0 && uv <= 16, "UV within skin " + part);
                    }
                }
            }
        }
        helper.assertValueEqual(TestResources.pngSize(ASSETS + "textures/item/" + name + ".png"),
                new TestResources.PngSize(16, 16), name);
    }

    @GameTest(template = "empty", batch = "workshop")
    public static void protectionGearHasWornAndInventoryModels(GameTestHelper helper) {
        var item = readJson(ASSETS + "models/item/originium_respirator.json");
        helper.assertValueEqual(item.getAsJsonObject("base").getAsJsonObject("textures").get("layer0").getAsString(),
                "create_originium_industry:item/originium_respirator", "inventory mask");
        for (String sprite : List.of("equipment_fittings", "originium_respirator")) {
            helper.assertValueEqual(TestResources.pngSize(ASSETS + "textures/item/" + sprite + ".png"),
                    new TestResources.PngSize(16, 16), sprite);
        }
        helper.assertValueEqual(item.getAsJsonObject("perspectives").getAsJsonObject("head")
                .get("parent").getAsString(), "create_originium_industry:item/worn/respirator", "head model");
        helper.assertTrue(readJson(ASSETS + "models/item/worn/respirator.json")
                .getAsJsonArray("elements").size() > 1, "mask depth");
        for (String kind : List.of("filter", "sealed")) {
            String id = "originium_" + kind + "_canister";
            var model = readJson(ASSETS + "models/item/" + id + ".json");
            int parts = model.getAsJsonArray("elements").size();
            helper.assertTrue(parts > 10, "cartridge and fittings");
            helper.assertTrue(model.getAsJsonObject("display").has("gui"), "inventory angle");
            helper.assertValueEqual(TestResources.pngSize(ASSETS + "textures/item/" + id + ".png"),
                    new TestResources.PngSize(16, 16), "canister atlas");
            var worn = readJson(ASSETS + "models/item/worn/" + id + ".json");
            helper.assertValueEqual(worn.getAsJsonObject("textures").get("tank").getAsString(),
                    "create_originium_industry:item/" + id, "worn tank");
            helper.assertTrue(worn.getAsJsonArray("elements").size() > parts, "matching canister plus harness");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "workshop")
    public static void survivalItemsExplainTheirUseInBothLanguages(GameTestHelper helper) {
        for (String locale : List.of("en_us", "zh_cn")) {
            var lang = readJson(ASSETS + "lang/" + locale + ".json");
            for (var item : BuiltInRegistries.ITEM) {
                var id = BuiltInRegistries.ITEM.getKey(item);
                if (!id.getNamespace().equals(CreateOriginiumIndustry.MODID)
                        || item == COIItems.ORIGINIUM_DEBUG_WAND.get()) continue;
                // Create looks up the actual description id. BlockItems normally use block.*.
                String summary = item.getDescriptionId() + ".tooltip.summary";
                checkHint(helper, lang, summary);
                String alias = "item." + id.getNamespace() + "." + id.getPath() + ".tooltip.summary";
                if (!summary.equals(alias) && lang.has(alias)) {
                    helper.assertValueEqual(lang.get(alias), lang.get(summary), locale + " " + alias);
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "workshop")
    public static void machineActionsAndChamberHintsAreComplete(GameTestHelper helper) {
        for (String locale : List.of("en_us", "zh_cn")) {
            var lang = readJson(ASSETS + "lang/" + locale + ".json");
            for (var machine : List.of(COIBlocks.DUST_FILTER.asItem(), COIBlocks.POWER_CORE.asItem())) {
                String prefix = machine.getDescriptionId() + ".tooltip.";
                int actions = machine == COIBlocks.POWER_CORE.asItem() ? 6 : 4;
                for (int action = 1; action <= actions; action++) {
                    checkHint(helper, lang, prefix + "control" + action);
                    checkHint(helper, lang, prefix + "action" + action);
                }
            }
            String prefix = COIBlocks.COOLING_CHAMBER.get().getDescriptionId() + ".goggle.";
            checkHint(helper, lang, prefix + "core");
            checkHint(helper, lang, prefix + "hint");
        }
        helper.succeed();
    }

    private static void checkHint(GameTestHelper helper, JsonObject lang, String key) {
        helper.assertTrue(lang.has(key), "Missing " + key);
        String text = lang.get(key).getAsString();
        helper.assertFalse(text.isBlank(), key);
        helper.assertTrue(text.chars().filter(c -> c == '_').count() % 2 == 0, key + " unmatched highlight");
    }

    private static void checkItem(GameTestHelper helper, String id, int frames) {
        var json = readJson(ASSETS + "models/item/" + id + ".json");
        helper.assertValueEqual(json.getAsJsonObject("textures").get("layer0").getAsString(),
                "create_originium_industry:item/" + id, id);
        helper.assertValueEqual(TestResources.pngSize(ASSETS + "textures/item/" + id + ".png"),
                new TestResources.PngSize(16, 16 * frames), id);
    }

    private static <T extends Comparable<T>> String serialized(BlockState state, Property<T> property) {
        return property.getName(state.getValue(property));
    }

    @GameTest(template = "empty", batch = "workshop")
    public static void vesselModelsAndDialTextures(GameTestHelper helper) {
        var root = CreateOriginiumIndustry.MODID + ":block/reactor/";
        checkModel(helper, root + "vessel", 64);
        checkModel(helper, root + "gauge", 32);
        for (String part : new String[]{"needle", "plunger", "rod", "crank"}) {
            checkModel(helper, root + part, 16);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "workshop")
    public static void dustGaugeHasASeparateHandAndInventoryPose(GameTestHelper helper) {
        checkModel(helper, "create_originium_industry:block/meter/needle", 16);
        var needle = readJson(ASSETS + "models/block/meter/needle.json").getAsJsonArray("elements");
        var block = readJson(ASSETS + "models/block/originium_dust_meter.json").getAsJsonArray("elements");
        var item = readJson(ASSETS + "models/item/originium_dust_meter.json").getAsJsonArray("elements");
        helper.assertTrue(needle.size() >= 2, "hand and counterweight");
        helper.assertValueEqual(item.size(), block.size() + needle.size(), "hand is baked only into the item");
        var pivot = item.get(block.size()).getAsJsonObject().getAsJsonObject("rotation").getAsJsonArray("origin");
        helper.assertValueEqual(pivot.get(0).getAsFloat(), 8f, "axle x");
        helper.assertValueEqual(pivot.get(1).getAsFloat(), 6f, "axle y");
        helper.succeed();
    }

    private static void checkModel(GameTestHelper helper, String model, int pixels) {
        String prefix = CreateOriginiumIndustry.MODID + ":";
        var parents = new HashSet<String>();
        while (model.startsWith(prefix)) {
            helper.assertTrue(parents.add(model), "cyclic model " + model);
            var json = readJson(ASSETS + "models/" + model.substring(prefix.length()) + ".json");
            for (var texture : json.getAsJsonObject("textures").entrySet()) {
                String name = texture.getValue().getAsString();
                if (name.startsWith(prefix)) {
                    var size = TestResources.pngSize(ASSETS + "textures/" + name.substring(prefix.length()) + ".png");
                    int expected = name.endsWith(":block/meter/scale") ? 32 : pixels;
                    helper.assertValueEqual(size, new TestResources.PngSize(expected, expected), name);
                }
            }
            model = json.get("parent").getAsString();
        }
    }
}
