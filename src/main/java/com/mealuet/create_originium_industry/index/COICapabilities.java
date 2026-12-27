package com.mealuet.create_originium_industry.index;

import net.minecraft.core.Direction;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * Machine intakes and the power core’s shared tank connection.
 */
public final class COICapabilities {

    private COICapabilities() {}

    public static void register(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, COIBlockEntityTypes.COOLING_CHAMBER.get(),
                (be, side) -> be.feeder());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, COIBlockEntityTypes.DUST_FILTER.get(),
                (be, side) -> be.feeder());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, COIBlockEntityTypes.POWER_CORE.get(),
                (be, side) -> be.feeder());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, COIBlockEntityTypes.CONDENSER.get(),
                (be, side) -> side == null || side == Direction.UP ? be : null);
        event.registerBlockEntity(
                Capabilities.FluidHandler.BLOCK,
                COIBlockEntityTypes.POWER_CORE.get(),
                (be, side) -> be.fluidHandler()
        );
    }
}
