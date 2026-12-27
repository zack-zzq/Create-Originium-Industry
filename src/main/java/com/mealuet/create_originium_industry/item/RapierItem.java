package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.index.COISounds;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import org.joml.Vector3f;

/** Lunge at a lit enemy. A narrow point keeps the thrust clear of nearby bystanders. */
public final class RapierItem extends SwordItem {
    private static final DustParticleOptions SILVER = new DustParticleOptions(new Vector3f(.74f, .89f, 1), .52f);
    private static final DustParticleOptions ROSE = new DustParticleOptions(new Vector3f(1, .53f, .63f), .67f);

    public RapierItem(Properties properties) {
        super(ToolDrive.ALLOY, properties.attributes(createAttributes(ToolDrive.ALLOY, 1, -2f)));
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        return ability != ItemAbilities.SWORD_SWEEP && super.canPerformAction(stack, ability);
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        return !enchantment.is(Enchantments.SWEEPING_EDGE) && super.supportsEnchantment(stack, enchantment);
    }

    private static boolean marked(Player player, LivingEntity target) {
        return target instanceof Enemy && !player.isAlliedTo(target) && target.hasEffect(MobEffects.GLOWING);
    }

    @Override
    public float getAttackDamageBonus(Entity target, float damage, DamageSource source) {
        return source.is(DamageTypes.PLAYER_ATTACK) && source.getEntity() instanceof Player player
                && player.getMainHandItem().is(this) && player.getAttackStrengthScale(.5f) >= 1
                && target instanceof LivingEntity living && living.isAlive() && marked(player, living) ? 2 : 0;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack previous, ItemStack next, boolean changedSlot) {
        return changedSlot || !ItemStack.isSameItem(previous, next);
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player && player.level() instanceof ServerLevel level
                && player.getAttackStrengthScale(.5f) >= 1) {
            var lit = marked(player, target);
            var center = target.getBoundingBox().getCenter();
            var axis = center.subtract(player.getEyePosition()).normalize();
            var hit = center.subtract(axis.scale(.5 * target.getBbWidth()));
            for (int i = 0; i < 6; ++i) {
                var point = hit.subtract(axis.scale(.135 * i));
                level.sendParticles(lit ? ROSE : SILVER, point.x, point.y, point.z, 1, .012, .012, .012, 0);
            }
            if (lit) level.sendParticles(ParticleTypes.END_ROD, hit.x, hit.y, hit.z, 4, .06, .07, .06, .029);
            level.playSound(null, target.blockPosition(),
                    lit ? COISounds.RAPIER_MARK.get() : COISounds.RAPIER_STRIKE.get(),
                    SoundSource.PLAYERS, lit ? .58f : .46f, 1);
        }
        super.postHurtEnemy(stack, target, attacker);
    }
}
