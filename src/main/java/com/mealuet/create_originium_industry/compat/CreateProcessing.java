package com.mealuet.create_originium_industry.compat;

import com.simibubi.create.content.processing.recipe.HeatCondition;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

/**
 * Create changed ProcessingRecipe from one type parameter to two during 6.0.x.
 * The erased accessors stay compatible. Only the fluid ingredient element type changed.
 */
@SuppressWarnings("rawtypes")
public final class CreateProcessing {
    private CreateProcessing() {}

    public static ResourceLocation typeId(Recipe<?> recipe) {
        return recipe instanceof ProcessingRecipe ? BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType()) : null;
    }

    public static HeatCondition heat(Recipe<?> recipe) {
        return recipe instanceof ProcessingRecipe processing ? processing.getRequiredHeat() : HeatCondition.NONE;
    }

    public static List<?> fluidInputs(Recipe<?> recipe) {
        return recipe instanceof ProcessingRecipe processing ? processing.getFluidIngredients() : List.of();
    }

    /** Preserve each alternative and its required mB amount. Stacks belong to the recipe. */
    @SuppressWarnings("unchecked")
    public static List<FluidStack> fluidChoices(Object input) {
        try {
            if (input instanceof SizedFluidIngredient sized) return Arrays.asList(sized.getFluids());
            Method choices = LegacyFluid.CHOICES;
            if (choices != null && choices.getDeclaringClass().isInstance(input)) {
                return (List<FluidStack>) choices.invoke(input);
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // A custom ingredient may support testing but not enumeration.
        }
        return List.of();
    }

    // Only loaded on old Create. Resolve its public method once without linking
    // a class that has been removed from the newer jars.
    private static final class LegacyFluid {
        static final Method CHOICES = findChoices();

        private static Method findChoices() {
            try {
                return Class.forName("com.simibubi.create.foundation.fluid.FluidIngredient")
                        .getMethod("getMatchingFluidStacks");
            } catch (ReflectiveOperationException ignored) {
                return null;
            }
        }
    }

    // These result types are the same on both sides of the generic signature change.
    @SuppressWarnings("unchecked")
    public static List<ProcessingOutput> products(Recipe<?> recipe) {
        return recipe instanceof ProcessingRecipe processing ? processing.getRollableResults() : List.of();
    }

    @SuppressWarnings("unchecked")
    public static List<ItemStack> itemResults(Recipe<?> recipe) {
        return recipe instanceof ProcessingRecipe processing ? processing.getRollableResultsAsItemStacks() : List.of();
    }

    @SuppressWarnings("unchecked")
    public static List<FluidStack> fluidResults(Recipe<?> recipe) {
        return recipe instanceof ProcessingRecipe processing ? processing.getFluidResults() : List.of();
    }
}
