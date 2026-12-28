package com.mealuet.create_originium_industry.entity;

import com.mealuet.create_originium_industry.index.COISounds;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A signal keeper designates a spot once. A flare never follows the victim or lights blocks on fire. */
public final class FogLantern extends IberianSentinel {
    public static final int WINDUP = 36, STRIKE = 12, RECOVERY = 52;
    private static final double RADIUS = 1.45;
    private static final DustParticleOptions LIGHT = new DustParticleOptions(new Vector3f(1, .61f, .22f), 1);
    private Vec3 mark = Vec3.ZERO;

    public FogLantern(EntityType<? extends FogLantern> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 22).add(Attributes.ARMOR, 2)
                .add(Attributes.MOVEMENT_SPEED, .22).add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.FOLLOW_RANGE, 15);
    }

    @Override
    protected void fight(ServerLevel level, LivingEntity target) {
        switch (action()) {
            case IDLE -> {
                if (target == null) return;
                if (distanceToSqr(target) > 100 || !hasLineOfSight(target)) {
                    pursue(target);
                    return;
                }
                mark = target.position();
                face(mark.subtract(position()));
                changeTo(Pose.WINDUP);
                playSound(COISounds.LANTERN_FOCUS.get(), .83f, 1.15f);
                illuminate(level);
            }
            case WINDUP -> {
                face(mark.subtract(position()));
                if (elapsed() % 5 == 0) illuminate(level);
                if (elapsed() >= WINDUP) {
                    changeTo(Pose.STRIKE);
                    playSound(COISounds.LANTERN_FLARE.get(), .8f, 1.35f);
                    level.sendParticles(ParticleTypes.FLAME, mark.x, mark.y + .2, mark.z, 24, .46, .12, .46, .08);
                    if (target == null || distanceToSqr(target) > 144 || !hasLineOfSight(target)
                            || Math.abs(mark.y - target.getY()) > 1.5
                            || mark.subtract(target.position()).horizontalDistanceSqr() > RADIUS * RADIUS) return;
                    if (target.hurt(damageSources().indirectMagic(this, this), (float) getAttributeValue(Attributes.ATTACK_DAMAGE))) {
                        target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0), this);
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 32, 0), this);
                    }
                }
            }
            case STRIKE -> {
                double height = elapsed() * .18;
                level.sendParticles(ParticleTypes.END_ROD, mark.x, mark.y + height, mark.z, 4, .21, .1, .21, .035);
                if (elapsed() >= STRIKE) changeTo(Pose.RECOVER);
            }
            case RECOVER -> {
                if (elapsed() >= RECOVERY) changeTo(Pose.IDLE);
            }
        }
    }

    private void illuminate(ServerLevel level) {
        for (int i = 0; i < 16; ++i) {
            double a = i * Math.PI / 8 + elapsed() * .05;
            level.sendParticles(LIGHT, mark.x + RADIUS * Math.cos(a), mark.y + .08, mark.z + RADIUS * Math.sin(a),
                    1, .025, .035, .025, 0);
        }
        Vec3 from = getEyePosition().add(0, -.35, 0);
        for (int i = 1; i <= 8; ++i) {
            Vec3 p = from.lerp(mark.add(0, .2, 0), i / 9d);
            level.sendParticles(ParticleTypes.WAX_ON, p.x, p.y, p.z, 1, 0, 0, 0, 0);
        }
    }

    @Override protected SoundEvent getAmbientSound() { return COISounds.LANTERN_TINKLE.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return COISounds.LANTERN_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return COISounds.LANTERN_DEATH.get(); }
}
