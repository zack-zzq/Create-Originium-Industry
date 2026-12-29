package com.mealuet.create_originium_industry.ponder;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.item.Armament;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/** Captions are numbered from one. Lessons can share a stage without sharing a translation id. */
public record COIPonderKeys(String id, int captions, String schematic) {
    private COIPonderKeys(String id, int captions) {
        this(id, captions, id);
    }

    public static COIPonderKeys forge(Armament arm) {
        var stage = arm.id.startsWith("aegir_") ? WHALEFALL_FORGE : DAYBREAK_FORGE;
        return new COIPonderKeys(arm.id + "_forge", stage.captions, stage.schematic);
    }

    public static final COIPonderKeys DUST_GENERATION = new COIPonderKeys("dust_generation", 4);
    public static final COIPonderKeys DUST_FILTER = new COIPonderKeys("dust_filter", 5);
    public static final COIPonderKeys PUREST_SUPERCOOLING = new COIPonderKeys("purest_supercooling", 6);
    public static final COIPonderKeys POWER_CORE = new COIPonderKeys("power_core", 11);
    public static final COIPonderKeys ORIGINIUM_GEODE = new COIPonderKeys("originium_geode", 5);
    public static final COIPonderKeys CRYSTAL_CLUSTERS = new COIPonderKeys("crystal_clusters", 7);
    public static final COIPonderKeys CRYSTAL_FARMING = new COIPonderKeys("crystal_farming", 5);
    public static final COIPonderKeys CATALYST_SUPPLY = new COIPonderKeys("catalyst_supply", 6);
    public static final COIPonderKeys SIEVE_FEEDING = new COIPonderKeys("sieve_feeding", 6);
    public static final COIPonderKeys FUEL_SUPPLY = new COIPonderKeys("fuel_supply", 6);
    public static final COIPonderKeys FACTORY_RECOVERY = new COIPonderKeys("factory_recovery", 6);
    public static final COIPonderKeys SURPLUS_FUEL = new COIPonderKeys("surplus_fuel", 7);
    public static final COIPonderKeys WORKSHOP_RESTART = new COIPonderKeys("workshop_restart", 7);
    public static final COIPonderKeys POWERED_TOOLS = new COIPonderKeys("powered_tools", 5);
    public static final COIPonderKeys WHALEFALL_FORGE = new COIPonderKeys("whalefall_forge", 6);
    public static final COIPonderKeys DAYBREAK_FORGE = new COIPonderKeys("daybreak_forge", 6);
    private static final List<COIPonderKeys> BASE = List.of(
            DUST_GENERATION, DUST_FILTER, PUREST_SUPERCOOLING, POWER_CORE, ORIGINIUM_GEODE,
            CRYSTAL_CLUSTERS, CRYSTAL_FARMING, CATALYST_SUPPLY, SIEVE_FEEDING, FUEL_SUPPLY, FACTORY_RECOVERY,
            SURPLUS_FUEL, WORKSHOP_RESTART, POWERED_TOOLS, WHALEFALL_FORGE, DAYBREAK_FORGE);
    public static final List<COIPonderKeys> SCENES = Stream.concat(BASE.stream(),
            Stream.of(Armament.values()).map(COIPonderKeys::forge)).toList();

    public static final String TAG_ORIGINIUM_INDUSTRY = "originium_industry";
    private static final String PREFIX = CreateOriginiumIndustry.MODID + ".ponder.";
    public static final String TAG_TITLE = PREFIX + "tag." + TAG_ORIGINIUM_INDUSTRY;
    public static final String TAG_DESCRIPTION = TAG_TITLE + ".description";

    public String header() {
        return PREFIX + id + ".header";
    }

    public String caption(int step) {
        return PREFIX + id + ".text_" + step;
    }

    public List<String> keys() {
        List<String> keys = new ArrayList<>();
        keys.add(header());
        for (int i = 1; i <= captions; i++) keys.add(caption(i));
        return List.copyOf(keys);
    }

    public static String copy(String key) {
        return Component.translatable(key).getString();
    }
}
