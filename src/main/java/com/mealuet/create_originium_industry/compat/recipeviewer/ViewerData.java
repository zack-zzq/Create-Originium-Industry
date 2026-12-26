package com.mealuet.create_originium_industry.compat.recipeviewer;

import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.DustEmissionIndex;
import com.mealuet.create_originium_industry.core.oridust.DustProductionHelper;
import com.mealuet.create_originium_industry.core.purest.BasinProcessIndex;
import com.mealuet.create_originium_industry.core.purest.BasinProcessSpec;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * The extra server-side metadata that vanilla recipe sync doesn't carry.
 * Item stacks, fluids and tags still come from the client's synced recipes.
 */
public record ViewerData(
        Map<ResourceLocation, BasinProcessSpec> processes,
        Map<ResourceLocation, Integer> recipes,
        Map<ResourceLocation, Integer> items,
        Map<ResourceLocation, Integer> tags,
        int fuelTicks,
        int tankCapacity
) {
    public ViewerData {
        processes = Map.copyOf(processes);
        recipes = Map.copyOf(recipes);
        items = Map.copyOf(items);
        tags = Map.copyOf(tags);
        if (fuelTicks <= 0 || tankCapacity <= 0) {
            throw new IllegalArgumentException("Invalid reactor parameters");
        }
    }

    /** Capture the effective amounts once. Never reapply the client's common config. */
    public static ViewerData fromServer() {
        boolean enabled = COIConfig.ENABLE_DUST_PRODUCTION.get();
        Map<ResourceLocation, Integer> recipes = new HashMap<>(DustEmissionIndex.recipeAmounts());
        recipes.replaceAll((id, amount) -> enabled ? DustProductionHelper.getDustForRecipe(id) : 0);
        return new ViewerData(BasinProcessIndex.entries(), recipes,
                amounts(DustEmissionIndex.itemAmounts(), enabled), amounts(DustEmissionIndex.itemTagAmounts(), enabled),
                COIConfig.reactorFuelTicksPerItem(), COIConfig.reactorTankCapacity());
    }

    private static Map<ResourceLocation, Integer> amounts(Map<ResourceLocation, Integer> amounts, boolean enabled) {
        if (enabled) return amounts;
        var disabled = new HashMap<>(amounts);
        disabled.replaceAll((id, amount) -> 0);
        return disabled;
    }

    public static ViewerData empty() {
        return new ViewerData(Map.of(), Map.of(), Map.of(), Map.of(),
                COIConfig.reactorFuelTicksPerItem(), COIConfig.reactorTankCapacity());
    }
}
