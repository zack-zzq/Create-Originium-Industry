package com.mealuet.create_originium_industry.compat.recipeviewer;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.mealuet.create_originium_industry.index.COIItems;
import com.simibubi.create.AllBlocks;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.Locale;

/** Stable category identifiers and shortcuts shared by the optional viewers. */
public enum ViewerCategory {
    BASIN_PROCESS,
    DUST_EMISSION,
    REACTOR;

    public ResourceLocation id() {
        return ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, name().toLowerCase(Locale.ROOT));
    }

    public Component title() {
        return Component.translatable(Util.makeDescriptionId("jei", id()));
    }

    public ItemStack icon() {
        return switch (this) {
            case BASIN_PROCESS -> COIBlocks.DUST_SIEVE.asStack();
            case DUST_EMISSION -> COIItems.ORIGINIUM_DUST.asStack();
            case REACTOR -> COIBlocks.POWER_CORE.asStack();
        };
    }

    public List<ItemStack> workstations() {
        return switch (this) {
            case BASIN_PROCESS -> List.of(AllBlocks.BASIN.asStack(), AllBlocks.MECHANICAL_MIXER.asStack(),
                    COIBlocks.DUST_SIEVE.asStack(), COIBlocks.ALLOY_SIEVE.asStack(),
                    COIBlocks.COOLING_CHAMBER.asStack(), COIBlocks.SUPER_COOLING_CHAMBER.asStack());
            case DUST_EMISSION -> List.of(COIItems.ORIGINIUM_DUST.asStack(), AllBlocks.MILLSTONE.asStack(),
                    AllBlocks.CRUSHING_WHEEL.asStack(), AllBlocks.MECHANICAL_MIXER.asStack(),
                    COIBlocks.DUST_FILTER.asStack());
            case REACTOR -> List.of(COIBlocks.POWER_CORE.asStack(), COIItems.PUREST_ORIGINIUM.asStack(),
                    COIBlocks.COOLING_CHAMBER.asStack(), COIBlocks.SUPER_COOLING_CHAMBER.asStack(),
                    AllBlocks.FLUID_TANK.asStack(), AllBlocks.SHAFT.asStack(), new ItemStack(COIFluids.ORIGINIUM_COOLANT.get().getBucket()));
        };
    }
}
