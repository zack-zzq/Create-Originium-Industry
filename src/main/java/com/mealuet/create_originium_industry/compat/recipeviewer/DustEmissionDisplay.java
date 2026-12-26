package com.mealuet.create_originium_industry.compat.recipeviewer;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.List;

/** Dust enters the environment. Only Create's real products are output slots. */
public record DustEmissionDisplay(
        Kind kind, ResourceLocation id, int amount, Component title, List<Stack> inputs, List<Stack> outputs
) implements ViewerPage {
    public enum Kind { RECIPE, ITEM, ITEM_TAG }

    public static DustEmissionDisplay recipe(ResourceLocation id, int amount, RecipeManager manager) {
        RecipeInputs recipe = RecipeInputs.of(manager, id);
        return new DustEmissionDisplay(Kind.RECIPE, id, amount, recipe.title(), recipe.inputs(), recipe.outputs());
    }

    public static DustEmissionDisplay item(ResourceLocation id, int amount) {
        var item = BuiltInRegistries.ITEM.get(id);
        return new DustEmissionDisplay(Kind.ITEM, id, amount, RecipeInputs.label("item"),
                item == Items.AIR ? List.of() : List.of(new ItemInput(Ingredient.of(item))), List.of());
    }

    public static DustEmissionDisplay itemTag(ResourceLocation id, int amount) {
        Ingredient ingredient = Ingredient.of(TagKey.create(Registries.ITEM, id));
        return new DustEmissionDisplay(Kind.ITEM_TAG, id, amount, RecipeInputs.label("item_tag"),
                List.of(new ItemInput(ingredient)), List.of());
    }

    @Override
    public List<Component> notes() {
        String key = "jei.create_originium_industry.dust_emission.";
        return List.of(amount <= 0 ? Component.translatable(key + "none")
                : Component.translatable(key + "amount", amount));
    }
}
