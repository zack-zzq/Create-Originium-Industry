package com.mealuet.create_originium_industry.client.ponder;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.item.Armament;
import com.mealuet.create_originium_industry.ponder.COIPonderKeys;
import com.mealuet.create_originium_industry.ponder.ForgePlan;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import com.tterrag.registrate.util.entry.ItemProviderEntry;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.api.scene.PonderStoryBoard;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/** Each lesson supplies both the inventory shortcuts and the contents of our Ponder index. */
public class COIPonderPlugin implements PonderPlugin {
    public record Lesson(COIPonderKeys keys, PonderStoryBoard story, List<ResourceLocation> items) {
        public Lesson {
            items = List.copyOf(items);
        }
    }

    private static Lesson lesson(COIPonderKeys keys, PonderStoryBoard story, ItemProviderEntry<?, ?>... entries) {
        return new Lesson(keys, story, Arrays.stream(entries).map(ItemProviderEntry::getId).toList());
    }

    private static Lesson forge(Armament arm) {
        var plan = ForgePlan.of(arm);
        var keys = COIPonderKeys.forge(arm);
        var item = COIItems.armament(arm);
        var story = RelicScenes.assemble(keys, item, plan.first, plan.second);
        // One example per trophy keeps its inventory shortcut a single page.
        return switch (arm) {
            case MARLIN, DESTREZA -> lesson(keys, story, item, plan.second.trophy);
            default -> lesson(keys, story, item);
        };
    }

    private static final List<Lesson> BASE = List.of(
            lesson(COIPonderKeys.DUST_GENERATION, DustScenes::generation,
                    COIBlocks.DUST_METER, COIItems.RAW_ORIGINIUM, COIItems.ORIGINIUM_DUST, AllBlocks.MILLSTONE),
            lesson(COIPonderKeys.DUST_FILTER, DustScenes::filterRecovery,
                    COIBlocks.DUST_FILTER, COIBlocks.DUST_SIEVE, COIBlocks.ALLOY_SIEVE, COIBlocks.DUST_NOZZLE),
            lesson(COIPonderKeys.PUREST_SUPERCOOLING, PurestScenes::supercooling,
                    COIBlocks.EMPTY_COOLING_CAGE, COIBlocks.COOLING_CHAMBER,
                    COIBlocks.DUST_SIEVE, COIBlocks.ALLOY_SIEVE, COIItems.PUREST_ORIGINIUM),
            lesson(COIPonderKeys.POWER_CORE, ReactorScenes::stability,
                    COIBlocks.POWER_CORE, COIBlocks.CORE_HOUSING,
                    COIBlocks.COOLING_CHAMBER, AllBlocks.FLUID_TANK, AllBlocks.SHAFT),
            lesson(COIPonderKeys.ORIGINIUM_GEODE, FieldScenes::geode,
                    COIItems.RAW_ORIGINIUM, COIBlocks.BUDDING_ORIGINIUM, COIBlocks.ORIGINIUM_MATRIX, COIBlocks.SMALL_ORIGINIUM_BUD,
                    COIBlocks.MEDIUM_ORIGINIUM_BUD, COIBlocks.LARGE_ORIGINIUM_BUD, COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER),
            lesson(COIPonderKeys.CRYSTAL_CLUSTERS, FieldScenes::clusters,
                    COIBlocks.CRYSTAL_BED, COIBlocks.CONTAMINATED_GRASS, COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER,
                    COIBlocks.DUST_METER, COIItems.ORIGINIUM_DUST,
                    COIItems.ORIGINIUM_SHARD, COIItems.ORIGINIUM_RESPIRATOR, COIItems.ORIGINIUM_FILTER_CANISTER,
                    COIItems.ORIGINIUM_SEALED_CANISTER),
            lesson(COIPonderKeys.CRYSTAL_FARMING, FieldScenes::farming,
                    COIBlocks.CRYSTAL_BED, COIBlocks.ALLOY_CASING, COIBlocks.ORIGINIUM_MATRIX,
                    AllBlocks.MECHANICAL_HARVESTER),
            lesson(COIPonderKeys.CATALYST_SUPPLY, FuelLineScenes::catalyst,
                    COIBlocks.CRYSTAL_BED, COIItems.ORIGINIUM_DUST, AllBlocks.MECHANICAL_PUMP),
            lesson(COIPonderKeys.SIEVE_FEEDING, FuelLineScenes::sieves,
                    COIBlocks.DUST_SIEVE, COIBlocks.ALLOY_SIEVE, COIItems.PUREST_ORIGINIUM, AllBlocks.DEPLOYER),
            lesson(COIPonderKeys.FUEL_SUPPLY, FuelLineScenes::reactor,
                    COIBlocks.POWER_CORE, COIBlocks.COOLING_CHAMBER, COIItems.PUREST_ORIGINIUM, AllBlocks.THRESHOLD_SWITCH),
            lesson(COIPonderKeys.FACTORY_RECOVERY, FactoryScenes::recovery,
                    COIBlocks.CONDENSER, COIBlocks.POWER_CORE, COIBlocks.COOLING_CHAMBER, AllBlocks.MECHANICAL_PUMP),
            lesson(COIPonderKeys.SURPLUS_FUEL, DispatchScenes::surplus,
                    COIBlocks.POWER_CORE, COIBlocks.CONDENSER, COIItems.PUREST_ORIGINIUM, AllBlocks.THRESHOLD_SWITCH,
                    AllBlocks.MECHANICAL_ARM, AllBlocks.ANDESITE_FUNNEL),
            lesson(COIPonderKeys.WORKSHOP_RESTART, WorkshopScenes::restart,
                    COIBlocks.POWER_CORE, COIBlocks.COOLING_CHAMBER, COIBlocks.CONDENSER,
                    AllBlocks.THRESHOLD_SWITCH, AllBlocks.MECHANICAL_PRESS),
            lesson(COIPonderKeys.POWERED_TOOLS, FieldScenes::tools,
                    COIItems.FLYWHEEL_SAW, COIItems.IMPACT_DRILL, COIItems.ORIGINIUM_ALLOY_INGOT),
            lesson(COIPonderKeys.WHALEFALL_FORGE, RelicScenes.assemble(COIPonderKeys.WHALEFALL_FORGE,
                    COIItems.WHALEFALL, ForgePlan.Part.MARROW, ForgePlan.Part.SCUTE),
                    COIItems.WHALEFALL, COIItems.AEGIR_RESONANT_MARROW, COIItems.AEGIR_PRESSURE_SCUTE),
            lesson(COIPonderKeys.DAYBREAK_FORGE, RelicScenes.assemble(COIPonderKeys.DAYBREAK_FORGE,
                    COIItems.DAYBREAK, ForgePlan.Part.WICK, ForgePlan.Part.SPRING),
                    COIItems.DAYBREAK, COIItems.IBERIAN_EVERBURNING_WICK, COIItems.IBERIAN_WINCH_SPRING));

    public static final List<Lesson> LESSONS = Stream.concat(BASE.stream(),
            Stream.of(Armament.values()).map(COIPonderPlugin::forge)).toList();

    @Override
    public String getModId() {
        return CreateOriginiumIndustry.MODID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        for (var lesson : LESSONS) {
            helper.forComponents(lesson.items()).addStoryBoard(lesson.keys().schematic(), lesson.story(),
                    COIPonderTags.ORIGINIUM_INDUSTRY);
        }
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.registerTag(COIPonderTags.ORIGINIUM_INDUSTRY)
                .addToIndex()
                .item(COIBlocks.POWER_CORE.get(), true, false)
                .title(COIPonderKeys.copy(COIPonderKeys.TAG_TITLE))
                .description(COIPonderKeys.copy(COIPonderKeys.TAG_DESCRIPTION))
                .register();

        // A lesson can also be reached via Create's Millstone. Only index this addon's own items.
        var index = helper.addToTag(COIPonderTags.ORIGINIUM_INDUSTRY);
        LESSONS.stream().flatMap(lesson -> lesson.items().stream())
                .filter(id -> id.getNamespace().equals(getModId()))
                .distinct()
                .forEach(index::add);
        helper.addTagToComponent(COIBlocks.POWER_CORE.getId(), AllCreatePonderTags.KINETIC_SOURCES);
        helper.addTagToComponent(COIBlocks.DUST_FILTER.getId(), AllCreatePonderTags.KINETIC_APPLIANCES);
    }
}
