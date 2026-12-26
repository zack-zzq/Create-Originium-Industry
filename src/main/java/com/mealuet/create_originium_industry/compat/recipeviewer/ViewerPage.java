package com.mealuet.create_originium_industry.compat.recipeviewer;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

/** Display-only pages. Inputs, actual products and optional equipment have distinct roles. */
public interface ViewerPage {
    ResourceLocation id();

    Component title();

    List<Component> notes();

    List<Stack> inputs();

    /** A datapack can include rules for recipes supplied by an absent optional mod. */
    default boolean isEmpty() {
        return inputs().isEmpty() && outputs().isEmpty();
    }

    default List<Stack> outputs() {
        return List.of();
    }

    default List<Stack> attachments() {
        return List.of();
    }

    sealed interface Stack permits ItemInput, FluidSlot, ItemOutput {}

    record ItemInput(Ingredient ingredient) implements Stack {}

    /** One slot cycles through alternatives, each with its required mB amount. */
    record FluidSlot(List<FluidStack> choices) implements Stack {
        public FluidSlot(FluidStack single) {
            this(List.of(single));
        }
    }

    record ItemOutput(ItemStack stack, float chance) implements Stack {}
}
