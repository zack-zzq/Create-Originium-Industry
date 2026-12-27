package com.mealuet.create_originium_industry.index;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.core.reactor.CoolingKind;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.WeakHashMap;

/**
 * Industrial SFX. Additive registry ids — do not rename.
 * <p>
 * Placeholders are low metal / steam / grit. Do not replace with magic or
 * high-frequency crystal stings.
 */
public final class COISounds {

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(BuiltInRegistries.SOUND_EVENT, CreateOriginiumIndustry.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> FILTER_WORK =
            register("filter_work");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIGH_DUST =
            register("high_dust");
    public static final DeferredHolder<SoundEvent, SoundEvent> REACTOR_STEADY =
            register("reactor_steady");
    public static final DeferredHolder<SoundEvent, SoundEvent> REACTOR_ALARM =
            register("reactor_alarm");

    public static final DeferredHolder<SoundEvent, SoundEvent> COOLER_SNOW = register("cooler_snow");
    public static final DeferredHolder<SoundEvent, SoundEvent> COOLER_FROST = register("cooler_frost");

    // Random display ticks only run near the listener. A bank of coolers shares one breath.
    private static final WeakHashMap<Level, Long> NEXT_BREATH = new WeakHashMap<>();

    private COISounds() {}

    public static void coolerBreath(Level level, BlockPos pos, CoolingKind stage, RandomSource random) {
        if (!level.isClientSide || stage == CoolingKind.IDLE) return;
        float gain = COIClientOptions.machineSoundVolume();
        long now = level.getGameTime();
        if (gain <= 0 || now < NEXT_BREATH.getOrDefault(level, 0L) || random.nextInt(3) != 0) return;
        boolean blue = stage == CoolingKind.SUPER;
        NEXT_BREATH.put(level, now + COIClientOptions.soundPeriod((blue ? 51 : 60) + random.nextInt(24)));
        level.playLocalSound(pos, blue ? COOLER_FROST.get() : COOLER_SNOW.get(), SoundSource.BLOCKS,
                gain * (blue ? .42f : .34f), .91f + random.nextFloat() * .18f, false);
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, path);
        return SOUND_EVENTS.register(path, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
    }

    /**
     * One-shot filter/sieve capture cue. Safe on dedicated servers.
     * Clients also loop {@link #FILTER_WORK} on a spinning kinetic filter.
     */
    public static void playFilterWork(Level level, BlockPos pos) {
        if (level == null || pos == null) {
            return;
        }
        level.playSound(null, pos, FILTER_WORK.get(), SoundSource.BLOCKS, 0.45f, 0.85f + level.random.nextFloat() * 0.2f);
    }
}
