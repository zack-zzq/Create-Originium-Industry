package com.mealuet.create_originium_industry.compat.recipeviewer;

import com.mealuet.create_originium_industry.core.purest.BasinProcessSpec;
import com.mealuet.create_originium_industry.core.reactor.CoolingKind;
import com.mealuet.create_originium_industry.index.COIBlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.ArrayList;
import java.util.List;

/** One slot per required attachment. Alternatives share a slot. */
public record BasinProcessDisplay(
        ResourceLocation id, BasinProcessSpec spec, Component title,
        List<Stack> inputs, List<Stack> outputs, List<Stack> attachments, List<Component> notes
) implements ViewerPage {
    private static final String KEY = "jei.create_originium_industry.basin_process.";

    public static BasinProcessDisplay of(ResourceLocation id, BasinProcessSpec spec, RecipeManager manager) {
        RecipeInputs recipe = RecipeInputs.of(manager, id);
        List<Component> notes = new ArrayList<>();
        List<Stack> attachments = new ArrayList<>();
        if (spec.requireSieve()) {
            attachments.add(new ItemInput(Ingredient.of(COIBlocks.DUST_SIEVE.get(), COIBlocks.ALLOY_SIEVE.get())));
            notes.add(Component.translatable(KEY + "require_sieve"));
        }
        if (spec.requireCoolingChamber()) {
            attachments.add(new ItemInput(Ingredient.of(COIBlocks.COOLING_CHAMBER.get(), COIBlocks.SUPER_COOLING_CHAMBER.get())));
            boolean supercooled = spec.cooling() == CoolingKind.SUPER;
            attachments.add(new ItemInput(supercooled ? Ingredient.of(Items.BLUE_ICE)
                    : Ingredient.of(Items.SNOWBALL, Items.ICE, Items.PACKED_ICE, Items.BLUE_ICE)));
            notes.add(Component.translatable(KEY + (supercooled ? "require_supercooling" : "require_cooling_chamber")));
        }
        if (spec.rejectHeat()) notes.add(Component.translatable(KEY + "reject_heat"));
        return new BasinProcessDisplay(id, spec, recipe.title(), recipe.inputs(), recipe.outputs(),
                List.copyOf(attachments), List.copyOf(notes));
    }
}
