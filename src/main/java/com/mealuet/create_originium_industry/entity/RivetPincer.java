package com.mealuet.create_originium_industry.entity;

import com.mealuet.create_originium_industry.index.COISounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Frontal armour opens when the pincers separate. The claws snap at a fixed bearing. */
public final class RivetPincer extends AegirSentinel {
    public static final int WINDUP = 26, STRIKE = 8, RECOVERY = 44;
    private Vec3 heading = Vec3.ZERO;

    public RivetPincer(EntityType<? extends RivetPincer> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 32)
                .add(Attributes.MOVEMENT_SPEED, .61).add(Attributes.ATTACK_DAMAGE, 7)
                .add(Attributes.ARMOR, 5).add(Attributes.KNOCKBACK_RESISTANCE, .55).add(Attributes.FOLLOW_RANGE, 14);
    }

    @Override
    protected float getDamageAfterArmorAbsorb(DamageSource source, float damage) {
        Vec3 origin = source.getSourcePosition();
        if (origin != null && action() == Pose.IDLE && !source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            Vec3 front = Vec3.directionFromRotation(0, yBodyRot);
            if (origin.subtract(position()).normalize().dot(front) > .5) {
                damage *= .5f;
                playSound(COISounds.PINCER_GUARD.get(), .72f, 1);
            }
        }
        return super.getDamageAfterArmorAbsorb(source, damage);
    }

    @Override
    protected void updateCombat(LivingEntity target) {
        switch (action()) {
            case IDLE -> {
                if (target == null) return;
                if (distanceToSqr(target) > 6.25 || !hasLineOfSight(target)) {
                    pursue(target);
                    return;
                }
                Vec3 toward = target.position().subtract(position()).multiply(1, 0, 1);
                heading = toward.lengthSqr() < .01 ? Vec3.directionFromRotation(0, yBodyRot) : toward.normalize();
                face(heading);
                changeTo(Pose.WINDUP);
                playSound(COISounds.PINCER_OPEN.get(), .93f, .84f);
            }
            case WINDUP -> {
                face(heading);
                setDeltaMovement(getDeltaMovement().scale(.35));
                if (target == null || !isInWater()) {
                    changeTo(Pose.RECOVER);
                    return;
                }
                if (elapsed() % 4 == 0) warn();
                if (elapsed() >= WINDUP) {
                    changeTo(Pose.STRIKE);
                    playSound(COISounds.PINCER_SNAP.get(), 1, .72f);
                    Vec3 delta = target.getBoundingBox().getCenter().subtract(getBoundingBox().getCenter());
                    double reach = delta.dot(heading);
                    if (reach < -.2 || reach > 2.85 || Math.abs(delta.y) > 1.15
                            || Math.abs(heading.cross(delta).y) > 1.08 || !hasLineOfSight(target)) return;
                    if (doHurtTarget(target)) target.knockback(.62, -heading.x, -heading.z);
                }
            }
            case STRIKE -> {
                if (elapsed() >= STRIKE) changeTo(Pose.RECOVER);
            }
            case RECOVER -> {
                if (elapsed() >= RECOVERY) changeTo(Pose.IDLE);
            }
        }
    }

    private void warn() {
        for (int side = -1; side <= 1; side += 2) {
            Vec3 p = getBoundingBox().getCenter().add(heading.scale(1.65))
                    .add(-heading.z * side, 0, heading.x * side);
            ((ServerLevel) level()).sendParticles(ParticleTypes.BUBBLE, p.x, p.y, p.z, 5, .08, .23, .08, .025);
        }
    }

    @Override protected SoundEvent getAmbientSound() { return COISounds.PINCER_TICK.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return COISounds.PINCER_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return COISounds.PINCER_DEATH.get(); }
}
