package com.mealuet.create_originium_industry.index;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.CondenserBlockEntity;
import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.block.DustFilterBlockEntity;
import com.mealuet.create_originium_industry.block.DustMeterBlockEntity;
import com.mealuet.create_originium_industry.block.PowerCoreBlock;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.block.ProcessSieveBlockEntity;
import com.mealuet.create_originium_industry.block.WorkshopIndicator;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.NumericSingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.tterrag.registrate.util.entry.RegistryEntry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.function.Function;
import java.util.function.ToIntFunction;

/** Numeric sources for Create's existing Display Link. Only an installed link polls its machine. */
public final class COIDisplaySources {
    public static final RegistryEntry<DisplaySource, Reading> SPEED =
            core("reactor_rpm", core -> Math.round(core.outputSpeed()));
    public static final RegistryEntry<DisplaySource, Reading> FUEL =
            core("reactor_fuel", PowerCoreBlockEntity::fuelCount);
    public static final RegistryEntry<DisplaySource, Reading> RESERVE =
            register("reactor_reserve", be -> {
                if (be instanceof CondenserBlockEntity outlet) be = outlet.core();
                return be instanceof PowerCoreBlockEntity core ? core.fuelReserve() : null;
            });
    public static final RegistryEntry<DisplaySource, Reading> BURN =
            core("reactor_burn_seconds", PowerCoreBlockEntity::burnSeconds);
    public static final RegistryEntry<DisplaySource, Reading> ALARM =
            core("reactor_alarm", core -> core.shutdown()
                    || core.getBlockState().getValue(PowerCoreBlock.INDICATOR) == WorkshopIndicator.ALARM ? 1 : 0);
    public static final RegistryEntry<DisplaySource, Reading> COOLING =
            register("cooling_seconds", be -> be instanceof CoolingChamberBlockEntity cooler
                    ? cooler.getCurrentValue() : null);
    public static final RegistryEntry<DisplaySource, Reading> DUST =
            register("chunk_dust", be -> be instanceof DustMeterBlockEntity meter ? meter.syncedDust() : null);
    public static final RegistryEntry<DisplaySource, Reading> SIEVE =
            register("sieve_uses", be -> switch (be) {
                case DustFilterBlockEntity filter -> filter.sieveDurability();
                case ProcessSieveBlockEntity sieve -> sieve.durability();
                default -> null;
            });

    private COIDisplaySources() {}

    private static RegistryEntry<DisplaySource, Reading> core(String id, ToIntFunction<PowerCoreBlockEntity> read) {
        return register(id, be -> be instanceof PowerCoreBlockEntity core ? read.applyAsInt(core) : null);
    }

    private static RegistryEntry<DisplaySource, Reading> register(String id, Function<BlockEntity, Integer> read) {
        return CreateOriginiumIndustry.REGISTRATE.displaySource(id, () -> new Reading(read)).register();
    }

    public static final class Reading extends NumericSingleLineDisplaySource {
        private final Function<BlockEntity, Integer> read;

        private Reading(Function<BlockEntity, Integer> read) {
            this.read = read;
        }

        @Override
        protected MutableComponent provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
            var be = context.getSourceBlockEntity();
            if (be == null || be.isRemoved()) return EMPTY_LINE;
            var value = read.apply(be);
            return value == null ? EMPTY_LINE : Component.literal(Integer.toString(value));
        }

        @Override
        protected boolean allowsLabeling(DisplayLinkContext context) {
            return true;
        }

        @Override
        public int getPassiveRefreshTicks() {
            return 20;
        }
    }
}
