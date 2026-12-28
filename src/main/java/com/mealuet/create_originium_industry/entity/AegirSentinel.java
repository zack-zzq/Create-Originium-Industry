package com.mealuet.create_originium_industry.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.control.SmoothSwimmingLookControl;
import net.minecraft.world.entity.ai.control.SmoothSwimmingMoveControl;
import net.minecraft.world.entity.ai.goal.RandomSwimmingGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;

/** Waterbound patrols stay in their own medium, including while pursuing a diver. */
public abstract class AegirSentinel extends RuinSentinel {
    protected AegirSentinel(EntityType<? extends AegirSentinel> type, Level level) {
        super(type, level);
        moveControl = new SmoothSwimmingMoveControl(this, 65, 15, .22f, .02f, false);
        lookControl = new SmoothSwimmingLookControl(this, 12);
        setPathfindingMalus(PathType.WATER, 0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(4, new RandomSwimmingGoal(this, .75, 65));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return isInWater() && target.isInWater() && super.canAttack(target);
    }

    @Override
    public void travel(Vec3 input) {
        if (!isControlledByLocalInstance() || !isInWater()) {
            super.travel(input);
            return;
        }
        if (action() == Pose.IDLE) moveRelative(.1f, input);
        move(MoverType.SELF, getDeltaMovement());
        setDeltaMovement(getDeltaMovement().scale(action() == Pose.IDLE ? .9 : .72));
    }

    @Override
    public void aiStep() {
        if (level().isClientSide && isInWater() && isAlive()) {
            int count = switch (action()) {
                case WINDUP -> 2;
                case STRIKE -> 6;
                default -> tickCount % 9 == 0 ? 1 : 0;
            };
            for (int i = 0; i < count; i++)
                level().addParticle(ParticleTypes.BUBBLE, getRandomX(.65), getY(.5), getRandomZ(.65), 0, .05, 0);
        }
        super.aiStep();
    }
}
