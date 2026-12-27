package com.mealuet.create_originium_industry.core.oridust.internal;

import com.mealuet.create_originium_industry.advancement.COIAdvancements;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.CrystalCoverage;
import com.mealuet.create_originium_industry.core.oridust.DustLevel;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.oridust.PlayerExposure;
import com.mealuet.create_originium_industry.core.oridust.ProtectionHooks;
import com.mealuet.create_originium_industry.index.COITags;
import com.mealuet.create_originium_industry.network.CrystalCoveragePayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class PlayerCrystallization {
    private PlayerCrystallization() {}

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void wound(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof Player victim) || victim.level().isClientSide()
                || victim.isCreative() || victim.isSpectator() || !victim.isAlive() || event.getNewDamage() <= 0) return;
        var data = PlayerExposure.of(victim);
        int previous = data.getInfection();
        boolean exposed = data.getExposure() > COIConfig.INFECTION_THRESHOLD.get();
        boolean airborne = DustLevel.fromDust(OriginiumDustManager.getDustAt(victim)).compareTo(DustLevel.HIGH) >= 0;
        if (!airborne && !exposed && previous == 0) return;

        // Only health actually lost counts. A single heavy hit can contribute at most five hearts.
        float damage = Math.min(10, event.getNewDamage());
        if (airborne) {
            int exposure = PlayerExposureHandler.positiveGain(damage * 5
                    * COIConfig.EXPOSURE_GAIN_MULTIPLIER.get() * ProtectionHooks.incomingExposureFactor(victim));
            if (exposure > 0) {
                PlayerExposure.addExposure(victim, exposure);
                if (victim instanceof ServerPlayer player) COIAdvancements.dustExposure(player);
            }
        }
        if (previous == 0 && data.getExposure() <= COIConfig.INFECTION_THRESHOLD.get()) return;
        int infection = PlayerExposureHandler.positiveGain(damage * 2
                * COIConfig.INFECTION_GAIN_MULTIPLIER.get() * ProtectionHooks.incomingInfectionFactor(victim));
        if (infection > 0) {
            PlayerExposure.addInfection(victim, infection);
            if (victim instanceof ServerPlayer player) {
                COIAdvancements.maybeInfectionStage(player, previous, data.getInfection());
            }
        }
    }

    @SubscribeEvent
    public static void arts(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide() || event.getAmount() <= 0
                || !(event.getSource().getEntity() instanceof Player caster)
                || event.getEntity() == caster || !event.getSource().is(COITags.DamageTypes.ARTS)) return;
        int bonus = PlayerExposure.getStage(caster).magicBonusPercent();
        if (bonus > 0) event.setAmount(event.getAmount() * (1 + bonus / 100f));
    }

    public static void refresh(ServerPlayer player) {
        publish(player, false);
    }

    private static void publish(ServerPlayer player, boolean initial) {
        if (!DustSyncTracker.canSendToPlayer(player)) return;
        int stage = PlayerExposure.getStage(player).ordinal();
        int previous = CrystalCoverage.of(player).stage();
        if (!initial && previous == stage) return;
        if (!initial && stage > previous && !player.isInvisible() && !player.isSpectator()) {
            player.serverLevel().sendParticles(ParticleTypes.WAX_ON, player.getX(),
                    player.getY(.34 + .12 * stage), player.getZ(), 5, .26, .16, .26, .01);
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, .24f, .76f + stage * .1f);
        }
        CrystalCoverage.show(player, stage, false);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new CrystalCoveragePayload(player.getUUID(), stage, !initial));
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer observer && event.getTarget() instanceof ServerPlayer target
                && DustSyncTracker.canSendToPlayer(observer)) {
            int stage = PlayerExposure.getStage(target).ordinal();
            if (stage > 0) PacketDistributor.sendToPlayer(observer,
                    new CrystalCoveragePayload(target.getUUID(), stage, false));
        }
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) publish(player, true);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) publish(player, true);
    }

    @SubscribeEvent
    public static void travel(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) publish(player, true);
    }
}
