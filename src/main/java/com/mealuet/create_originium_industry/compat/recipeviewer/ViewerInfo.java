package com.mealuet.create_originium_industry.compat.recipeviewer;

import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.simibubi.create.AllBlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Item descriptions registered in the viewers' built-in information categories. */
public record ViewerInfo(ItemStack stack, String key) {
    public Component text() {
        return Component.translatable("jei.create_originium_industry.info." + key);
    }

    public static List<ViewerInfo> all() {
        return List.of(
                new ViewerInfo(AllBlocks.DISPLAY_LINK.asStack(), "display_link"),
                new ViewerInfo(AllBlocks.THRESHOLD_SWITCH.asStack(), "cooling_switch"),
                new ViewerInfo(COIBlocks.CONDENSER.asStack(), "condenser"),
                new ViewerInfo(COIBlocks.POWER_CORE.asStack(), "power_core"),
                new ViewerInfo(COIItems.PUREST_ORIGINIUM.asStack(), "purest_originium"),
                new ViewerInfo(new ItemStack(COIFluids.ORIGINIUM_COOLANT.get().getBucket()), "originium_coolant"),
                new ViewerInfo(COIBlocks.DUST_FILTER.asStack(), "dust_filter"),
                new ViewerInfo(COIBlocks.DUST_SIEVE.asStack(), "dust_sieve"),
                new ViewerInfo(COIBlocks.ALLOY_SIEVE.asStack(), "dust_sieve"),
                new ViewerInfo(COIItems.ORIGINIUM_DUST.asStack(), "originium_dust"),
                new ViewerInfo(COIBlocks.CONTAMINATED_GRASS.asStack(), "originium_contaminated_grass_block"),
                new ViewerInfo(COIBlocks.BUDDING_ORIGINIUM.asStack(), "budding_originium"),
                new ViewerInfo(COIBlocks.CRYSTAL_BED.asStack(), "originium_crystal_bed"),
                new ViewerInfo(COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.asStack(), "originium_crystal_cluster")
        );
    }
}
