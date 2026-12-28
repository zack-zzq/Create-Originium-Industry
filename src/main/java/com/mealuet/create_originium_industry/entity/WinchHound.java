package com.mealuet.create_originium_industry.entity;

import com.mealuet.create_originium_industry.index.COISounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A compressed spring launches the hound once. The jump follows normal gravity and terrain collision. */
public final class WinchHound extends IberianSentinel {
    public static final int WINDUP = 19, LEAP = 14, RECOVERY = 38;
    private Vec3 heading = Vec3.ZERO;
    private double launchSpeed;

    public WinchHound(EntityType<? extends WinchHound> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 20).add(Attributes.ARMOR, 3)
                .add(Attributes.MOVEMENT_SPEED, .29).add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.FOLLOW_RANGE, 14);
    }

    @Override
    protected void fight(ServerLevel level, LivingEntity target) {
        switch (action()) {
            case IDLE -> {
                if (target == null) return;
                Vec3 delta = target.position().subtract(position());
                if (!onGround() || Math.abs(delta.y) > 1.45 || delta.lengthSqr() > 32 || !hasLineOfSight(target)) {
                    pursue(target);
                    return;
                }
                heading = delta.multiply(1, 0, 1).normalize();
                launchSpeed = Math.clamp(delta.horizontalDistance() * .15, .23, .79);
                face(heading);
                changeTo(Pose.WINDUP);
                playSound(COISounds.HOUND_WIND.get(), .82f, 1.29f);
            }
            case WINDUP -> {
                face(heading);
                if (target == null || !onGround()) {
                    settle(level);
                    return;
                }
                if (elapsed() % 4 == 0)
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(.64), getZ(), 3, .27, .08, .27, .025);
                if (elapsed() >= WINDUP) {
                    changeTo(Pose.STRIKE);
                    // Leave the ground before travel() selects friction. A stone deck would
                    // otherwise absorb almost half the horizontal impulse on the first tick.
                    setOnGround(false);
                    setDeltaMovement(heading.scale(launchSpeed).add(0, .38, 0));
                    hasImpulse = true;
                    playSound(COISounds.HOUND_LEAP.get(), .75f, .9f);
                }
            }
            case STRIKE -> {
                face(heading);
                if (target != null && getBoundingBox().inflate(.23).intersects(target.getBoundingBox())
                        && hasLineOfSight(target)) {
                    if (doHurtTarget(target)) playSound(COISounds.HOUND_BITE.get(), .8f, 1.22f);
                    settle(level);
                } else if (elapsed() >= LEAP || horizontalCollision || (elapsed() > 2 && onGround())
                        || !isWithinRestriction(BlockPos.containing(position().add(getDeltaMovement())))) {
                    settle(level);
                }
            }
            case RECOVER -> {
                if (elapsed() >= RECOVERY) changeTo(Pose.IDLE);
            }
        }
    }

    private void settle(ServerLevel level) {
        changeTo(Pose.RECOVER);
        setDeltaMovement(getDeltaMovement().multiply(.14, 1, .14));
        level.sendParticles(ParticleTypes.POOF, getX(), getY(.1), getZ(), 5, .32, .08, .32, .03);
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(COISounds.HOUND_STEP.get(), .26f, 1.19f);
    }

    @Override protected SoundEvent getAmbientSound() { return COISounds.HOUND_GROWL.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return COISounds.HOUND_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return COISounds.HOUND_DEATH.get(); }
}
