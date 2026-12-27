package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.index.COISounds;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A slow opening cut. Use the player's real attack clock, including haste and fatigue. */
public final class TidesplitterItem extends SwordItem {
    private static final DustParticleOptions FOAM = new DustParticleOptions(new Vector3f(.18f, .56f, 1), .84f);

    public TidesplitterItem(Properties properties) {
        super(ToolDrive.ALLOY, properties.attributes(createAttributes(ToolDrive.ALLOY, 5, -3f)));
    }

    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        if (source.is(DamageTypes.PLAYER_ATTACK) && source.getEntity() instanceof Player player
                && player.getMainHandItem().is(this) && player.getAttackStrengthScale(.5f) >= 1
                && target instanceof LivingEntity living && living instanceof Enemy
                && living.isAlive() && living.getHealth() >= living.getMaxHealth()) return 4;
        return 0;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack previous, ItemStack next, boolean changedSlot) {
        return changedSlot || !ItemStack.isSameItem(previous, next);
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player && player.level() instanceof ServerLevel level
                && player.getAttackStrengthScale(.5f) >= 1) {
            boolean finisher = target instanceof Enemy && target.isDeadOrDying();
            if (finisher) player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 0, true, false, true));
            wake(level, player, target, finisher);
        }
        super.postHurtEnemy(stack, target, attacker);
    }

    private static void wake(ServerLevel level, Player player, LivingEntity victim, boolean finisher) {
        var centre = victim.getBoundingBox().getCenter();
        var forward = centre.subtract(player.position()).multiply(1, 0, 1).normalize();
        if (forward.lengthSqr() < .01) forward = Vec3.directionFromRotation(0, player.getYRot());
        var side = new Vec3(-forward.z, 0, forward.x);
        var contact = centre.subtract(forward.scale(victim.getBbWidth() * .55));
        double slope = player.getMainArm() == HumanoidArm.RIGHT ? .89 : -.89;
        // The front of the wake curls back at either end of the cut.
        for (int i = -5; i <= 5; ++i) {
            double x = i / 5.0;
            var at = contact.add(side.scale(x)).add(0, slope * x, 0).subtract(forward.scale(x * x * .4));
            level.sendParticles(FOAM, at.x, at.y, at.z, 1, .035, .04, .035, 0);
        }
        level.sendParticles(ParticleTypes.SPLASH, contact.x, contact.y, contact.z, finisher ? 15 : 7,
                .26, .18, .26, .08);
        level.playSound(null, victim.blockPosition(), COISounds.TIDE_IMPACT.get(), SoundSource.PLAYERS,
                finisher ? .79f : .61f, finisher ? .9f : 1);
    }
}
