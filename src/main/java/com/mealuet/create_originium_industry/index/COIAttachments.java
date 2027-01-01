package com.mealuet.create_originium_industry.index;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.ReactorMount;
import com.mealuet.create_originium_industry.core.oridust.CrystalCoverage;
import com.mealuet.create_originium_industry.core.oridust.OriDustData;
import com.mealuet.create_originium_industry.core.oridust.PlayerExposureData;
import com.mealuet.create_originium_industry.core.oridust.internal.MobCrystallization;
import com.mealuet.create_originium_industry.item.ArtEcho;
import com.mealuet.create_originium_industry.item.RelicCast;
import com.mealuet.create_originium_industry.item.WatchlightLoading;
import com.mojang.serialization.Codec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.Optional;
import java.util.function.Supplier;

public class COIAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, CreateOriginiumIndustry.MODID);

    /**
     * Legacy chunk attachment ({@link OriDustData#SCHEMA_VERSION}). Kept so old
     * saves deserialize; {@link com.mealuet.create_originium_industry.core.oridust.Oridust#migrateLoadedChunk}
     * migrates values into {@link com.mealuet.create_originium_industry.core.oridust.OriDustSavedData} and zeros the attachment.
     * New dust writes do not use this store.
     */
    public static final Supplier<AttachmentType<OriDustData>> CHUNK_DUST_TYPE = ATTACHMENT_TYPES.register(
            "chunk_oridust_data",
            () -> AttachmentType.serializable(OriDustData::new).build()
    );

    /**
     * Per-player exposure/infection ({@link PlayerExposureData#SCHEMA_VERSION}).
     * {@code copyOnDeath} copies the attachment;
     * {@link com.mealuet.create_originium_industry.core.oridust.PlayerExposureData#applyDeathRetention}
     * then applies {@code deathExposureRetain} / {@code deathInfectionRetain}.
     */
    public static final Supplier<AttachmentType<PlayerExposureData>> PLAYER_EXPOSURE_TYPE = ATTACHMENT_TYPES.register(
            "player_exposure_data",
            () -> AttachmentType.serializable(PlayerExposureData::new).copyOnDeath().build()
    );

    /** Public appearance only, separate from private exposure and permanent infection. */
    public static final Supplier<AttachmentType<CrystalCoverage>> CRYSTAL_COVERAGE = ATTACHMENT_TYPES.register(
            "crystal_coverage", () -> AttachmentType.builder(() -> CrystalCoverage.CLEAR).build()
    );

    /** Signed growth ticks on a vanilla monster. Negative values mean the crystals are receding. */
    public static final Supplier<AttachmentType<Integer>> CRYSTAL_GROWTH = ATTACHMENT_TYPES.register(
            "crystal_growth", () -> AttachmentType.builder(() -> 0).serialize(
                    Codec.intRange(-MobCrystallization.DURATION, MobCrystallization.DURATION), value -> value != 0).build()
    );

    /** Relic casts last less than two seconds and must not survive logout or death. */
    public static final Supplier<AttachmentType<RelicCast>> RELIC_CAST = ATTACHMENT_TYPES.register(
            "relic_cast", () -> AttachmentType.builder(RelicCast::new).build()
    );

    /** Transient Lullaby timer for target suppression and movement. A wound ends both early. */
    public static final Supplier<AttachmentType<Long>> SLEEP_UNTIL = ATTACHMENT_TYPES.register(
            "sleep_until", () -> AttachmentType.builder(() -> 0L).build()
    );

    public static final Supplier<AttachmentType<ArtEcho>> ART_ECHO = ATTACHMENT_TYPES.register(
            "art_echo", () -> AttachmentType.builder(ArtEcho::new).build()
    );

    /** Server-only recovery and reload. Never serialize a reference to the player's current gun. */
    public static final Supplier<AttachmentType<WatchlightLoading>> WATCHLIGHT_LOADING = ATTACHMENT_TYPES.register(
            "watchlight_loading", () -> AttachmentType.builder(WatchlightLoading::new).build()
    );

    /** Runtime ownership only. Never serialize a reference from a Create tank to a core. */
    public static final Supplier<AttachmentType<ReactorMount>> REACTOR_MOUNT = ATTACHMENT_TYPES.register(
            "reactor_mount", () -> AttachmentType.builder(ReactorMount::new).build()
    );

    public static Optional<OriDustData> getChunkDustData(IAttachmentHolder holder) {
        if (holder == null) return Optional.empty();
        return Optional.of(holder.getExistingData(CHUNK_DUST_TYPE).orElseGet(() -> holder.getData(CHUNK_DUST_TYPE)));
    }

    public static PlayerExposureData getPlayerExposure(IAttachmentHolder holder) {
        return holder.getData(PLAYER_EXPOSURE_TYPE);
    }

    public static void register(IEventBus modEventBus) {
        ATTACHMENT_TYPES.register(modEventBus);
    }
}
