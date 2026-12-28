package com.mealuet.create_originium_industry.entity;

import com.mealuet.create_originium_industry.block.AegirAirGrateBlock;
import com.mealuet.create_originium_industry.index.COISounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

/** The warning ring marks the edge of the pulse. Open air grates break the circuit. */
public final class BellMedusa extends AegirSentinel {
    public static final int WINDUP = 38, STRIKE = 9, RECOVERY = 58;
    private static final double RADIUS = 4;
    private static final DustParticleOptions CORONA = new DustParticleOptions(new Vector3f(.21f, .93f, 1), .8f);

    public BellMedusa(EntityType<? extends BellMedusa> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 18)
                .add(Attributes.MOVEMENT_SPEED, .5).add(Attributes.ATTACK_DAMAGE, 4)
                .add(Attributes.ARMOR, 1).add(Attributes.FOLLOW_RANGE, 12);
    }

    @Override
    protected void updateCombat(LivingEntity target) {
        var sea = (ServerLevel) level();
        switch (action()) {
            case IDLE -> {
                if (target == null) return;
                if (distanceToSqr(target) > 12.25 || !hasLineOfSight(target)) {
                    pursue(target);
                    return;
                }
                face(target.position().subtract(position()));
                setDeltaMovement(0, 0, 0);
                changeTo(Pose.WINDUP);
                playSound(COISounds.MEDUSA_CHARGE.get(), .87f, 1.17f);
                trace(sea, RADIUS);
            }
            case WINDUP -> {
                if (!isInWater() || target == null) {
                    changeTo(Pose.RECOVER);
                    return;
                }
                if (elapsed() >= WINDUP) {
                    changeTo(Pose.STRIKE);
                    playSound(COISounds.MEDUSA_PULSE.get(), .72f, 1.48f);
                    sea.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(.5), getZ(), 36, .6, .25, .6, .32);
                    for (LivingEntity victim : sea.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(RADIUS),
                            e -> e == target || e instanceof Player))
                        shock(victim);
                } else if (elapsed() % 6 == 0) {
                    trace(sea, RADIUS);
                }
            }
            case STRIKE -> {
                if (elapsed() >= STRIKE) changeTo(Pose.RECOVER);
                else if (elapsed() % 2 == 0) trace(sea, RADIUS * elapsed() / STRIKE);
            }
            case RECOVER -> {
                if (elapsed() >= RECOVERY) changeTo(Pose.IDLE);
            }
        }
    }

    private void shock(LivingEntity victim) {
        if (!canAttack(victim) || distanceToSqr(victim) > RADIUS * RADIUS || !hasLineOfSight(victim)) return;
        if (AegirAirGrateBlock.aboveGrate(level(), BlockPos.containing(victim.getEyePosition()))) return;
        if (doHurtTarget(victim)) {
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0), this);
            ((ServerLevel) level()).sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    victim.getX(), victim.getY(.5), victim.getZ(), 10, .23, .35, .23, .08);
        }
    }

    private void trace(ServerLevel level, double radius) {
        for (int i = 0; i < 18; ++i) {
            double angle = i * Math.PI / 9 + elapsed() * .04;
            level.sendParticles(CORONA, getX() + radius * Math.cos(angle), getY(.5), getZ() + radius * Math.sin(angle),
                    1, .025, .08, .025, 0);
        }
    }

    @Override protected SoundEvent getAmbientSound() { return COISounds.MEDUSA_BREATH.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return COISounds.MEDUSA_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return COISounds.MEDUSA_DEATH.get(); }
}
