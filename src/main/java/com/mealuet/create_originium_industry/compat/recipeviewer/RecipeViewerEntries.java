package com.mealuet.create_originium_industry.compat.recipeviewer;

import com.mealuet.create_originium_industry.core.purest.BasinProcessSpec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Joins synced recipes with the extra data from the same server.
 * JEI/EMI plugins only format these records; they do not own the data.
 */
public record RecipeViewerEntries(RecipeManager recipes, ViewerData data) {

    public List<BasinProcessDisplay> basinProcesses() {
        List<BasinProcessDisplay> displays = new ArrayList<>();
        for (Map.Entry<ResourceLocation, BasinProcessSpec> entry : data.processes().entrySet()) {
            if (!entry.getValue().hasRequirements()) {
                continue;
            }
            displays.add(BasinProcessDisplay.of(entry.getKey(), entry.getValue(), recipes));
        }
        displays.removeIf(ViewerPage::isEmpty);
        displays.sort(Comparator.comparing(display -> display.id().toString()));
        return List.copyOf(displays);
    }

    public List<DustEmissionDisplay> dustEmissions() {
        List<DustEmissionDisplay> displays = new ArrayList<>();
        for (Map.Entry<ResourceLocation, Integer> entry : data.recipes().entrySet()) {
            displays.add(DustEmissionDisplay.recipe(entry.getKey(), entry.getValue(), recipes));
        }
        for (Map.Entry<ResourceLocation, Integer> entry : data.items().entrySet()) {
            displays.add(DustEmissionDisplay.item(entry.getKey(), entry.getValue()));
        }
        for (Map.Entry<ResourceLocation, Integer> entry : data.tags().entrySet()) {
            displays.add(DustEmissionDisplay.itemTag(entry.getKey(), entry.getValue()));
        }
        displays.removeIf(ViewerPage::isEmpty);
        displays.sort(Comparator
                .comparing((DustEmissionDisplay display) -> display.kind().name())
                .thenComparing(display -> display.id().toString()));
        return List.copyOf(displays);
    }

    public List<ReactorInfoDisplay> reactorInfo() {
        return ReactorInfoDisplay.all(data);
    }
}
