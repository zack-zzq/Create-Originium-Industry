package com.mealuet.create_originium_industry.index;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.item.WatchlightCylinder;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Unit;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class COIDataComponents {
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CreateOriginiumIndustry.MODID);

    /** Absent on newly crafted tools. The switch belongs to the stack, not the player. */
    public static final Supplier<DataComponentType<Unit>> OVERDRIVE = COMPONENTS.registerComponentType(
            "overdrive", builder -> builder.persistent(Unit.CODEC).networkSynchronized(StreamCodec.unit(Unit.INSTANCE)));

    public static final Supplier<DataComponentType<WatchlightCylinder>> WATCHLIGHT_CYLINDER =
            COMPONENTS.registerComponentType("watchlight_cylinder", builder -> builder
                    .persistent(WatchlightCylinder.CODEC).networkSynchronized(WatchlightCylinder.STREAM_CODEC));

    private COIDataComponents() {}

    public static void register(IEventBus bus) {
        COMPONENTS.register(bus);
    }
}
