package com.mealuet.create_originium_industry.core.oridust.internal;

import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.DustLevel;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.index.COIAttachments;
import com.mealuet.create_originium_industry.network.CrystalGrowthPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Only ordinary host species can enter the growing state. A clean-air rescue is possible until completion. */
public final class MobCrystallization {
    public static final int DURATION = 240;
    private static final int CHECK_PERIOD = 200;

    private MobCrystallization() {}

    public static double chance(DustLevel risk, double base) {
        return switch (risk) {
            case HIGH -> base;
            case CRITICAL -> Math.min(1, 3 * base);
            default -> 0;
        };
    }

    public static void setClock(Monster mob, int ticks) {
        if (ticks == 0) mob.removeData(COIAttachments.CRYSTAL_GROWTH);
        else mob.setData(COIAttachments.CRYSTAL_GROWTH, Mth.clamp(ticks, -DURATION, DURATION));
    }

    public static float fraction(Monster mob, float partialTick) {
        int ticks = mob.getExistingData(COIAttachments.CRYSTAL_GROWTH).orElse(0);
        if (ticks == 0) return 0;
        return Mth.clamp((Math.abs(ticks) + (ticks > 0 ? partialTick : -2 * partialTick)) / DURATION, 0, 1);
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof Monster mob && event.getEntity() instanceof ServerPlayer observer) {
            mob.getExistingData(COIAttachments.CRYSTAL_GROWTH).ifPresent(ticks ->
                    PacketDistributor.sendToPlayer(observer, new CrystalGrowthPayload(mob, ticks)));
        }
    }

    @SubscribeEvent
    public static void tick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Monster mob) || !mob.isAlive()) return;
        boolean growing = mob.hasData(COIAttachments.CRYSTAL_GROWTH);
        // Stagger checks by entity ID so an entire group does not roll on the same tick.
        if (!growing && (mob.level().isClientSide() || (mob.tickCount + mob.getId()) % CHECK_PERIOD != 0)) return;
        int old = growing ? mob.getData(COIAttachments.CRYSTAL_GROWTH) : 0;
        if (!(mob.level() instanceof ServerLevel world)) {
            setClock(mob, old < 0 ? Math.min(0, old + 2) : old + 1);
            return;
        }
        var type = InfectedMobs.variant(mob.getType());
        if (type == null) {
            if (growing) setClock(mob, 0);
            return;
        }

        boolean forward = old >= 0;
        if (old == 0 || mob.tickCount % 10 == 0 || old >= DURATION - 1) {
            double odds = world.dimension() == Level.OVERWORLD
                    ? chance(DustLevel.fromDust(OriginiumDustManager.getDustAt(mob)),
                            COIConfig.INFECTED_CONVERSION_CHANCE.get()) : 0;
            if (old == 0 && (odds == 0 || mob.getRandom().nextDouble() >= odds)) return;
            forward = odds > 0;
        }

        int next = forward ? Math.abs(old) + 1 : Math.min(0, 2 - Math.abs(old));
        if (next >= DURATION) {
            if (mob instanceof Creeper creeper && (creeper.isIgnited() || creeper.getSwellDir() > 0
                    || creeper.getSwelling(1) > 0)) return;
            if (convert(world, mob, type)) return;
            next = 0;
        }
        if (next > 0 && next % 60 == 1) {
            world.sendParticles(ParticleTypes.WAX_ON, mob.getX(), mob.getY(.68), mob.getZ(),
                    5, mob.getBbWidth() * .38, .15, mob.getBbWidth() * .38, .02);
            mob.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, .32f, .72f + next / 320f);
        }
        setClock(mob, next);
        if (Integer.signum(next) != Integer.signum(old) || mob.tickCount % 60 == 0) {
            PacketDistributor.sendToPlayersTrackingEntity(mob, new CrystalGrowthPayload(mob, next));
        }
    }

    private static boolean convert(ServerLevel level, Monster host, EntityType<? extends Monster> type) {
        if (!EventHooks.canLivingConvert(host, type, ignored -> {})) return false;
        var converted = type.create(level);
        if (converted == null) return false;

        // Mob.convertTo spawns the replacement before its head yaw is set. That makes
        // every client see a spin, and a cancelled join would still discard the host.
        // Both types use the same vanilla class, so transfer the mob-specific data
        // (equipment, drop chances, charged creepers, babies) before the spawn packet.
        var state = new CompoundTag();
        host.addAdditionalSaveData(state);
        state.remove(LivingEntity.ATTRIBUTES_FIELD);
        state.remove("active_effects"); // Re-apply modifiers to the new base attributes below.
        converted.copyPosition(host);
        converted.readAdditionalSaveData(state);
        converted.setYHeadRot(host.getYHeadRot());
        converted.setYBodyRot(host.yBodyRot);
        converted.setDeltaMovement(host.getDeltaMovement());
        converted.setCustomName(host.getCustomName());
        converted.setCustomNameVisible(host.isCustomNameVisible());
        converted.setSilent(host.isSilent());
        converted.setInvulnerable(host.isInvulnerable());
        converted.setNoGravity(host.isNoGravity());
        converted.setGlowingTag(host.hasGlowingTag());
        converted.setRemainingFireTicks(host.getRemainingFireTicks());
        host.getTags().forEach(converted::addTag);
        for (var effect : host.getActiveEffects()) converted.addEffect(new MobEffectInstance(effect));
        converted.setHealth(host.getHealth() / host.getMaxHealth() * converted.getMaxHealth());
        if (!level.addFreshEntity(converted)) return false;

        converted.setTarget(host.getTarget());
        if (host.isPassenger()) {
            var mount = host.getVehicle();
            host.stopRiding();
            converted.startRiding(mount, true);
        }
        for (var rider : host.getPassengers()) rider.startRiding(converted, true);
        if (host.getTeam() != null) level.getScoreboard().addPlayerToTeam(converted.getStringUUID(), host.getTeam());
        host.discard();
        EventHooks.onLivingConvert(host, converted);
        converted.playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, .6f, .73f);
        level.sendParticles(ParticleTypes.WAX_ON, converted.getX(), converted.getY(.55), converted.getZ(),
                12, converted.getBbWidth() * .4, converted.getBbHeight() * .25, converted.getBbWidth() * .4, .025);
        return true;
    }
}
