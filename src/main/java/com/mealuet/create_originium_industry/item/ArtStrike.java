package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.network.RelicImpactPayload;
import com.mealuet.create_originium_industry.network.RelicImpactPayload.Beat;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Aim from the eye for collision. Send only authoritative, clipped contact points to spectators. */
record ArtStrike(ServerLevel level, Player player, RelicArt art) {
    Vec3 center() { return player.getBoundingBox().getCenter(); }
    Vec3 eye() { return player.getEyePosition(); }
    Vec3 forward() { return player.getLookAngle(); }
    Vec3 flat() { return RelicTargets.flat(player); }
    Vec3 side() { return flat().cross(new Vec3(0, 1, 0)); }

    Vec3 aim(double range) {
        return RelicTargets.limit(player, eye(), eye().add(forward().scale(range)));
    }

    Vec3 focus(double range, double width) {
        Vec3 end = aim(range);
        var line = RelicTargets.beam(level, player, end, width);
        return line.isEmpty() ? end : middle(line.getFirst());
    }

    static Vec3 middle(LivingEntity mob) { return mob.getBoundingBox().getCenter(); }

    List<LivingEntity> near(Vec3 center, double radius, int cap) {
        var hits = RelicTargets.within(level, player, center, radius);
        hits.removeIf(mob -> !RelicTargets.clear(player, center, mob));
        hits.sort(Comparator.comparingDouble(mob -> middle(mob).distanceToSqr(center)));
        return hits.subList(0, Math.min(hits.size(), cap));
    }

    List<LivingEntity> cone(double range, double cosine, int cap) {
        return near(eye(), range, 32).stream().filter(mob ->
                middle(mob).subtract(eye()).normalize().dot(forward()) >= cosine).limit(cap).toList();
    }

    /** Aid the caster, teammates, unteamed co-op players and the caster's own tame animals. */
    List<LivingEntity> friends(Vec3 point, double radius) {
        var friends = new ArrayList<LivingEntity>();
        if (center().distanceToSqr(point) <= radius * radius && RelicTargets.clear(player, point, player))
            friends.add(player);
        level.getEntitiesOfClass(LivingEntity.class, new AABB(point, point).inflate(radius), mob ->
                mob != player && !mob.isSpectator() && mob.isAlive() && middle(mob).distanceToSqr(point) <= radius * radius
                        && (mob instanceof Player && (player.isAlliedTo(mob) || player.getTeam() == null && mob.getTeam() == null)
                        || mob instanceof TamableAnimal pet && pet.isOwnedBy(player))
                        && player.hasLineOfSight(mob) && RelicTargets.clear(player, point, mob))
                .stream().limit(8).forEach(friends::add);
        return friends;
    }

    boolean physical(LivingEntity target, float power) {
        return target.hurt(level.damageSources().playerAttack(player), power);
    }

    boolean magic(LivingEntity target, float power) {
        return target.hurt(level.damageSources().indirectMagic(player, player), power);
    }

    void effect(LivingEntity mob, Holder<MobEffect> status, int ticks, int amplifier) {
        mob.addEffect(new MobEffectInstance(status, ticks, amplifier, true, false, true), player);
    }

    void pull(LivingEntity target, Vec3 point, double speed) {
        if (!target.isAlive()) return;
        double k = 1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        Vec3 delta = point.subtract(middle(target));
        Vec3 force = delta.normalize().scale(k * Math.min(speed, delta.length() * .34));
        target.push(force.x, Math.clamp(force.y + .08 * k, -.32, .43), force.z);
    }

    void trail(Vec3 end) {
        trace(RelicTargets.emitter(player, end, Armament.of(art).twoHanded), end);
    }

    void cue(Vec3 start, Vec3 end, Beat beat) {
        RelicImpactPayload.send(player, art, start, end, beat);
    }

    void trace(Vec3 start, Vec3 end) {
        RelicImpactPayload.send(player, art, start, end);
    }

    void pulse(Vec3 point) {
        trace(point, point);
    }

    void sustain(Vec3 point, int period, int count) {
        ArtEcho.start(this, point, period, count);
    }
}
