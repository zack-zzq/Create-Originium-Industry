package com.mealuet.create_originium_industry.compat.recipeviewer;

import com.mealuet.create_originium_industry.compat.CreateProcessing;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared Create-recipe unpacking for JEI/EMI display records.
 * Lives outside {@code compat.jei} so GameTests can use it without JEI.
 */
public final class RecipeInputs {

    private RecipeInputs() {}

    static Recipe<?> find(RecipeManager recipes, ResourceLocation id) {
        return recipes == null ? null : recipes.byKey(id).map(RecipeHolder::value).orElse(null);
    }

    public static List<Ingredient> itemIngredients(Recipe<?> recipe) {
        if (recipe == null) {
            return List.of();
        }
        return List.copyOf(recipe.getIngredients());
    }

    public static List<FluidStack> fluidIngredients(Recipe<?> recipe) {
        List<FluidStack> fluids = new ArrayList<>();
        for (Object input : CreateProcessing.fluidInputs(recipe)) {
            List<FluidStack> matching = CreateProcessing.fluidChoices(input);
            if (!matching.isEmpty()) fluids.add(matching.getFirst().copy());
        }
        return List.copyOf(fluids);
    }

    public static List<ItemStack> itemResults(Recipe<?> recipe) {
        return List.copyOf(CreateProcessing.itemResults(recipe));
    }

    public static List<FluidStack> fluidResults(Recipe<?> recipe) {
        List<FluidStack> fluids = new ArrayList<>();
        for (FluidStack stack : CreateProcessing.fluidResults(recipe)) {
            if (stack != null && !stack.isEmpty()) {
                fluids.add(stack.copy());
            }
        }
        return List.copyOf(fluids);
    }
}
