package com.mealuet.create_originium_industry.compat.recipeviewer;

import com.mealuet.create_originium_industry.compat.CreateProcessing;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerPage.FluidSlot;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerPage.ItemInput;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerPage.ItemOutput;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerPage.Stack;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;

/** Extract the visible inputs and actual products once per synced Create recipe. */
record RecipeInputs(Component title, List<Stack> inputs, List<Stack> outputs) {
    static RecipeInputs of(RecipeManager manager, ResourceLocation id) {
        Recipe<?> recipe = manager == null ? null : manager.byKey(id).map(RecipeHolder::value).orElse(null);
        if (recipe == null) return new RecipeInputs(label("processing"), List.of(), List.of());

        List<Stack> inputs = new ArrayList<>();
        for (var ingredient : recipe.getIngredients()) {
            if (!ingredient.isEmpty()) inputs.add(new ItemInput(ingredient));
        }
        for (var input : CreateProcessing.fluidInputs(recipe)) {
            var choices = CreateProcessing.fluidChoices(input).stream()
                    .filter(stack -> !stack.isEmpty()).map(FluidStack::copy).toList();
            if (!choices.isEmpty()) inputs.add(new FluidSlot(choices));
        }

        List<Stack> outputs = new ArrayList<>();
        for (var output : CreateProcessing.products(recipe)) {
            if (!output.getStack().isEmpty()) outputs.add(new ItemOutput(output.getStack().copy(), output.getChance()));
        }
        for (var fluid : CreateProcessing.fluidResults(recipe)) {
            if (!fluid.isEmpty()) outputs.add(new FluidSlot(fluid.copy()));
        }
        return new RecipeInputs(processName(recipe), List.copyOf(inputs), List.copyOf(outputs));
    }

    private static Component processName(Recipe<?> recipe) {
        ResourceLocation type = CreateProcessing.typeId(recipe);
        if (type == null || !type.getNamespace().equals("create")) return label("processing");
        return switch (type.getPath()) {
            case "milling" -> label("milling");
            case "crushing" -> label("crushing");
            case "mixing" -> switch (CreateProcessing.heat(recipe)) {
                case SUPERHEATED -> label("superheated");
                case HEATED -> label("heated");
                default -> label("mixing");
            };
            default -> label("processing");
        };
    }

    static Component label(String key) {
        return Component.translatable("jei.create_originium_industry.process." + key);
    }
}
