package com.mealuet.create_originium_industry.compat.recipeviewer;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.simibubi.create.AllBlocks;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;
import java.util.Locale;

/** Equipment and fluids on the reactor pages are references for the operator. */
public record ReactorInfoDisplay(Kind kind, int fuelTicks, List<Stack> inputs) implements ViewerPage {
    public enum Kind { FUEL, COOLING, STRUCTURE }

    public static List<ReactorInfoDisplay> all(ViewerData data) {
        int tank = data.tankCapacity();
        Fluid coolant = COIFluids.ORIGINIUM_COOLANT.getSource();
        Fluid hotWater = COIFluids.HOT_WATER.getSource();
        return List.of(
                new ReactorInfoDisplay(Kind.FUEL, data.fuelTicks(), List.of(
                        item(COIItems.PUREST_ORIGINIUM.get()), item(COIBlocks.POWER_CORE.get()))),
                new ReactorInfoDisplay(Kind.COOLING, data.fuelTicks(), List.of(
                        new FluidSlot(new FluidStack(coolant, tank)),
                        new FluidSlot(new FluidStack(Fluids.WATER, tank)),
                        new FluidSlot(new FluidStack(hotWater, tank)))),
                new ReactorInfoDisplay(Kind.STRUCTURE, data.fuelTicks(), List.of(
                        item(AllBlocks.FLUID_TANK.get()), item(COIBlocks.POWER_CORE.get()),
                        item(AllBlocks.SHAFT.get()),
                        item(COIBlocks.COOLING_CHAMBER.get(), COIBlocks.SUPER_COOLING_CHAMBER.get()),
                        item(Items.SNOWBALL, Items.ICE, Items.PACKED_ICE, Items.BLUE_ICE),
                        new FluidSlot(new FluidStack(coolant, tank))))
        );
    }

    private static ItemInput item(ItemLike... item) {
        return new ItemInput(Ingredient.of(item));
    }

    @Override
    public ResourceLocation id() {
        return ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID,
                "reactor/" + kind.name().toLowerCase(Locale.ROOT));
    }

    @Override
    public Component title() {
        return Component.translatable(Util.makeDescriptionId("jei", id()));
    }

    @Override
    public List<Component> notes() {
        String key = Util.makeDescriptionId("jei", id()) + ".body";
        return List.of(kind == Kind.FUEL ? Component.translatable(key, fuelTicks) : Component.translatable(key));
    }
}
