package com.mealuet.create_originium_industry.core.oridust.internal;

import com.mealuet.create_originium_industry.advancement.COIAdvancements;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.DustLevel;
import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.oridust.PlayerExposure;
import com.mealuet.create_originium_industry.core.oridust.ProtectionHooks;
import com.mealuet.create_originium_industry.index.COIEntityTypes;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.index.COITags;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.joml.Vector3f;

import java.util.List;

public final class InfectedMobs {
    private static final DustParticleOptions AMBER = new DustParticleOptions(new Vector3f(1f, .56f, .13f), .72f);

    private InfectedMobs() {}

    // Build after registration and keep these exact entries. NaturalSpawner checks
    // that the chosen SpawnerData is still in the pool at each candidate position.
    private record Population(EntityType<?> host, EntityType<? extends Monster> infected,
                              SpawnerData rare, SpawnerData polluted) {
        static final List<Population> ALL = List.of(
                new Population(EntityType.ZOMBIE, COIEntityTypes.INFECTED_ZOMBIE.get()),
                new Population(EntityType.SKELETON, COIEntityTypes.INFECTED_SKELETON.get()),
                new Population(EntityType.STRAY, COIEntityTypes.INFECTED_STRAY.get()),
                new Population(EntityType.CREEPER, COIEntityTypes.INFECTED_CREEPER.get()),
                new Population(EntityType.SPIDER, COIEntityTypes.INFECTED_SPIDER.get()));

        Population(EntityType<?> host, EntityType<? extends Monster> infected) {
            this(host, infected, new SpawnerData(infected, 4, 1, 1), new SpawnerData(infected, 12, 1, 2));
        }

        boolean eligible(List<SpawnerData> pool) {
            boolean present = false;
            for (var entry : pool) {
                if (entry.type == rare.type) return false;
                if (entry.type == host) present = true;
            }
            return present;
        }
    }

    static EntityType<? extends Monster> variant(EntityType<?> host) {
        for (var population : Population.ALL) {
            if (population.host == host) return population.infected;
        }
        return null;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void spawns(LevelEvent.PotentialSpawns event) {
        if (event.getMobCategory() != MobCategory.MONSTER || !(event.getLevel() instanceof ServerLevel world)
                || world.dimension() != Level.OVERWORLD || !COIConfig.ENABLE_INFECTED_SPAWNS.get()) return;
        var pool = event.getSpawnerDataList();
        if (pool.isEmpty()) return;
        int dust = OriginiumDustManager.getDustAt(world, event.getPos());
        boolean polluted = DustLevel.fromDust(dust).compareTo(DustLevel.MEDIUM) >= 0;
        for (var population : Population.ALL) {
            if (population.eligible(pool)) {
                event.addSpawnerData(polluted ? population.polluted : population.rare);
            }
        }
    }

    private static boolean infected(Entity mob) {
        return mob instanceof Monster && mob.getType().is(COITags.EntityTypes.INFECTED);
    }

    @SubscribeEvent
    public static void regenerate(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Monster mob) || mob.tickCount % 100 != 0
                || !(mob.level() instanceof ServerLevel world) || !mob.isAlive() || mob.hurtTime > 0
                || mob.getHealth() >= mob.getMaxHealth() || !infected(mob)) return;
        float health = mob.getHealth();
        mob.heal(1);
        if (mob.getHealth() > health) {
            world.sendParticles(AMBER, mob.getX(), mob.getY(.7), mob.getZ(),
                    4, mob.getBbWidth() * .4, .15, mob.getBbWidth() * .4, .02);
        }
    }

    @SubscribeEvent
    public static void hit(LivingDamageEvent.Post event) {
        // The responsible entity also covers shots and explosions. Use the final
        // damage so parries, immunity frames and cancelled attacks stay safe.
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide()
                || player.isCreative() || player.isSpectator() || event.getNewDamage() <= 0
                || !infected(event.getSource().getEntity())) return;
        int gain = PlayerExposureHandler.positiveGain(COIConfig.INFECTED_HIT_EXPOSURE.get()
                * COIConfig.EXPOSURE_GAIN_MULTIPLIER.get() * ProtectionHooks.incomingExposureFactor(player));
        if (gain <= 0) return;
        PlayerExposure.addExposure(player, gain);
        if (player instanceof ServerPlayer serverPlayer) COIAdvancements.dustExposure(serverPlayer);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void killed(LivingDeathEvent event) {
        if (infected(event.getEntity())) scatter(event.getEntity());
    }

    @SubscribeEvent
    public static void detonate(ExplosionEvent.Detonate event) {
        // A creeper that completes its fuse is discarded without a death or loot event.
        if (event.getExplosion().getDirectSourceEntity() instanceof Creeper creeper && infected(creeper)) {
            scatter(creeper);
        }
    }

    private static void scatter(Entity mob) {
        int amount = COIConfig.INFECTED_DEATH_DUST.get();
        if (amount <= 0 || !(mob.level() instanceof ServerLevel world)) return;
        OriginiumDustManager.addDustAt(mob, amount, DustReason.INFECTED_DEATH);
        var flakes = new ItemParticleOption(ParticleTypes.ITEM, COIItems.ORIGINIUM_DUST.asStack());
        world.sendParticles(flakes, mob.getX(), mob.getY(.55), mob.getZ(),
                18, mob.getBbWidth() * .4, mob.getBbHeight() * .25, mob.getBbWidth() * .4, .035);
    }
}
