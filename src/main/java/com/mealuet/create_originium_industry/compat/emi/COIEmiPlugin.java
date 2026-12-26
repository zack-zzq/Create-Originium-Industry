package com.mealuet.create_originium_industry.compat.emi;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.compat.recipeviewer.ClientViewerData;
import com.mealuet.create_originium_industry.compat.recipeviewer.RecipeViewerEntries;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerCategory;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerInfo;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerPage;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiInfoRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/** Discovered by EMI only. Neither JEI nor the common mod entrypoint loads this class. */
@EmiEntrypoint
public final class COIEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        var entries = new RecipeViewerEntries(registry.getRecipeManager(), ClientViewerData.get());
        registerPages(registry, ViewerCategory.BASIN_PROCESS, entries.basinProcesses());
        registerPages(registry, ViewerCategory.DUST_EMISSION, entries.dustEmissions());
        registerPages(registry, ViewerCategory.REACTOR, entries.reactorInfo());
        for (ViewerInfo info : ViewerInfo.all()) {
            var id = ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "/info/" + info.key());
            registry.addRecipe(new EmiInfoRecipe(List.of(EmiStack.of(info.stack())), List.of(info.text()), id));
        }
    }

    private static void registerPages(EmiRegistry registry, ViewerCategory section, List<? extends ViewerPage> pages) {
        var category = new EmiRecipeCategory(section.id(), EmiStack.of(section.icon())) {
            @Override
            public Component getName() {
                return section.title();
            }
        };
        registry.addCategory(category);
        section.workstations().forEach(stack -> registry.addWorkstation(category, EmiStack.of(stack)));
        for (ViewerPage page : pages) registry.addRecipe(new ViewerEmiRecipe(category, page));
    }
}
