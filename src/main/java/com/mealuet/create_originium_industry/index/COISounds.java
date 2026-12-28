package com.mealuet.create_originium_industry.index;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.item.Armament;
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

import java.util.Arrays;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Positional industrial, equipment and sentry sounds. Keep the registry paths stable. */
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

    public static final DeferredHolder<SoundEvent, SoundEvent> DRILL_WORK = register("drill_work");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRILL_OVERDRIVE = register("drill_overdrive");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAW_WORK = register("saw_work");
    public static final DeferredHolder<SoundEvent, SoundEvent> SAW_OVERDRIVE = register("saw_overdrive");
    public static final DeferredHolder<SoundEvent, SoundEvent> PROBE_TICK = register("probe_tick");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUTCH_IN = register("clutch_in");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLUTCH_OUT = register("clutch_out");

    public static final DeferredHolder<SoundEvent, SoundEvent> TIDE_DRAW = register("tide_draw");
    public static final DeferredHolder<SoundEvent, SoundEvent> TIDE_SWING = register("tide_swing");
    public static final DeferredHolder<SoundEvent, SoundEvent> TIDE_IMPACT = register("tide_impact");

    public static final DeferredHolder<SoundEvent, SoundEvent> RAPIER_DRAW = register("rapier_draw");
    public static final DeferredHolder<SoundEvent, SoundEvent> RAPIER_THRUST = register("rapier_thrust");
    public static final DeferredHolder<SoundEvent, SoundEvent> RAPIER_STRIKE = register("rapier_strike");
    public static final DeferredHolder<SoundEvent, SoundEvent> RAPIER_MARK = register("rapier_mark");

    public static final DeferredHolder<SoundEvent, SoundEvent> LANTERN_CHAIN = register("lantern_chain");
    public static final DeferredHolder<SoundEvent, SoundEvent> LANTERN_REVEAL = register("lantern_reveal");

    public static final DeferredHolder<SoundEvent, SoundEvent> WATCHLIGHT_DRAW = register("watchlight_draw");
    public static final DeferredHolder<SoundEvent, SoundEvent> WATCHLIGHT_OPEN = register("watchlight_open");
    public static final DeferredHolder<SoundEvent, SoundEvent> WATCHLIGHT_EJECT = register("watchlight_eject");
    public static final DeferredHolder<SoundEvent, SoundEvent> WATCHLIGHT_EJECT_ONE = register("watchlight_eject_one");
    public static final DeferredHolder<SoundEvent, SoundEvent> WATCHLIGHT_SEAT = register("watchlight_seat");
    public static final DeferredHolder<SoundEvent, SoundEvent> WATCHLIGHT_CLOSE = register("watchlight_close");
    public static final DeferredHolder<SoundEvent, SoundEvent> WATCHLIGHT_FOCUS = register("watchlight_focus");
    public static final DeferredHolder<SoundEvent, SoundEvent> WATCHLIGHT_FIRE = register("watchlight_fire");
    public static final DeferredHolder<SoundEvent, SoundEvent> WATCHLIGHT_IMPACT = register("watchlight_impact");

    public static final DeferredHolder<SoundEvent, SoundEvent> ANCHOR_DRAW = register("anchor_draw");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANCHOR_SWING = register("anchor_swing");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANCHOR_LATCH = register("anchor_latch");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANCHOR_HAUL = register("anchor_haul");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANCHOR_PLUNGE = register("anchor_plunge");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANCHOR_SWEEP = register("anchor_sweep");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRISM_DRAW = register("prism_draw");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRISM_SWING = register("prism_swing");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRISM_LATCH = register("prism_latch");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRISM_RAY = register("prism_ray");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRISM_BEAM = register("prism_beam");
    public static final DeferredHolder<SoundEvent, SoundEvent> PRISM_VIGIL = register("prism_vigil");

    public static final DeferredHolder<SoundEvent, SoundEvent> SKIMMER_CHIRP = register("skimmer_chirp");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKIMMER_FOLD = register("skimmer_fold");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKIMMER_DIVE = register("skimmer_dive");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKIMMER_HIT = register("skimmer_hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKIMMER_FLOP = register("skimmer_flop");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKIMMER_HURT = register("skimmer_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SKIMMER_DEATH = register("skimmer_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARDEN_RATTLE = register("warden_rattle");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARDEN_SWING = register("warden_swing");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARDEN_IMPACT = register("warden_impact");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARDEN_STEP = register("warden_step");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARDEN_HURT = register("warden_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARDEN_DEATH = register("warden_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARDEN_STUN = register("warden_stun");
    public static final DeferredHolder<SoundEvent, SoundEvent> WARDEN_WAKE = register("warden_wake");
    public static final DeferredHolder<SoundEvent, SoundEvent> MEDUSA_BREATH = register("medusa_breath");
    public static final DeferredHolder<SoundEvent, SoundEvent> MEDUSA_CHARGE = register("medusa_charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> MEDUSA_PULSE = register("medusa_pulse");
    public static final DeferredHolder<SoundEvent, SoundEvent> MEDUSA_HURT = register("medusa_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> MEDUSA_DEATH = register("medusa_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> PINCER_TICK = register("pincer_tick");
    public static final DeferredHolder<SoundEvent, SoundEvent> PINCER_OPEN = register("pincer_open");
    public static final DeferredHolder<SoundEvent, SoundEvent> PINCER_SNAP = register("pincer_snap");
    public static final DeferredHolder<SoundEvent, SoundEvent> PINCER_GUARD = register("pincer_guard");
    public static final DeferredHolder<SoundEvent, SoundEvent> PINCER_HURT = register("pincer_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> PINCER_DEATH = register("pincer_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> LANTERN_TINKLE = register("lantern_tinkle");
    public static final DeferredHolder<SoundEvent, SoundEvent> LANTERN_FOCUS = register("lantern_focus");
    public static final DeferredHolder<SoundEvent, SoundEvent> LANTERN_FLARE = register("lantern_flare");
    public static final DeferredHolder<SoundEvent, SoundEvent> LANTERN_HURT = register("lantern_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> LANTERN_DEATH = register("lantern_death");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOUND_GROWL = register("hound_growl");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOUND_WIND = register("hound_wind");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOUND_LEAP = register("hound_leap");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOUND_BITE = register("hound_bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOUND_STEP = register("hound_step");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOUND_HURT = register("hound_hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOUND_DEATH = register("hound_death");

    private static final Map<String, DeferredHolder<SoundEvent, SoundEvent>> ARMS = Arrays.stream(Armament.values())
            .flatMap(arm -> arm.cues().stream()).collect(Collectors.toUnmodifiableMap(Function.identity(), COISounds::register));

    public static SoundEvent arm(String cue) {
        return ARMS.get(cue).get();
    }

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
