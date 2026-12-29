package com.mealuet.create_originium_industry.index;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.item.Armament;
import com.mealuet.create_originium_industry.item.ArmamentItem;
import com.mealuet.create_originium_industry.item.DaybreakItem;
import com.mealuet.create_originium_industry.item.FlywheelSawItem;
import com.mealuet.create_originium_industry.item.ImpactDrillItem;
import com.mealuet.create_originium_industry.item.InquisitionLanternItem;
import com.mealuet.create_originium_industry.item.OrdnanceItem;
import com.mealuet.create_originium_industry.item.OriginiumDebugWandItem;
import com.mealuet.create_originium_industry.item.OriginiumProtectionItem;
import com.mealuet.create_originium_industry.item.RapierItem;
import com.mealuet.create_originium_industry.item.TidesplitterItem;
import com.mealuet.create_originium_industry.item.WatchlightItem;
import com.mealuet.create_originium_industry.item.WhalefallItem;
import com.tterrag.registrate.util.entry.ItemEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.BannerPatternItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;

import static com.mealuet.create_originium_industry.CreateOriginiumIndustry.REGISTRATE;

public final class COIItems {
    public static final ItemEntry<Item> ORIGINIUM_ALLOY_INGOT = material("originium_alloy_ingot");
    public static final ItemEntry<Item> ORIGINIUM = material("originium");
    public static final ItemEntry<Item> ORIGINIUM_SHARD = material("originium_shard");
    public static final ItemEntry<Item> PUREST_ORIGINIUM = material("purest_originium");
    public static final ItemEntry<Item> RAW_ORIGINIUM = material("raw_originium");
    public static final ItemEntry<Item> ORIGINIUM_DUST = material("originium_dust");

    public static final ItemEntry<Item> AEGIR_TRIM_FIN = relic("aegir_trim_fin");
    public static final ItemEntry<Item> IBERIAN_ECHO_REED = relic("iberian_echo_reed");
    public static final ItemEntry<Item> AEGIR_PRESSURE_SCUTE = relic("aegir_pressure_scute");
    public static final ItemEntry<Item> AEGIR_RESONANT_MARROW = relic("aegir_resonant_marrow");
    public static final ItemEntry<Item> IBERIAN_WINCH_SPRING = relic("iberian_winch_spring");
    public static final ItemEntry<Item> IBERIAN_EVERBURNING_WICK = relic("iberian_everburning_wick");

    public static final ItemEntry<OriginiumDebugWandItem> ORIGINIUM_DEBUG_WAND = REGISTRATE
            .item("originium_debug_wand", OriginiumDebugWandItem::new)
            .register();

    public static final ItemEntry<OriginiumProtectionItem> ORIGINIUM_RESPIRATOR = REGISTRATE
            .item("originium_respirator", p -> new OriginiumProtectionItem(p, EquipmentSlot.HEAD))
            .register();
    public static final ItemEntry<OriginiumProtectionItem> ORIGINIUM_FILTER_CANISTER = REGISTRATE
            .item("originium_filter_canister", p -> new OriginiumProtectionItem(p, EquipmentSlot.CHEST))
            .register();
    public static final ItemEntry<OriginiumProtectionItem> ORIGINIUM_SEALED_CANISTER = REGISTRATE
            .item("originium_sealed_canister", OriginiumProtectionItem::sealedCanister)
            .register();

    public static final ItemEntry<FlywheelSawItem> FLYWHEEL_SAW = REGISTRATE
            .item("originium_flywheel_saw", FlywheelSawItem::new)
            .register();
    public static final ItemEntry<ImpactDrillItem> IMPACT_DRILL = REGISTRATE
            .item("originium_impact_drill", ImpactDrillItem::new)
            .register();

    public static final ItemEntry<TidesplitterItem> TIDESPLITTER = REGISTRATE
            .item("aegir_tidesplitter", TidesplitterItem::new)
            .register();

    public static final ItemEntry<WatchlightItem> WATCHLIGHT = REGISTRATE
            .item("iberian_watchlight", WatchlightItem::new)
            .register();

    public static final ItemEntry<RapierItem> RAPIER = REGISTRATE
            .item("inquisition_rapier", RapierItem::new)
            .register();

    public static final ItemEntry<InquisitionLanternItem> LANTERN = REGISTRATE
            .item("inquisition_lantern", InquisitionLanternItem::new)
            .register();

    public static final ItemEntry<WhalefallItem> WHALEFALL = REGISTRATE
            .item("aegir_whalefall", WhalefallItem::new)
            .register();

    public static final ItemEntry<DaybreakItem> DAYBREAK = REGISTRATE
            .item("iberian_daybreak", DaybreakItem::new)
            .register();

    private COIItems() {}

    private static void pattern(String name) {
        TagKey<BannerPattern> tag = TagKey.create(Registries.BANNER_PATTERN,
                ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "pattern_item/" + name));
        REGISTRATE.item(name + "_banner_pattern", p -> new BannerPatternItem(tag, p.stacksTo(1).rarity(Rarity.UNCOMMON)))
                .register();
    }

    public static final Map<Armament, ItemEntry<ArmamentItem>> ARMS;
    public static final Map<Armament, ItemEntry<OrdnanceItem>> ORDNANCE;

    static {
        var arms = new EnumMap<Armament, ItemEntry<ArmamentItem>>(Armament.class);
        var guns = new EnumMap<Armament, ItemEntry<OrdnanceItem>>(Armament.class);
        for (var arm : Armament.values()) {
            if (arm.ranged()) guns.put(arm, REGISTRATE.item(arm.id, p -> new OrdnanceItem(p, arm)).register());
            else arms.put(arm, REGISTRATE.item(arm.id, p -> new ArmamentItem(p, arm)).register());
        }
        ARMS = Collections.unmodifiableMap(arms);
        ORDNANCE = Collections.unmodifiableMap(guns);
    }

    public static ItemEntry<? extends Item> armament(Armament arm) {
        return arm.ranged() ? ORDNANCE.get(arm) : ARMS.get(arm);
    }

    private static ItemEntry<Item> relic(String name) {
        return REGISTRATE.item(name, p -> new Item(p.rarity(Rarity.RARE))).register();
    }

    private static ItemEntry<Item> material(String name) {
        return REGISTRATE.item(name, Item::new).register();
    }

    private static <T extends Monster> void egg(DeferredHolder<EntityType<?>, EntityType<T>> type, int shell) {
        egg(type, shell, 0xE78E32);
    }

    private static <T extends Monster> void egg(DeferredHolder<EntityType<?>, EntityType<T>> type, int shell, int spots) {
        REGISTRATE.item(type.getId().getPath() + "_spawn_egg",
                p -> new DeferredSpawnEggItem(type, shell, spots, p)).register();
    }

    public static void register() {
        pattern("aegir_tide_dial");
        pattern("aegir_split_arch");
        pattern("iberian_last_light");
        pattern("iberian_salt_rose");
        pattern("aegir_oculus");
        pattern("iberian_vespers");
        pattern("iberian_high_span");
        pattern("aegir_sounding_whale");
        pattern("iberian_last_sail");
        pattern("aegir_impeller");
        pattern("iberian_corona");
        pattern("aegir_pole_star");
        egg(COIEntityTypes.TIDE_SKIMMER, 0x143C49, 0x58EBCD);
        egg(COIEntityTypes.BELL_WARDEN, 0x752A30, 0xE2AE58);
        egg(COIEntityTypes.BELL_MEDUSA, 0x173B57, 0xBCF8FF);
        egg(COIEntityTypes.RIVET_PINCER, 0x245B5A, 0xE49852);
        egg(COIEntityTypes.FOG_LANTERN, 0x492034, 0xFFCF6D);
        egg(COIEntityTypes.WINCH_HOUND, 0x343743, 0xB24334);
        egg(COIEntityTypes.INFECTED_ZOMBIE, 0x4E6953);
        egg(COIEntityTypes.INFECTED_SKELETON, 0xADA5A0);
        egg(COIEntityTypes.INFECTED_CREEPER, 0x78A343);
        egg(COIEntityTypes.INFECTED_SPIDER, 0x33252B);
        egg(COIEntityTypes.INFECTED_STRAY, 0x577681);
    }
}
