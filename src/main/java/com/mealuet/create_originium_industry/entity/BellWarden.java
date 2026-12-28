package com.mealuet.create_originium_industry.entity;

import com.mealuet.create_originium_industry.index.COISounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.List;

/** A cast-bronze watchman. A vanilla bell interrupts its blow, including a redstone-driven bell. */
public final class BellWarden extends RuinSentinel {
    public static final int WINDUP = 28, STRIKE = 8, RECOVERY = 30, STUN = 55;
    private static final int REFRACTORY_TICKS = 160;
    private static final double RADIUS = 1.55;
    private static final DustParticleOptions EMBER = new DustParticleOptions(new Vector3f(1, .25f, .11f), .95f);

    private int bellCooldown;
    private Vec3 impact = Vec3.ZERO;

    public BellWarden(EntityType<? extends BellWarden> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return createMonsterAttributes().add(Attributes.MAX_HEALTH, 34).add(Attributes.ARMOR, 6)
                .add(Attributes.MOVEMENT_SPEED, .235).add(Attributes.KNOCKBACK_RESISTANCE, .55)
                .add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.FOLLOW_RANGE, 15);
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
        changeTo(Pose.STUNNED);
        bellCooldown = REFRACTORY_TICKS;
        addEffect(new MobEffectInstance(MobEffects.GLOWING, STUN, 0, true, false));
        playSound(COISounds.WARDEN_STUN.get(), 1, .7f);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getEyeY(), getZ(), 18, .3, .25, .3, .07);
    }

    @Override
    protected void updateCombat(LivingEntity target) {
        var level = (ServerLevel) level();
        listen(level);
        switch (action()) {
            case STUNNED -> {
                if (elapsed() >= STUN) {
                    playSound(COISounds.WARDEN_WAKE.get(), .8f, .9f);
                    changeTo(Pose.IDLE);
                }
            }
            case IDLE -> {
                if (target == null) return;
                if (distanceToSqr(target) > 6.25 || !hasLineOfSight(target)) {
                    pursue(target);
                    return;
                }
                Vec3 delta = target.position().subtract(position()).multiply(1, 0, 1);
                impact = position().add(delta.normalize().scale(Math.min(1.5, delta.length())));
                face(delta);
                changeTo(Pose.WINDUP);
                playSound(COISounds.WARDEN_RATTLE.get(), 1, .65f);
                warn(level);
            }
            case WINDUP -> {
                face(impact.subtract(position()));
                if (elapsed() % 5 == 0) warn(level);
                if (elapsed() == WINDUP - 8) playSound(COISounds.WARDEN_SWING.get(), .58f, .7f);
                if (elapsed() >= WINDUP) {
                    changeTo(Pose.STRIKE);
                    level.sendParticles(ParticleTypes.CRIT, impact.x, impact.y + .22, impact.z, 24, .48, .12, .48, .22);
                    playSound(COISounds.WARDEN_IMPACT.get(), 1, .67f);
                    if (target != null && hasLineOfSight(target) && distanceToSqr(target) <= 10
                            && Math.abs(impact.y - target.getY()) <= 1.2
                            && impact.subtract(target.position()).horizontalDistanceSqr() <= RADIUS * RADIUS)
                        doHurtTarget(target);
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

    private void warn(ServerLevel level) {
        for (int i = 0; i < 12; ++i) {
            double angle = i * Math.PI / 6.0 + elapsed() * .035;
            level.sendParticles(EMBER, impact.x + RADIUS * Math.cos(angle), impact.y + .16,
                    impact.z + RADIUS * Math.sin(angle), 1, .02, .015, .02, 0);
        }
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(COISounds.WARDEN_STEP.get(), .43f, .87f + random.nextFloat() * .14f);
    }

    @Override protected SoundEvent getAmbientSound() { return COISounds.WARDEN_RATTLE.get(); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return COISounds.WARDEN_HURT.get(); }
    @Override protected SoundEvent getDeathSound() { return COISounds.WARDEN_DEATH.get(); }
}
