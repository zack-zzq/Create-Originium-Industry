package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.compat.recipeviewer.BasinProcessDisplay;
import com.mealuet.create_originium_industry.compat.recipeviewer.DustEmissionDisplay;
import com.mealuet.create_originium_industry.compat.recipeviewer.ReactorInfoDisplay;
import com.mealuet.create_originium_industry.compat.recipeviewer.RecipeViewerEntries;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerCategory;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerData;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerInfo;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerLayout;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerPage;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import net.minecraft.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Stream;

/**
 * Coverage for issue #45: recipe-viewer pages for basin-process gates,
 * dust-emission datapack entries, and reactor fuel/cooling. Asserts the
 * common data layer so GameTestServer can run with either viewer or neither.
 */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class RecipeViewerGameTests {

    private RecipeViewerGameTests() {}

    @GameTest(template = "empty", batch = "recipe_viewer")
    public static void createFluidIngredientsKeepTheirAmounts(GameTestHelper helper) {
        var recipe = DustEmissionDisplay.recipe(id("mixing/originium_coolant"), 0, recipes(helper));
        var inputs = fluids(recipe.inputs());
        helper.assertValueEqual(inputs.size(), 2, "two distinct fluid inputs");
        helper.assertTrue(inputs.stream().anyMatch(stack -> stack.getFluid().isSame(Fluids.WATER)
                && stack.getAmount() == 200), "200 mB water");
        helper.assertTrue(inputs.stream().anyMatch(stack -> stack.getFluid().isSame(COIFluids.ORIGINIUM_CATALYST.getSource())
                && stack.getAmount() == 50), "50 mB catalyst");
        var outputs = fluids(recipe.outputs());
        helper.assertValueEqual(outputs.size(), 1, "one fluid result");
        helper.assertValueEqual(outputs.getFirst().getAmount(), 250, "250 mB coolant");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipe_viewer")
    public static void basinProcessPagesCoverDatapackGates(GameTestHelper helper) {
        List<BasinProcessDisplay> pages = entries(helper).basinProcesses();
        helper.assertValueEqual(pages.size(), 4, "four gated basin processes");

        BasinProcessDisplay filter = require(helper, pages, "mixing/filtered_molten_originium");
        helper.assertTrue(filter.spec().requireSieve(), "filter require_sieve");
        helper.assertValueEqual(filter.attachments().size(), 1, "one sieve required");
        helper.assertValueEqual(((ViewerPage.ItemInput) filter.attachments().getFirst()).ingredient().getItems().length,
                2, "both sieve alternatives in one slot");
        helper.assertFalse(filter.spec().requireCoolingChamber(), "filter no chamber");
        helper.assertFalse(fluids(filter.inputs()).isEmpty(), "filter shows molten input");
        helper.assertFalse(fluids(filter.outputs()).isEmpty(), "filter shows filtered output");

        BasinProcessDisplay supercool = require(helper, pages, "mixing/purest_originium_supercooling");
        helper.assertTrue(supercool.spec().requireCoolingChamber(), "supercool chamber");
        helper.assertTrue(supercool.attachments().getFirst() instanceof ViewerPage.ItemInput chamber
                && chamber.ingredient().test(COIBlocks.COOLING_CHAMBER.asStack())
                && chamber.ingredient().test(COIBlocks.SUPER_COOLING_CHAMBER.asStack()), "either chamber works");
        var fuel = (ViewerPage.ItemInput) supercool.attachments().get(1);
        helper.assertTrue(fuel.ingredient().test(net.minecraft.world.item.Items.BLUE_ICE.getDefaultInstance())
                && fuel.ingredient().getItems().length == 1, "supercooling requires feeding blue ice");
        var coolant = require(helper, pages, "mixing/originium_coolant");
        var snow = (ViewerPage.ItemInput) coolant.attachments().get(1);
        helper.assertTrue(snow.ingredient().test(net.minecraft.world.item.Items.SNOWBALL.getDefaultInstance()),
                "a snowball is enough for coolant");
        helper.assertTrue(supercool.spec().rejectHeat(), "supercool reject_heat");
        helper.assertTrue(supercool.outputs().getFirst() instanceof ViewerPage.ItemOutput, "supercool shows purest output");

        BasinProcessDisplay recover = require(helper, pages, "mixing/purest_molten_supercooling");
        helper.assertTrue(recover.spec().requireCoolingChamber(), "recovery chamber");
        helper.assertTrue(recover.spec().rejectHeat(), "recovery reject_heat");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipe_viewer")
    public static void dustEmissionPagesCoverDatapackEntries(GameTestHelper helper) {
        List<DustEmissionDisplay> pages = entries(helper).dustEmissions();
        var data = ViewerData.fromServer();
        helper.assertTrue(data.recipes().containsKey(id("example/datapack_only")), "keep data-only rule");
        helper.assertValueEqual(pages.size(), data.recipes().size() + data.items().size() + data.tags().size() - 1,
                "all recipe + item + tag entries except the example");
        helper.assertTrue(pages.stream().noneMatch(p -> p.id().equals(id("example/datapack_only"))),
                "skip the empty example page");

        DustEmissionDisplay milling = requireDust(helper, pages, DustEmissionDisplay.Kind.RECIPE,
                "milling/raw_originium_milling");
        helper.assertValueEqual(milling.amount(), COIConfig.DUST_FROM_MILLING.get(), "milling uses config override");
        helper.assertFalse(items(milling).isEmpty(), "milling shows raw input");
        helper.assertValueEqual(milling.outputs().size(), 2, "two actual products, no dust item");
        helper.assertTrue(milling.outputs().getFirst() instanceof ViewerPage.ItemOutput fixed
                && fixed.stack().getCount() == 3 && fixed.chance() == 1, "three guaranteed shards");
        helper.assertTrue(milling.outputs().getLast() instanceof ViewerPage.ItemOutput bonus
                && bonus.stack().getCount() == 1 && bonus.chance() == 0.6f, "one 60% bonus shard");

        DustEmissionDisplay catalyst = requireDust(helper, pages, DustEmissionDisplay.Kind.RECIPE,
                "mixing/catalyst_mixing");
        helper.assertValueEqual(catalyst.amount(), 0, "catalyst is an explicit non-emitter");
        helper.assertTrue(catalyst.outputs().stream().noneMatch(ViewerPage.ItemOutput.class::isInstance),
                "zero-emission catalyst has no fake item output");

        DustEmissionDisplay tag = requireDust(helper, pages, DustEmissionDisplay.Kind.ITEM_TAG,
                "dust_producing");
        helper.assertValueEqual(tag.amount(), 40, "dust_producing tag amount");
        helper.assertFalse(tag.inputs().isEmpty(), "tag enumerates as an ingredient");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipe_viewer")
    public static void reactorPagesSurfaceFuelAndCooling(GameTestHelper helper) {
        List<ReactorInfoDisplay> pages = entries(helper).reactorInfo();
        helper.assertValueEqual(pages.size(), 3, "fuel + cooling + structure");

        ReactorInfoDisplay fuel = page(helper, pages, ReactorInfoDisplay.Kind.FUEL);
        helper.assertTrue(
                items(fuel).stream().anyMatch(stack -> stack.is(COIItems.PUREST_ORIGINIUM.get())),
                "fuel page includes purest originium"
        );
        helper.assertTrue(
                items(fuel).stream().anyMatch(stack -> stack.is(COIBlocks.POWER_CORE.get().asItem())),
                "fuel page includes power core"
        );
        helper.assertValueEqual(fuel.fuelTicks(), COIConfig.reactorFuelTicksPerItem(), "server fuel ticks for the viewer");

        ReactorInfoDisplay cooling = page(helper, pages, ReactorInfoDisplay.Kind.COOLING);
        helper.assertTrue(
                fluids(cooling.inputs()).stream().anyMatch(stack -> stack.getFluid().isSame(COIFluids.ORIGINIUM_COOLANT.getSource())),
                "cooling page includes originium coolant"
        );
        helper.assertTrue(
                fluids(cooling.inputs()).stream().anyMatch(stack -> stack.getFluid().isSame(Fluids.WATER)),
                "cooling page includes water"
        );
        helper.assertTrue(
                fluids(cooling.inputs()).stream().anyMatch(stack -> stack.getFluid().isSame(COIFluids.HOT_WATER.getSource())),
                "cooling page includes hot water"
        );

        ReactorInfoDisplay structure = page(helper, pages, ReactorInfoDisplay.Kind.STRUCTURE);
        helper.assertTrue(
                items(structure).stream().anyMatch(stack -> stack.is(COIBlocks.COOLING_CHAMBER.get().asItem())),
                "structure page includes cooling chamber"
        );
        helper.assertTrue(
                items(structure).stream().anyMatch(com.simibubi.create.AllBlocks.FLUID_TANK::isIn)
                        && items(structure).stream().anyMatch(com.simibubi.create.AllBlocks.SHAFT::isIn)
                        && items(structure).stream().anyMatch(stack -> stack.is(net.minecraft.world.item.Items.BLUE_ICE)),
                "tank, shaft and cooler fuel are searchable"
        );
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipe_viewer")
    public static void sharedPagesFitAndWorkstationsCoverBothChambers(GameTestHelper helper) {
        var entries = entries(helper);
        Stream.of(entries.basinProcesses(), entries.dustEmissions(), entries.reactorInfo())
                .flatMap(List::stream).forEach(page -> {
                    var layout = ViewerLayout.of(page);
                    helper.assertValueEqual(layout.hidden(), 0, "all built-in slots fit");
                    assertLayout(helper, layout);
                });
        helper.assertTrue(ViewerCategory.BASIN_PROCESS.workstations().stream()
                .anyMatch(stack -> stack.is(COIBlocks.SUPER_COOLING_CHAMBER.get().asItem())), "super chamber shortcut");
        helper.assertValueEqual(ViewerInfo.all().size(), 14, "ingredient descriptions");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipe_viewer")
    public static void allVisibleViewerTextHasBothTranslations(GameTestHelper helper) {
        var entries = entries(helper);
        var en = TestResources.readJson("/assets/create_originium_industry/lang/en_us.json");
        var zh = TestResources.readJson("/assets/create_originium_industry/lang/zh_cn.json");
        Stream<Component> pages = Stream.of(entries.basinProcesses(), entries.dustEmissions(), entries.reactorInfo())
                .flatMap(List::stream).flatMap(page -> Stream.concat(Stream.of(page.title()), page.notes().stream()));
        var categories = Arrays.stream(ViewerCategory.values()).map(ViewerCategory::title);
        var descriptions = ViewerInfo.all().stream().map(ViewerInfo::text);
        Stream.of(pages, categories, descriptions).flatMap(stream -> stream).forEach(component -> {
            helper.assertTrue(component.getContents() instanceof TranslatableContents, "localized viewer text");
            String key = ((TranslatableContents) component.getContents()).getKey();
            helper.assertTrue(en.has(key) && zh.has(key), "missing viewer translation " + key);
        });
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipe_viewer")
    public static void largePackRecipesKeepSearchableIngredientsInsideBounds(GameTestHelper helper) {
        ViewerPage page = new ViewerPage() {
            @Override public ResourceLocation id() { return RecipeViewerGameTests.id("large"); }
            @Override public Component title() { return Component.empty(); }
            @Override public List<Component> notes() { return List.of(); }
            @Override public List<Stack> inputs() { return Collections.nCopies(20, new ItemInput(Ingredient.of(Items.IRON_INGOT))); }
            @Override public List<Stack> outputs() { return Collections.nCopies(9, new ItemOutput(COIItems.ORIGINIUM.asStack(), 1)); }
        };
        var layout = ViewerLayout.of(page);
        helper.assertValueEqual(layout.slots().size(), 29, "all slots indexed");
        helper.assertTrue(layout.hidden() > 0, "overflow disclosed");
        assertLayout(helper, layout);
        helper.succeed();
    }

    private static void assertLayout(GameTestHelper helper, ViewerLayout layout) {
        var visible = layout.slots().stream().filter(ViewerLayout.Slot::visible).toList();
        for (int i = 0; i < visible.size(); ++i) {
            var slot = visible.get(i);
            boolean attachment = slot.role() == ViewerLayout.Role.ATTACHMENT;
            helper.assertTrue(slot.x() >= 1 && slot.x() + 17 <= ViewerLayout.WIDTH, "horizontal bounds");
            helper.assertTrue(slot.y() >= (attachment ? ViewerLayout.NOTES : ViewerLayout.HEADER)
                    && slot.y() + 17 <= (attachment ? ViewerLayout.HEIGHT : ViewerLayout.NOTES), "vertical bounds");
            for (int j = 0; j < i; ++j) {
                var other = visible.get(j);
                helper.assertTrue(Math.abs(slot.x() - other.x()) >= 18 || Math.abs(slot.y() - other.y()) >= 18,
                        "slot borders do not overlap");
            }
        }
    }

    @GameTest(template = "empty", batch = "recipe_viewer")
    public static void originiumTagsHaveNamesInBothLanguages(GameTestHelper helper) {
        var en = TestResources.readJson(TestResources.ASSETS + "lang/en_us.json");
        var zh = TestResources.readJson(TestResources.ASSETS + "lang/zh_cn.json");
        for (var registry : List.of(BuiltInRegistries.ITEM, BuiltInRegistries.BLOCK, BuiltInRegistries.FLUID)) {
            var tags = registry.getTagNames().map(tag -> tag.location())
                    .filter(id -> id.getNamespace().equals(CreateOriginiumIndustry.MODID)
                            || id.getNamespace().equals("c")
                            && (id.getPath().contains("originium") || id.getPath().equals("hot_water")))
                    .toList();
            helper.assertFalse(tags.isEmpty(), "loaded tags for " + registry.key().location());
            for (var id : tags) {
                var key = Util.makeDescriptionId("tag." + registry.key().location().getPath(), id);
                helper.assertTrue(en.has(key) && zh.has(key), "missing tag name " + key);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipe_viewer")
    public static void viewerIdsAreSeparateFromCraftsAndFromEachOther(GameTestHelper helper) {
        var entries = entries(helper);
        var ids = new HashSet<ResourceLocation>();
        for (ViewerCategory category : ViewerCategory.values()) {
            List<? extends ViewerPage> pages = switch (category) {
                case BASIN_PROCESS -> entries.basinProcesses();
                case DUST_EMISSION -> entries.dustEmissions();
                case REACTOR -> entries.reactorInfo();
            };
            for (ViewerPage page : pages) {
                var key = page.viewerId(category.id());
                helper.assertTrue(key.getPath().startsWith("/"), "synthetic recipe " + key);
                helper.assertTrue(ids.add(key), "duplicate viewer id " + key);
                helper.assertTrue(recipes(helper).byKey(key).isEmpty(), "never replace a real recipe " + page.id());
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipe_viewer")
    public static void matchingRecipeItemAndTagNamesRemainDistinct(GameTestHelper helper) {
        var category = ViewerCategory.DUST_EMISSION.id();
        var names = List.of(id("sample"), ResourceLocation.fromNamespaceAndPath("other", "sample"));
        var ids = new HashSet<ResourceLocation>();
        for (var name : names) {
            for (var kind : DustEmissionDisplay.Kind.values()) {
                var page = new DustEmissionDisplay(kind, name, 10, Component.empty(), List.of(), List.of());
                var key = page.viewerId(category);
                helper.assertTrue(ids.add(key), "collision for " + name + " and " + kind);
                helper.assertValueEqual(page.viewerId(category), key, "stable page id");
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "recipe_viewer")
    public static void optionalPluginsShipWithoutBeingLoadedByTheServer(GameTestHelper helper) {
        String root = "/com/mealuet/create_originium_industry/compat/";
        for (String plugin : List.of("jei/COIJeiPlugin", "emi/COIEmiPlugin")) {
            helper.assertTrue(CreateOriginiumIndustry.class.getResource(root + plugin + ".class") != null,
                    "missing optional plugin " + plugin);
        }
        helper.succeed();
    }

    private static List<ItemStack> items(ViewerPage page) {
        return page.inputs().stream().filter(ViewerPage.ItemInput.class::isInstance)
                .map(ViewerPage.ItemInput.class::cast).flatMap(slot -> Arrays.stream(slot.ingredient().getItems())).toList();
    }

    private static List<FluidStack> fluids(List<ViewerPage.Stack> slots) {
        return slots.stream().filter(ViewerPage.FluidSlot.class::isInstance)
                .map(ViewerPage.FluidSlot.class::cast).flatMap(slot -> slot.choices().stream()).toList();
    }

    private static RecipeViewerEntries entries(GameTestHelper helper) {
        return new RecipeViewerEntries(recipes(helper), ViewerData.fromServer());
    }

    private static RecipeManager recipes(GameTestHelper helper) {
        return helper.getLevel().getRecipeManager();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, path);
    }

    private static BasinProcessDisplay require(GameTestHelper helper, List<BasinProcessDisplay> pages, String path) {
        return pages.stream()
                .filter(page -> page.id().equals(id(path)))
                .findFirst()
                .orElseGet(() -> {
                    helper.fail("missing basin process page: " + path);
                    return pages.getFirst();
                });
    }

    private static DustEmissionDisplay requireDust(
            GameTestHelper helper, List<DustEmissionDisplay> pages, DustEmissionDisplay.Kind kind, String path) {
        ResourceLocation expected = id(path);
        return pages.stream()
                .filter(page -> page.kind() == kind && page.id().equals(expected))
                .findFirst()
                .orElseGet(() -> {
                    helper.fail("missing dust emission page: " + kind + " " + path);
                    return pages.getFirst();
                });
    }

    private static ReactorInfoDisplay page(GameTestHelper helper, List<ReactorInfoDisplay> pages,
                                           ReactorInfoDisplay.Kind kind) {
        return pages.stream()
                .filter(page -> page.kind() == kind)
                .findFirst()
                .orElseGet(() -> {
                    helper.fail("missing reactor page: " + kind);
                    return pages.getFirst();
                });
    }
}
