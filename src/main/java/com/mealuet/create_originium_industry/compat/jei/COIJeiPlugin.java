package com.mealuet.create_originium_industry.compat.jei;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.compat.recipeviewer.BasinProcessDisplay;
import com.mealuet.create_originium_industry.compat.recipeviewer.ClientViewerData;
import com.mealuet.create_originium_industry.compat.recipeviewer.DustEmissionDisplay;
import com.mealuet.create_originium_industry.compat.recipeviewer.ReactorInfoDisplay;
import com.mealuet.create_originium_industry.compat.recipeviewer.RecipeViewerEntries;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerCategory;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerInfo;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;

/**
 * JEI entrypoint. Loaded only when JEI is present ({@link JeiPlugin}); the main
 * mod never references this class so the game starts without JEI.
 */
@JeiPlugin
public final class COIJeiPlugin implements IModPlugin {

    public static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "jei_plugin");

    public static final RecipeType<BasinProcessDisplay> BASIN_PROCESS = RecipeType.create(
            CreateOriginiumIndustry.MODID, "basin_process", BasinProcessDisplay.class);
    public static final RecipeType<DustEmissionDisplay> DUST_EMISSION = RecipeType.create(
            CreateOriginiumIndustry.MODID, "dust_emission", DustEmissionDisplay.class);
    public static final RecipeType<ReactorInfoDisplay> REACTOR = RecipeType.create(
            CreateOriginiumIndustry.MODID, "reactor", ReactorInfoDisplay.class);

    public COIJeiPlugin() {}

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new ViewerRecipeCategory<>(guiHelper, BASIN_PROCESS, ViewerCategory.BASIN_PROCESS),
                new ViewerRecipeCategory<>(guiHelper, DUST_EMISSION, ViewerCategory.DUST_EMISSION),
                new ViewerRecipeCategory<>(guiHelper, REACTOR, ViewerCategory.REACTOR)
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        RecipeViewerEntries entries = new RecipeViewerEntries(clientRecipes(), ClientViewerData.get());
        registration.addRecipes(BASIN_PROCESS, entries.basinProcesses());
        registration.addRecipes(DUST_EMISSION, entries.dustEmissions());
        registration.addRecipes(REACTOR, entries.reactorInfo());

        for (ViewerInfo info : ViewerInfo.all()) {
            registration.addIngredientInfo(info.stack(), VanillaTypes.ITEM_STACK, info.text());
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        ViewerCategory.BASIN_PROCESS.workstations().forEach(s -> registration.addRecipeCatalyst(s, BASIN_PROCESS));
        ViewerCategory.DUST_EMISSION.workstations().forEach(s -> registration.addRecipeCatalyst(s, DUST_EMISSION));
        ViewerCategory.REACTOR.workstations().forEach(s -> registration.addRecipeCatalyst(s, REACTOR));
    }

    private static RecipeManager clientRecipes() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            return minecraft.level.getRecipeManager();
        }
        ClientPacketListener connection = minecraft.getConnection();
        return connection == null ? null : connection.getRecipeManager();
    }
}
