package com.mealuet.create_originium_industry.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** One sentry per post. Only pose changes cross the network, including for late observers. */
public abstract class RuinSentinel extends Monster {
    public enum Pose { IDLE, WINDUP, STRIKE, RECOVER, STUNNED }
    private static final EntityDataAccessor<Byte> ACTION =
            SynchedEntityData.defineId(RuinSentinel.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> SINCE =
            SynchedEntityData.defineId(RuinSentinel.class, EntityDataSerializers.LONG);
    private static final Pose[] POSES = Pose.values();
    private static final int PATROL_RADIUS = 15;

    protected RuinSentinel(EntityType<? extends RuinSentinel> type, Level level) {
        super(type, level);
        xpReward = 8;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, (byte) 0);
        builder.define(SINCE, 0L);
    }

    public final Pose action() {
        return POSES[entityData.get(ACTION)];
    }

    protected final void changeTo(Pose pose) {
        entityData.set(SINCE, level().getGameTime());
        entityData.set(ACTION, (byte) pose.ordinal());
        getNavigation().stop();
    }

    protected final int elapsed() {
        return (int) Math.clamp(level().getGameTime() - entityData.get(SINCE), 0L, 1000L);
    }

    public final float progress(float partialTick, float duration) {
        return Mth.clamp((elapsed() + partialTick) / duration, 0, 1);
    }

    public final void guard(BlockPos station) {
        restrictTo(station.immutable(), PATROL_RADIUS);
        setPersistenceRequired();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (hasRestriction()) tag.put("Station", NbtUtils.writeBlockPos(getRestrictCenter()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NbtUtils.readBlockPos(tag, "Station").ifPresent(this::guard);
        // A reloaded encounter always gives the player a fresh wind-up.
        changeTo(Pose.IDLE);
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof RuinSentinel) && !isAlliedTo(target)
                && isWithinRestriction(target.blockPosition()) && super.canAttack(target);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

            @Override public boolean canUse() { return getTarget() != null || action() != Pose.IDLE; }
            @Override public void start() { getNavigation().stop(); }
        });
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1.0));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (target != null && !canAttack(target)) {
            setTarget(null);
            target = null;
        }
        updateCombat(target);
    }

    protected abstract void updateCombat(LivingEntity target);

    protected final void pursue(LivingEntity target) {
        getLookControl().setLookAt(target, 25, 25);
        if (tickCount % 10 == 0) getNavigation().moveTo(target, 1.05);
    }

    protected final void face(Vec3 delta) {
        float yaw = (float) (Mth.atan2(delta.z, delta.x) * 180 / Math.PI) - 90;
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }
}
