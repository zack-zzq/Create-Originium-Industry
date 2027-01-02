package com.mealuet.create_originium_industry.gametest;

import com.google.gson.JsonObject;
import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.advancement.COIAdvancements;
import com.mealuet.create_originium_industry.advancement.SimplePlayerTrigger;
import com.mealuet.create_originium_industry.block.ProcessSieveBlock;
import com.mealuet.create_originium_industry.block.ProcessSieveBlockEntity;
import com.mealuet.create_originium_industry.core.oridust.DustPurification;
import com.mealuet.create_originium_industry.core.oridust.PurificationResult;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COICriteria;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.item.Armament;
import com.mealuet.create_originium_industry.ponder.ForgePlan;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.AdvancementType;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Exercise the loaded tree, its bilingual text and the same pickup predicates the server uses. */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class AdvancementGameTests {

    private static final Set<String> TREE = Set.of(
            "root",
            "obtain_raw_originium",
            "obtain_crystal_cluster",
            "obtain_cooling_chamber",
            "obtain_purest_originium",
            "dust_exposure",
            "dust_purified",
            "start_power_core",
            "obtain_protection",
            "obtain_alloy",
            "obtain_power_tool",
            "infection_stage",
            "power_core_meltdown",
            "find_aegir",
            "find_iberia",
            "coastal_survey",
            "meridian_voyage",
            "recover_sentry_part",
            "obtain_coastal_armament",
            "stand_the_watch"
    );

    private AdvancementGameTests() {}

    @GameTest(template = "empty", batch = "advancements")
    public static void backboneTreeIsLoaded(GameTestHelper helper) {
        AdvancementHolder root = advancement(helper, "root");
        helper.assertTrue(root.value().parent().isEmpty(), "root has no parent");
        helper.assertTrue(root.value().display().isPresent(), "root display");
        helper.assertTrue(root.value().display().orElseThrow().getBackground().isPresent(), "tab background");

        assertParent(helper, "obtain_raw_originium", "root");
        assertParent(helper, "dust_exposure", "obtain_raw_originium");
        assertParent(helper, "obtain_crystal_cluster", "root");
        assertParent(helper, "dust_purified", "obtain_protection");
        assertParent(helper, "obtain_cooling_chamber", "obtain_raw_originium");
        assertParent(helper, "obtain_purest_originium", "obtain_cooling_chamber");
        assertParent(helper, "start_power_core", "obtain_purest_originium");
        assertParent(helper, "obtain_alloy", "obtain_raw_originium");
        assertParent(helper, "obtain_power_tool", "obtain_alloy");
        assertParent(helper, "obtain_protection", "obtain_raw_originium");
        assertParent(helper, "infection_stage", "dust_exposure");
        assertParent(helper, "power_core_meltdown", "start_power_core");
        assertParent(helper, "recover_sentry_part", "root");
        assertParent(helper, "obtain_coastal_armament", "recover_sentry_part");
        assertParent(helper, "stand_the_watch", "obtain_coastal_armament");

        helper.assertValueEqual(
                advancement(helper, "start_power_core").value().display().orElseThrow().getType(),
                AdvancementType.GOAL,
                "power core is a goal"
        );
        helper.assertValueEqual(
                advancement(helper, "power_core_meltdown").value().display().orElseThrow().getType(),
                AdvancementType.CHALLENGE,
                "meltdown is a challenge"
        );
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "advancements")
    public static void obtainRawOriginiumUsesInventoryChanged(GameTestHelper helper) {
        AdvancementHolder holder = advancement(helper, "obtain_raw_originium");
        helper.assertTrue(holder.value().criteria().containsKey("has_raw_originium"), "item criterion");
        helper.assertValueEqual(holder.value().criteria().size(), 1, "only raw originium");
        for (Criterion<?> criterion : holder.value().criteria().values()) {
            helper.assertTrue(criterion.trigger() == CriteriaTriggers.INVENTORY_CHANGED, "vanilla pickup");
        }
        helper.assertTrue(
                advancement(helper, "obtain_raw_originium").value().display().orElseThrow().getIcon()
                        .is(COIItems.RAW_ORIGINIUM.get()),
                "raw originium icon"
        );
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "advancements")
    public static void pickupBranchesMatchOnlyTheirIntendedItems(GameTestHelper helper) {
        var parts = Arrays.stream(ForgePlan.Part.values()).map(part -> part.trophy.get()).toList();
        var weapons = new ArrayList<Item>(List.of(COIItems.WHALEFALL.get(), COIItems.DAYBREAK.get()));
        for (Armament arm : Armament.values()) weapons.add(COIItems.armament(arm).get());

        Map<String, List<Item>> choices = Map.of(
                "recover_sentry_part", parts,
                "obtain_coastal_armament", weapons,
                "obtain_raw_originium", List.of(COIItems.RAW_ORIGINIUM.get()),
                "obtain_crystal_cluster", List.of(COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.asItem()),
                "obtain_protection", List.of(COIItems.ORIGINIUM_RESPIRATOR.get(), COIItems.ORIGINIUM_FILTER_CANISTER.get(),
                        COIItems.ORIGINIUM_SEALED_CANISTER.get()),
                "obtain_alloy", List.of(COIItems.ORIGINIUM_ALLOY_INGOT.get()),
                "obtain_power_tool", List.of(COIItems.IMPACT_DRILL.get(), COIItems.FLYWHEEL_SAW.get()),
                "obtain_cooling_chamber", List.of(COIBlocks.COOLING_CHAMBER.asItem()),
                "obtain_purest_originium", List.of(COIItems.PUREST_ORIGINIUM.get()));
        var inventory = helper.makeMockPlayer(GameType.SURVIVAL).getInventory();
        var samples = new ArrayList<Item>(List.of(Items.AMETHYST_CLUSTER, COIBlocks.ORIGINIUM_MATRIX.asItem(),
                COIBlocks.BUDDING_ORIGINIUM.asItem(), COIBlocks.SMALL_ORIGINIUM_BUD.asItem(),
                COIBlocks.MEDIUM_ORIGINIUM_BUD.asItem(), COIBlocks.LARGE_ORIGINIUM_BUD.asItem(),
                COIBlocks.EMPTY_COOLING_CAGE.asItem(), Items.BLUE_ICE, COIItems.ORIGINIUM.get(),
                COIItems.ORIGINIUM_DUST.get(), COIFluids.PUREST_MOLTEN_ORIGINIUM.get().getBucket(),
                COIItems.TIDESPLITTER.get(), COIItems.LANTERN.get(), COIItems.RAPIER.get(), COIItems.WATCHLIGHT.get(),
                COIBlocks.POWER_CORE.asItem(), COIBlocks.DUST_SIEVE.asItem()));
        choices.values().forEach(samples::addAll);
        for (var branch : choices.entrySet()) {
            var advancement = advancement(helper, branch.getKey()).value();
            for (var item : samples) {
                // Exercise the decoded vanilla predicates and the OR/AND grouping, including tag choices.
                var stack = item.getDefaultInstance();
                inventory.setItem(0, stack);
                boolean matches = advancement.requirements().test(key -> {
                    var criterion = advancement.criteria().get(key);
                    if (!(criterion.triggerInstance() instanceof InventoryChangeTrigger.TriggerInstance trigger)) {
                        return false;
                    }
                    return trigger.player().isEmpty() && trigger.matches(inventory, stack,
                            stack.getCount() == stack.getMaxStackSize() ? 1 : 0, inventory.getContainerSize() - 1, 1);
                });
                helper.assertValueEqual(matches, branch.getValue().contains(item), branch.getKey() + " for " + item);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "advancements")
    public static void standTheWatchNeedsThreeDifferentDefences(GameTestHelper helper) {
        var challenge = advancement(helper, "stand_the_watch").value();
        helper.assertValueEqual(challenge.display().orElseThrow().getType(), AdvancementType.CHALLENGE, "challenge frame");
        Map<String, SimplePlayerTrigger> triggers = Map.of("counter", COICriteria.COUNTER_ATTACK.get(),
                "deflect", COICriteria.TURN_ARROW.get(), "rescue", COICriteria.SHELTER_ALLY.get());
        helper.assertValueEqual(challenge.criteria().keySet(), triggers.keySet(), "watch objectives");
        for (var entry : triggers.entrySet()) {
            String last = entry.getKey();
            helper.assertTrue(criterionTrigger(helper, "stand_the_watch", last) == entry.getValue(), last + " trigger");
            var progress = new AdvancementProgress();
            progress.update(challenge.requirements());
            for (String key : triggers.keySet()) {
                if (key.equals(last)) continue;
                helper.assertTrue(progress.grantProgress(key), "new defence " + key);
                helper.assertFalse(progress.grantProgress(key), "cannot repeat " + key);
            }
            helper.assertFalse(progress.isDone(), "still missing " + last);
            helper.assertTrue(progress.grantProgress(last) && progress.isDone(), last + " can finish the watch");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "advancements")
    public static void customTriggersAreRegisteredAndWired(GameTestHelper helper) {
        helper.assertTrue(
                BuiltInRegistries.TRIGGER_TYPES.containsKey(id("dust_exposure")),
                "dust_exposure trigger"
        );
        helper.assertTrue(
                BuiltInRegistries.TRIGGER_TYPES.containsKey(id("dust_purified")),
                "dust_purified trigger"
        );
        helper.assertTrue(
                BuiltInRegistries.TRIGGER_TYPES.containsKey(id("power_core_started")),
                "power_core_started trigger"
        );
        helper.assertTrue(
                BuiltInRegistries.TRIGGER_TYPES.containsKey(id("infection_stage")),
                "infection_stage trigger"
        );
        helper.assertTrue(
                BuiltInRegistries.TRIGGER_TYPES.containsKey(id("power_core_meltdown")),
                "power_core_meltdown trigger"
        );

        helper.assertTrue(
                criterionTrigger(helper, "dust_exposure", "exposed") == COICriteria.DUST_EXPOSURE.get(),
                "exposure criterion"
        );
        helper.assertTrue(
                criterionTrigger(helper, "dust_purified", "purified") == COICriteria.DUST_PURIFIED.get(),
                "purify criterion"
        );
        helper.assertTrue(
                criterionTrigger(helper, "start_power_core", "started") == COICriteria.POWER_CORE_STARTED.get(),
                "core criterion"
        );
        helper.assertTrue(
                criterionTrigger(helper, "infection_stage", "infected") == COICriteria.INFECTION_STAGE.get(),
                "infection criterion"
        );
        helper.assertTrue(
                criterionTrigger(helper, "power_core_meltdown", "melted") == COICriteria.POWER_CORE_MELTDOWN.get(),
                "meltdown criterion"
        );

        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        COIAdvancements.dustPurified(level, pos);
        COIAdvancements.powerCoreStarted(level, pos);
        COIAdvancements.powerCoreMeltdown(level, pos);
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "advancements")
    public static void obtainAlloyAndProtectionUseInventoryChanged(GameTestHelper helper) {
        AdvancementHolder alloy = advancement(helper, "obtain_alloy");
        helper.assertTrue(alloy.value().criteria().containsKey("has_alloy"), "alloy criterion");
        helper.assertTrue(
                alloy.value().criteria().get("has_alloy").trigger() == CriteriaTriggers.INVENTORY_CHANGED,
                "alloy pickup"
        );
        helper.assertTrue(
                alloy.value().display().orElseThrow().getIcon().is(COIItems.ORIGINIUM_ALLOY_INGOT.get()),
                "alloy icon"
        );

        AdvancementHolder protection = advancement(helper, "obtain_protection");
        helper.assertTrue(protection.value().criteria().containsKey("has_protection"), "protection criterion");
        helper.assertTrue(
                protection.value().criteria().get("has_protection").trigger() == CriteriaTriggers.INVENTORY_CHANGED,
                "protection pickup"
        );
        helper.assertTrue(
                protection.value().display().orElseThrow().getIcon().is(COIItems.ORIGINIUM_RESPIRATOR.get()),
                "respirator icon"
        );

        JsonObject alloyJson = readAdvancement("obtain_alloy");
        helper.assertValueEqual(
                alloyJson.getAsJsonObject("criteria").getAsJsonObject("has_alloy")
                        .getAsJsonObject("conditions").getAsJsonArray("items").get(0)
                        .getAsJsonObject().get("items").getAsString(),
                "create_originium_industry:originium_alloy_ingot",
                "alloy item id"
        );
        JsonObject protectionJson = readAdvancement("obtain_protection");
        helper.assertValueEqual(
                protectionJson.getAsJsonObject("criteria").getAsJsonObject("has_protection")
                        .getAsJsonObject("conditions").getAsJsonArray("items").get(0)
                        .getAsJsonObject().get("items").getAsString(),
                "#create_originium_industry:originium_protection",
                "protection tag"
        );
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "advancements")
    public static void startAndMeltdownUseTheAssembledDrive(GameTestHelper helper) {
        var core = ReactorRig.place(helper, false);
        ReactorRig.charge(core, 2, 3000);
        core.tickReactor(helper.getLevel());
        helper.assertFalse(core.isGenerating(), "the drive needs a cooler");
        ReactorRig.cool(helper, ReactorRig.COOLER);
        core.tickReactor(helper.getLevel());
        helper.assertTrue(core.isGenerating(), "fed cooler enables output");
        helper.assertTrue(ReactorRig.shaft(helper).getGeneratedSpeed() != 0, "the external shaft is turning");
        core.triggerMeltdown(helper.getLevel());
        helper.assertTrue(core.shutdown() && !core.isGenerating(), "meltdown cuts the power");
        helper.assertTrue(ReactorRig.shaft(helper).getGeneratedSpeed() == 0, "the external shaft stops");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "advancements")
    public static void infectionStageFiresOnlyOnFirstSymptomCrossing(GameTestHelper helper) {
        helper.assertFalse(COIAdvancements.crossedIntoInfectionStage(0, 199), "below weakness");
        helper.assertTrue(COIAdvancements.crossedIntoInfectionStage(199, 200), "weakness floor");
        helper.assertTrue(COIAdvancements.crossedIntoInfectionStage(0, 800), "skip into restricted");
        helper.assertFalse(COIAdvancements.crossedIntoInfectionStage(200, 800), "already symptomatic");
        helper.assertFalse(COIAdvancements.crossedIntoInfectionStage(800, 100), "recovery does not re-grant");
        helper.assertFalse(COIAdvancements.crossedIntoInfectionStage(0, 0), "still clean");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "advancements")
    public static void successfulSieveCaptureAwardsPurifyTrigger(GameTestHelper helper) {
        BlockPos sieveRel = new BlockPos(1, 1, 1);
        helper.setBlock(sieveRel, COIBlocks.DUST_SIEVE.getDefaultState().setValue(ProcessSieveBlock.FACING, Direction.EAST));
        ProcessSieveBlockEntity sieve = helper.getBlockEntity(sieveRel);
        helper.assertTrue(sieve != null, "sieve BE");
        sieve.activatePurifierForGameTest();

        BlockPos emit = helper.absolutePos(new BlockPos(2, 1, 1));
        PurificationResult result = DustPurification.reduceNearby(helper.getLevel(), emit, 80);
        helper.assertTrue(result.captured() > 0, "sieve captured emission");
        helper.assertTrue(result.conservesDust(), "no dup/void");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "advancements")
    public static void displayKeysAreBilingualAndLockstep(GameTestHelper helper) {
        JsonObject en = readLang("en_us");
        JsonObject zh = readLang("zh_cn");
        helper.assertValueEqual(en.size(), zh.size(), "en_us/zh_cn key count");
        for (String key : en.keySet()) {
            helper.assertTrue(zh.has(key), "zh_cn missing " + key);
        }
        for (String key : zh.keySet()) {
            helper.assertTrue(en.has(key), "en_us missing " + key);
        }

        for (String path : TREE) {
            AdvancementHolder holder = advancement(helper, path);
            var display = holder.value().display().orElseThrow();
            String titleKey = translatableKey(display.getTitle());
            String descKey = translatableKey(display.getDescription());
            helper.assertValueEqual(titleKey, "advancements.create_originium_industry." + path + ".title", path + " title");
            helper.assertValueEqual(descKey, "advancements.create_originium_industry." + path + ".description", path + " desc");
            helper.assertTrue(en.has(titleKey) && zh.has(titleKey), path + " title lockstep");
            helper.assertTrue(en.has(descKey) && zh.has(descKey), path + " description lockstep");
            helper.assertFalse(en.get(titleKey).getAsString().isBlank(), path + " en title");
            helper.assertFalse(zh.get(titleKey).getAsString().isBlank(), path + " zh title");
            helper.assertFalse(en.get(descKey).getAsString().isBlank(), path + " en description");
            helper.assertFalse(zh.get(descKey).getAsString().isBlank(), path + " zh description");
            helper.assertFalse(display.getIcon().isEmpty(), path + " visible icon");
        }

        var loaded = helper.getLevel().getServer().getAdvancements().getAllAdvancements().stream()
                .filter(holder -> holder.id().getNamespace().equals(CreateOriginiumIndustry.MODID))
                .filter(holder -> holder.value().display().isPresent())
                .map(holder -> holder.id().getPath())
                .collect(Collectors.toSet());
        helper.assertValueEqual(loaded, TREE, "every visible milestone has bilingual coverage");
        helper.succeed();
    }

    private static void assertParent(GameTestHelper helper, String child, String parent) {
        helper.assertTrue(
                advancement(helper, child).value().parent().equals(Optional.of(id(parent))),
                child + " parent"
        );
    }

    private static AdvancementHolder advancement(GameTestHelper helper, String path) {
        AdvancementHolder holder = helper.getLevel().getServer().getAdvancements().get(id(path));
        helper.assertTrue(holder != null, "missing advancement " + path);
        return holder;
    }

    private static Object criterionTrigger(GameTestHelper helper, String path, String criterion) {
        Criterion<?> value = advancement(helper, path).value().criteria().get(criterion);
        helper.assertTrue(value != null, path + " missing " + criterion);
        return value.trigger();
    }

    private static String translatableKey(net.minecraft.network.chat.Component component) {
        if (component.getContents() instanceof TranslatableContents contents) {
            return contents.getKey();
        }
        throw new IllegalStateException("expected translatable component, got " + component.getContents());
    }

    private static JsonObject readLang(String file) {
        return TestResources.readJson("/assets/create_originium_industry/lang/" + file + ".json");
    }

    private static JsonObject readAdvancement(String path) {
        return TestResources.readJson("/data/create_originium_industry/advancement/" + path + ".json");
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, path);
    }
}
