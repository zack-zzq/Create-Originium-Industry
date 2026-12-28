package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.index.COISounds;
import com.mealuet.create_originium_industry.network.RelicImpactPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** A hand-held lighthouse. Mark a silhouette, use the open lens to pierce it, or unfold a ward. */
public final class DaybreakItem extends RelicWeaponItem {
    public static final double WARD_RADIUS = 5;

    public DaybreakItem(Properties properties) {
        super(properties, 0, -2.25f, 15, false, RelicArt.FIRST_LIGHT, RelicArt.MERIDIAN, RelicArt.VIGIL);
    }

    @Override public SoundEvent drawSound() { return COISounds.PRISM_DRAW.get(); }
    @Override public SoundEvent swingSound() { return COISounds.PRISM_SWING.get(); }
    @Override protected SoundEvent latchSound() { return COISounds.PRISM_LATCH.get(); }

    private static boolean illuminated(LivingEntity target) {
        return target.hasEffect(MobEffects.GLOWING);
    }

    private static void reveal(Player player, LivingEntity target) {
        if (!illuminated(target))
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, true, false, false), player);
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player && player.level() instanceof ServerLevel level
                && player.getAttackStrengthScale(.5f) >= 1 && target instanceof Enemy
                && !player.isAlliedTo(target)) {
            reveal(player, target);
            sparks(level, target);
            level.playSound(null, target.blockPosition(), COISounds.RAPIER_MARK.get(), SoundSource.PLAYERS, .47f, .78f);
        }
        super.postHurtEnemy(stack, target, attacker);
    }

    private static void sparks(ServerLevel level, LivingEntity target) {
        var center = target.getBoundingBox().getCenter();
        level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 5, .15, .24, .15, .04);
    }

    @Override
    protected void strike(ServerLevel level, Player player, RelicArt art) {
        if (art == RelicArt.VIGIL) {
            vigil(level, player);
            return;
        }
        boolean focused = art == RelicArt.MERIDIAN;
        Vec3 eye = player.getEyePosition();
        Vec3 end = RelicTargets.limit(player, eye, eye.add(player.getLookAngle().scale(focused ? 22 : 14)));
        var hits = RelicTargets.beam(level, player, end, focused ? .5 : .19);
        int remaining = focused ? 4 : 1;
        for (var target : hits) {
            float power = focused ? illuminated(target) ? 11 : 8 : 4;
            if (target.hurt(level.damageSources().indirectMagic(player, player), power)) {
                if (!focused) reveal(player, target);
                sparks(level, target);
            }
            if (--remaining == 0) {
                end = target.getBoundingBox().getCenter();
                break;
            }
        }
        RelicImpactPayload.send(player, art, RelicTargets.emitter(player, end, false), end);
        level.playSound(null, player.blockPosition(), focused ? COISounds.PRISM_BEAM.get() : COISounds.PRISM_RAY.get(),
                SoundSource.PLAYERS, focused ? .75f : .55f, 1);
    }

    private void vigil(ServerLevel level, Player player) {
        Vec3 origin = player.position().add(0, .92, 0);
        int caught = 0;
        for (var target : RelicTargets.within(level, player, origin, WARD_RADIUS)) {
            if (!RelicTargets.clear(player, origin, target)) continue;
            if (!target.hurt(level.damageSources().indirectMagic(player, player), 5)) continue;
            reveal(player, target);
            target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, true, false, true), player);
            sparks(level, target);
            caught++;
        }
        // A pulse in empty air cannot sustain the bearer.
        if (caught > 0)
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 0, true, false, true), player);
        RelicImpactPayload.send(player, RelicArt.VIGIL, origin, origin.add(RelicTargets.flat(player)));
        level.playSound(null, player.blockPosition(), COISounds.PRISM_VIGIL.get(), SoundSource.PLAYERS, .81f, 1);
    }
}
