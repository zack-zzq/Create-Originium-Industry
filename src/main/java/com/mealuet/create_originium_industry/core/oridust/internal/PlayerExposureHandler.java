package com.mealuet.create_originium_industry.core.oridust.internal;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.advancement.COIAdvancements;
import com.mealuet.create_originium_industry.compat.WorldSpace;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.DustLevel;
import com.mealuet.create_originium_industry.core.oridust.InfectionStage;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.oridust.PlayerExposureData;
import com.mealuet.create_originium_industry.core.oridust.ProtectionHooks;
import com.mealuet.create_originium_industry.index.COIAttachments;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Per-tick handler for player originium exposure and infection.
 * <p>
 * <b>Exposure</b> (暴露值):
 * <ul>
 *   <li>Increases in dusty air above the threshold or on contact with a crystal cluster</li>
 *   <li>Gain rate: {@code (airborne + crystal contact) * gainMultiplier * protection}</li>
 *   <li>Decays naturally when both sources are absent</li>
 *   <li>Drives {@code ori_dust_sickness} effect amplifier</li>
 * </ul>
 * <p>
 * <b>Infection</b> (感染值):
 * <ul>
 *   <li>Increases slowly when exposure exceeds the infection threshold</li>
 *   <li>Does NOT decay naturally — permanent contamination</li>
 *   <li>At high levels, causes {@code ori_dust_sickness} even in clean areas
 *       (via {@code infectionSymptomRatio}) plus {@link InfectionStage} effects</li>
 * </ul>
 */
public class PlayerExposureHandler {

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer serverPlayer)) return;
        if (serverPlayer.level().isClientSide) return;

        int checkInterval = COIConfig.EFFECT_CHECK_INTERVAL.get();
        if (serverPlayer.tickCount % checkInterval != 0 || !serverPlayer.isAlive()) return;
        if (serverPlayer.isCreative() || serverPlayer.isSpectator()) {
            PlayerCrystallization.refresh(serverPlayer);
            return;
        }

        PlayerExposureData data = COIAttachments.getPlayerExposure(serverPlayer);
        int beforeExposure = data.getExposure();
        int beforeInfection = data.getInfection();
        ChunkPos chunkPos = WorldSpace.toDustChunk(serverPlayer);
        int dustLevel = OriginiumDustManager.getDust(serverPlayer.serverLevel(), chunkPos);
        double exposure = baseExposure(serverPlayer, dustLevel);

        // --- Update Exposure ---
        if (exposure > 0) {
            double gainMultiplier = COIConfig.EXPOSURE_GAIN_MULTIPLIER.get()
                    * ProtectionHooks.incomingExposureFactor(serverPlayer);
            int gain = positiveGain(exposure * gainMultiplier);
            if (gain > 0) {
                data.addExposure(gain);
                COIAdvancements.dustExposure(serverPlayer);
            }
            ProtectionHooks.wearProtectionInDust(serverPlayer);
        } else {
            int decayRate = COIConfig.EXPOSURE_DECAY_RATE.get();
            if (decayRate > 0 && data.getExposure() > 0) {
                data.addExposure(-decayRate);
            }
        }

        // --- Update Infection ---
        int infectionThreshold = COIConfig.INFECTION_THRESHOLD.get();
        if (data.getExposure() > infectionThreshold) {
            double infectionMultiplier = COIConfig.INFECTION_GAIN_MULTIPLIER.get()
                    * ProtectionHooks.incomingInfectionFactor(serverPlayer);
            int severity = switch (DustLevel.fromDust(dustLevel)) {
                case CRITICAL -> 3;
                case HIGH -> 2;
                default -> 1;
            };
            int infectionGain = positiveGain(severity * infectionMultiplier);
            if (infectionGain > 0) {
                data.addInfection(infectionGain);
            }
        }

        COIAdvancements.maybeInfectionStage(serverPlayer, beforeInfection, data.getInfection());

        PlayerCrystallization.refresh(serverPlayer);

        // --- Apply Effects ---
        int effectiveExposure = data.getExposure();

        if (data.getInfection() > 0) {
            int fromInfection = (int) (data.getInfection() * COIConfig.INFECTION_SYMPTOM_RATIO.get());
            effectiveExposure = Math.max(effectiveExposure, fromInfection);
        }

        int applyThreshold = COIConfig.EFFECT_APPLY_THRESHOLD.get();
        if (effectiveExposure >= applyThreshold && effectiveExposure > 0) {
            int maxAmp = COIConfig.MAX_EFFECT_AMPLIFIER.get();
            int perAmp = Math.max(1, COIConfig.EXPOSURE_PER_AMPLIFIER.get());
            int amplifier = Math.min(maxAmp, effectiveExposure / perAmp);

            if (amplifier >= 0) {
                serverPlayer.addEffect(new MobEffectInstance(
                        COIEffects.ORI_DUST_SICKNESS_EFFECT,
                        checkInterval + 5,
                        amplifier,
                        true, false, true
                ));
            }
        }

        InfectionStage.fromInfection(data.getInfection()).apply(serverPlayer, checkInterval + 5);

        if (data.getExposure() != beforeExposure || data.getInfection() != beforeInfection) {
            DustSyncTracker.markExposureDirty(serverPlayer);
        }

        if (COIConfig.ENABLE_DEBUG_LOGGING.get() && serverPlayer.tickCount % (checkInterval * 10) == 0) {
            CreateOriginiumIndustry.LOGGER.debug(
                    "[OriDust] Player {} — exposure: {}, infection: {}, chunk dust: {}",
                    serverPlayer.getName().getString(), data.getExposure(), data.getInfection(), dustLevel
            );
        }
    }

    /** Count crystal contact once per existing exposure check, including in cleaned-up chunks. */
    private static double baseExposure(ServerPlayer player, int dustLevel) {
        int excess = Math.max(0, dustLevel - COIConfig.DUST_EFFECT_THRESHOLD.get());
        double airborne = excess / (double) COIConfig.DUST_PER_EFFECT_LEVEL.get();
        int contact = COIConfig.CLUSTER_CONTACT_EXPOSURE.get();
        if (contact > 0 && !player.isCreative() && !player.isSpectator()
                && player.getInBlockState().is(COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.get())) {
            return airborne + contact;
        }
        return airborne;
    }

    /**
     * Converts a possibly-fractional gain into an int. Zero multiplier stays
     * zero; any positive remainder still applies at least 1.
     */
    public static int positiveGain(double raw) {
        if (raw <= 0.0) {
            return 0;
        }
        return Math.max(1, (int) raw);
    }
}
