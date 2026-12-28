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
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Four articulated flukes. Haul a single target into range or drive the head through the water. */
public final class WhalefallItem extends RelicWeaponItem {
    public static final double PLUNGE_RADIUS = 2.8;
    public static final double SWEEP_RADIUS = 4.25;

    public WhalefallItem(Properties properties) {
        super(properties, 6, -3.1f, 18, true, RelicArt.UNDERTOW, RelicArt.SOUNDING, RelicArt.MAELSTROM);
    }

    @Override public SoundEvent drawSound() { return COISounds.ANCHOR_DRAW.get(); }
    @Override public SoundEvent swingSound() { return COISounds.ANCHOR_SWING.get(); }
    @Override protected SoundEvent latchSound() { return COISounds.ANCHOR_LATCH.get(); }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker instanceof Player player && player.level() instanceof ServerLevel level
                && player.getAttackStrengthScale(.5f) >= 1) {
            var center = target.getBoundingBox().getCenter();
            level.sendParticles(ParticleTypes.SPLASH, center.x, center.y, center.z, 10, .31, .31, .31, .065);
            level.playSound(null, target.blockPosition(), COISounds.TIDE_IMPACT.get(), SoundSource.PLAYERS, .64f, .79f);
        }
        super.postHurtEnemy(stack, target, attacker);
    }

    @Override
    protected void strike(ServerLevel level, Player player, RelicArt art) {
        switch (art) {
            case UNDERTOW -> haul(level, player);
            case SOUNDING -> plunge(level, player);
            case MAELSTROM -> sweep(level, player);
            default -> throw new IllegalArgumentException(art.name());
        }
    }

    private void haul(ServerLevel level, Player player) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = RelicTargets.limit(player, eye, eye.add(player.getLookAngle().scale(8)));
        var line = RelicTargets.beam(level, player, end, .38);
        if (!line.isEmpty()) {
            LivingEntity first = line.getFirst();
            end = first.getBoundingBox().getCenter();
            if (first.hurt(level.damageSources().playerAttack(player), 5) && first.isAlive()) {
                var offset = player.position().subtract(first.position());
                double resistance = 1 - first.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                double power = Math.min(1.32, Math.max(0, offset.length() - 1.4) * .33) * resistance;
                if (power > 0) {
                    var pull = offset.normalize().scale(power);
                    first.push(pull.x, Math.max(-.4, Math.min(.55, pull.y + .22 * power)), pull.z);
                }
            }
        }
        RelicImpactPayload.send(player, RelicArt.UNDERTOW, RelicTargets.emitter(player, end, true), end);
        level.playSound(null, player.blockPosition(), COISounds.ANCHOR_HAUL.get(), SoundSource.PLAYERS, .72f, 1);
    }

    private void plunge(ServerLevel level, Player player) {
        Vec3 origin = player.position().add(0, .88, 0);
        Vec3 forward = RelicTargets.flat(player);
        Vec3 center = RelicTargets.limit(player, origin, origin.add(forward.scale(2.65))).subtract(forward.scale(.06));
        for (var mob : RelicTargets.within(level, player, center, PLUNGE_RADIUS)) {
            var delta = mob.position().subtract(player.position());
            if (delta.dot(forward) <= 0 || !RelicTargets.clear(player, center, mob)) continue;
            float damage = mob.getBoundingBox().distanceToSqr(center) < 1.45 * 1.45 ? 14 : 9;
            if (mob.hurt(level.damageSources().playerAttack(player), damage))
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1, true, false, true), player);
        }
        RelicImpactPayload.send(player, RelicArt.SOUNDING, origin, center);
        level.sendParticles(ParticleTypes.SPLASH, center.x, center.y, center.z, 28, .78, .26, .78, .43);
        level.playSound(null, center.x, center.y, center.z, COISounds.ANCHOR_PLUNGE.get(), SoundSource.PLAYERS, .92f, 1);
    }

    private void sweep(ServerLevel level, Player player) {
        Vec3 origin = player.position().add(0, .87, 0);
        for (var mob : RelicTargets.within(level, player, origin, SWEEP_RADIUS)) {
            var delta = mob.position().subtract(player.position());
            if (Math.abs(mob.getBoundingBox().getCenter().y - origin.y) > 2 || !RelicTargets.clear(player, origin, mob))
                continue;
            if (mob.hurt(level.damageSources().playerAttack(player), 8))
                mob.knockback(1.25, -delta.x, -delta.z);
        }
        RelicImpactPayload.send(player, RelicArt.MAELSTROM, origin, origin.add(RelicTargets.flat(player)));
        level.playSound(null, player.blockPosition(), COISounds.ANCHOR_SWEEP.get(), SoundSource.PLAYERS, .83f, 1);
    }
}
