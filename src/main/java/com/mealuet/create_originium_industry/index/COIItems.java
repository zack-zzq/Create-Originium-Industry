package com.mealuet.create_originium_industry.index;

import com.mealuet.create_originium_industry.item.FlywheelSawItem;
import com.mealuet.create_originium_industry.item.ImpactDrillItem;
import com.mealuet.create_originium_industry.item.OriginiumDebugWandItem;
import com.mealuet.create_originium_industry.item.OriginiumProtectionItem;
import com.tterrag.registrate.util.entry.ItemEntry;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;

import static com.mealuet.create_originium_industry.CreateOriginiumIndustry.REGISTRATE;

public final class COIItems {
    public static final ItemEntry<Item> ORIGINIUM_ALLOY_INGOT = material("originium_alloy_ingot");
    public static final ItemEntry<Item> ORIGINIUM = material("originium");
    public static final ItemEntry<Item> ORIGINIUM_SHARD = material("originium_shard");
    public static final ItemEntry<Item> PUREST_ORIGINIUM = material("purest_originium");
    public static final ItemEntry<Item> RAW_ORIGINIUM = material("raw_originium");
    public static final ItemEntry<Item> ORIGINIUM_DUST = material("originium_dust");

    public static final ItemEntry<OriginiumDebugWandItem> ORIGINIUM_DEBUG_WAND = REGISTRATE
            .item("originium_debug_wand", OriginiumDebugWandItem::new)
            .model((ctx, prov) -> prov.handheld(ctx))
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

    private COIItems() {}

    private static ItemEntry<Item> material(String name) {
        return REGISTRATE.item(name, Item::new).register();
    }

    public static void register() {}
}
