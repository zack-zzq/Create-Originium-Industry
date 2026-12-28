package com.mealuet.create_originium_industry.entity;

import com.mealuet.create_originium_industry.index.COISounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.List;

/** A single vanilla bell pulse interrupts the whole coastal patrol, even when rung by redstone. */
public abstract class IberianSentinel extends RuinSentinel {
    public static final int STUN = 55;
    private static final int REFRACTORY_TICKS = 160;
    private int bellCooldown;

    protected IberianSentinel(EntityType<? extends IberianSentinel> type, Level level) {
        super(type, level);
    }

    @Override
    protected Brain.Provider<?> brainProvider() {
        return Brain.provider(List.of(MemoryModuleType.HEARD_BELL_TIME), List.of());
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, .7, 100));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 7));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ChimeCooldown", bellCooldown);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        bellCooldown = Math.clamp(tag.getInt("ChimeCooldown"), 0, REFRACTORY_TICKS);
    }

    private void listen(ServerLevel level) {
        if (bellCooldown > 0) --bellCooldown;
        var heard = getBrain().getMemory(MemoryModuleType.HEARD_BELL_TIME);
        if (heard.isEmpty()) return;
        getBrain().eraseMemory(MemoryModuleType.HEARD_BELL_TIME);
        if (bellCooldown > 0 || level.getGameTime() - heard.get() > 4) return;
        setDeltaMovement(0, Math.min(0, getDeltaMovement().y), 0);
        changeTo(Pose.STUNNED);
        bellCooldown = REFRACTORY_TICKS;
        addEffect(new MobEffectInstance(MobEffects.GLOWING, STUN, 0, true, false));
        playSound(COISounds.WARDEN_STUN.get(), 1, .7f);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getEyeY(), getZ(), 18, .3, .25, .3, .07);
    }

    @Override
    protected final void updateCombat(LivingEntity target) {
        var level = (ServerLevel) level();
        listen(level);
        if (action() == Pose.STUNNED) {
            if (elapsed() >= STUN) {
                playSound(COISounds.WARDEN_WAKE.get(), .8f, .9f);
                changeTo(Pose.IDLE);
            }
            return;
        }
        fight(level, target);
    }

    protected abstract void fight(ServerLevel level, LivingEntity target);
}
