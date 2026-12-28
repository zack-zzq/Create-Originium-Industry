package com.mealuet.create_originium_industry.index;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.entity.BellWarden;
import com.mealuet.create_originium_industry.entity.TideSkimmer;
import com.mealuet.create_originium_industry.entity.BellMedusa;
import com.mealuet.create_originium_industry.entity.RivetPincer;
import com.mealuet.create_originium_industry.entity.FogLantern;
import com.mealuet.create_originium_industry.entity.WinchHound;
import com.mealuet.create_originium_industry.entity.WatchlightBolt;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Independent types keep the host AI, equipment, hit boxes and save format. */
public final class COIEntityTypes {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(
            BuiltInRegistries.ENTITY_TYPE, CreateOriginiumIndustry.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<Zombie>> INFECTED_ZOMBIE =
            register("zombie", EntityType.Builder.<Zombie>of(Zombie::new, MobCategory.MONSTER)
                    .sized(.6f, 1.95f).eyeHeight(1.74f).passengerAttachments(2.0125f).ridingOffset(-.7f));
    public static final DeferredHolder<EntityType<?>, EntityType<Skeleton>> INFECTED_SKELETON =
            register("skeleton", archer(Skeleton::new));
    public static final DeferredHolder<EntityType<?>, EntityType<Stray>> INFECTED_STRAY =
            register("stray", COIEntityTypes.<Stray>archer(Stray::new).immuneTo(Blocks.POWDER_SNOW));
    public static final DeferredHolder<EntityType<?>, EntityType<Creeper>> INFECTED_CREEPER =
            register("creeper", EntityType.Builder.of(Creeper::new, MobCategory.MONSTER).sized(.6f, 1.7f));
    public static final DeferredHolder<EntityType<?>, EntityType<Spider>> INFECTED_SPIDER =
            register("spider", EntityType.Builder.of(Spider::new, MobCategory.MONSTER)
                    .sized(1.4f, .9f).eyeHeight(.65f).passengerAttachments(.765f));

    public static final DeferredHolder<EntityType<?>, EntityType<TideSkimmer>> TIDE_SKIMMER =
            TYPES.register("aegir_tide_skimmer", id -> EntityType.Builder.of(TideSkimmer::new, MobCategory.MONSTER)
                    .sized(1.36f, .72f).eyeHeight(.43f).clientTrackingRange(8).updateInterval(2).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<BellWarden>> BELL_WARDEN =
            TYPES.register("iberian_bell_warden", id -> EntityType.Builder.of(BellWarden::new, MobCategory.MONSTER)
                    .sized(.9f, 2.35f).eyeHeight(1.93f).clientTrackingRange(8).build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<BellMedusa>> BELL_MEDUSA =
            TYPES.register("aegir_bell_medusa", id -> EntityType.Builder.of(BellMedusa::new, MobCategory.MONSTER)
                    .sized(1.1f, 1.28f).eyeHeight(0.87f).clientTrackingRange(8).updateInterval(2).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<RivetPincer>> RIVET_PINCER =
            TYPES.register("aegir_rivet_pincer", id -> EntityType.Builder.of(RivetPincer::new, MobCategory.MONSTER)
                    .sized(1.56f, 1.04f).eyeHeight(0.73f).clientTrackingRange(8).updateInterval(2).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<FogLantern>> FOG_LANTERN =
            TYPES.register("iberian_fog_lantern", id -> EntityType.Builder.of(FogLantern::new, MobCategory.MONSTER)
                    .sized(0.77f, 2.15f).eyeHeight(1.85f).clientTrackingRange(8).updateInterval(2).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<WinchHound>> WINCH_HOUND =
            TYPES.register("iberian_winch_hound", id -> EntityType.Builder.of(WinchHound::new, MobCategory.MONSTER)
                    .sized(0.92f, 1.04f).eyeHeight(0.8f).clientTrackingRange(8).updateInterval(2).build(id.toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<WatchlightBolt>> WATCHLIGHT_BOLT =
            TYPES.register("watchlight_bolt", id -> EntityType.Builder.<WatchlightBolt>of(WatchlightBolt::new, MobCategory.MISC)
                    .sized(.21f, .21f).clientTrackingRange(7).updateInterval(1).noSave().build(id.toString()));

    private COIEntityTypes() {}

    private static <T extends AbstractSkeleton> EntityType.Builder<T> archer(EntityType.EntityFactory<T> factory) {
        return EntityType.Builder.of(factory, MobCategory.MONSTER)
                .sized(.6f, 1.99f).eyeHeight(1.74f).ridingOffset(-.7f);
    }

    private static <T extends Monster> DeferredHolder<EntityType<?>, EntityType<T>> register(
            String host, EntityType.Builder<T> builder) {
        return TYPES.register("originium_infected_" + host, id -> builder.clientTrackingRange(8).build(id.toString()));
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        bus.addListener(COIEntityTypes::attributes);
        bus.addListener(COIEntityTypes::placements);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(TIDE_SKIMMER.get(), TideSkimmer.attributes().build());
        event.put(BELL_WARDEN.get(), BellWarden.attributes().build());
        event.put(BELL_MEDUSA.get(), BellMedusa.attributes().build());
        event.put(RIVET_PINCER.get(), RivetPincer.attributes().build());
        event.put(FOG_LANTERN.get(), FogLantern.attributes().build());
        event.put(WINCH_HOUND.get(), WinchHound.attributes().build());
        event.put(INFECTED_ZOMBIE.get(), Zombie.createAttributes().add(Attributes.MAX_HEALTH, 28).build());
        event.put(INFECTED_SKELETON.get(), AbstractSkeleton.createAttributes().add(Attributes.MAX_HEALTH, 26).build());
        event.put(INFECTED_STRAY.get(), AbstractSkeleton.createAttributes().add(Attributes.MAX_HEALTH, 26).build());
        event.put(INFECTED_CREEPER.get(), Creeper.createAttributes().add(Attributes.MAX_HEALTH, 26).build());
        event.put(INFECTED_SPIDER.get(), Spider.createAttributes().add(Attributes.MAX_HEALTH, 22).build());
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        onGround(event, INFECTED_ZOMBIE.get(), Monster::checkMonsterSpawnRules);
        onGround(event, INFECTED_SKELETON.get(), Monster::checkMonsterSpawnRules);
        onGround(event, INFECTED_CREEPER.get(), Monster::checkMonsterSpawnRules);
        onGround(event, INFECTED_SPIDER.get(), Monster::checkMonsterSpawnRules);
        onGround(event, INFECTED_STRAY.get(), Stray::checkStraySpawnRules);
    }

    private static <T extends Monster> void onGround(RegisterSpawnPlacementsEvent event, EntityType<T> type,
                                                     SpawnPlacements.SpawnPredicate<T> check) {
        event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                check, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
