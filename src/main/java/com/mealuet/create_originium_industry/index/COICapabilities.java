package com.mealuet.create_originium_industry.index;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * Cold is fed through an item handler. Power-core tanks accept pipes and buckets.
 */
public final class COICapabilities {

    private COICapabilities() {}

    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, COIBlockEntityTypes.COOLING_CHAMBER.get(),
                (be, side) -> be.feeder());
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                COIBlockEntityTypes.POWER_CORE.get(),
                (be, side) -> be.fluidHandler()
        );
    }
}
