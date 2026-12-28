package com.mealuet.create_originium_industry.entity;

import com.mealuet.create_originium_industry.index.COISounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A skimmer commits to a heading before diving. A missed charge leaves its fins open. */
public final class TideSkimmer extends AegirSentinel {
    public static final int WINDUP = 24, DIVE = 12, RECOVERY = 40;
    private Vec3 heading = Vec3.ZERO;

    public TideSkimmer(EntityType<? extends TideSkimmer> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 24)
                .add(Attributes.MOVEMENT_SPEED, .75).add(Attributes.ATTACK_DAMAGE, 5)
                .add(Attributes.ARMOR, 3).add(Attributes.FOLLOW_RANGE, 14);
    }

    @Override
    public void aiStep() {
        if (isAlive() && !isNoAi() && !isInWater() && onGround() && !level().isClientSide && tickCount % 20 == 0) {
            push((random.nextFloat() - .5) * .24, .29, (random.nextFloat() - .5) * .24);
            playSound(COISounds.SKIMMER_FLOP.get(), .5f, 1.1f);
        }
        super.aiStep();
    }

    @Override
    protected void updateCombat(LivingEntity target) {
        if (action() == Pose.RECOVER) {
            if (elapsed() >= RECOVERY) changeTo(Pose.IDLE);
            return;
        }
        if (target == null || !isInWater()) {
            if (action() != Pose.IDLE) recover();
            return;
        }
        switch (action()) {
            case IDLE -> {
                if (distanceToSqr(target) > 49 || !hasLineOfSight(target)) {
                    pursue(target);
                    return;
                }
                heading = target.getBoundingBox().getCenter().subtract(getBoundingBox().getCenter()).normalize();
                if (heading.lengthSqr() < .01) heading = getLookAngle();
                face(heading);
                setXRot((float) (-Math.asin(Mth.clamp(heading.y, -1, 1)) * Mth.RAD_TO_DEG));
                changeTo(Pose.WINDUP);
                playSound(COISounds.SKIMMER_FOLD.get(), .8f, 1.45f);
            }
            case WINDUP -> {
                face(heading);
                setDeltaMovement(getDeltaMovement().scale(.4));
                if (elapsed() == WINDUP - 7) playSound(SoundEvents.COPPER_BULB_TURN_ON, .85f, 1.3f);
                if (elapsed() >= WINDUP) {
                    changeTo(Pose.STRIKE);
                    playSound(COISounds.SKIMMER_DIVE.get(), .8f, 1.25f);
                    dive(target);
                }
            }
            case STRIKE -> dive(target);
            default -> {}
        }
    }

    private void dive(LivingEntity target) {
        face(heading);
        if (getBoundingBox().inflate(.24).intersects(target.getBoundingBox()) && hasLineOfSight(target)) {
            if (doHurtTarget(target)) playSound(COISounds.SKIMMER_HIT.get(), .65f, .85f);
            recover();
            return;
        }
        Vec3 step = heading.scale(.71);
        BlockPos next = BlockPos.containing(getBoundingBox().getCenter().add(step));
        if (elapsed() >= DIVE || !level().getFluidState(next).is(FluidTags.WATER)
                || !isWithinRestriction(next) || !level().noCollision(this, getBoundingBox().move(step))) {
            recover();
            return;
        }
        setDeltaMovement(step);
        hasImpulse = true;
    }

    private void recover() {
        changeTo(Pose.RECOVER);
        setDeltaMovement(getDeltaMovement().scale(.18));
        ((ServerLevel) level()).sendParticles(ParticleTypes.BUBBLE, getX(), getY(.5), getZ(), 12, .55, .2, .55, .04);
    }

    @Override protected SoundEvent getAmbientSound() { return COISounds.SKIMMER_CHIRP.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return COISounds.SKIMMER_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return COISounds.SKIMMER_DEATH.get(); }
}
