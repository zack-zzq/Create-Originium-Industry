package com.mealuet.create_originium_industry.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/** Select only visible hostile mobs. Test both the caster and the impact origin for area effects. */
final class RelicTargets {
    private RelicTargets() {}

    static Vec3 flat(Player player) {
        return Vec3.directionFromRotation(0, player.getYRot()).normalize();
    }

    static Vec3 limit(Player player, Vec3 start, Vec3 end) {
        return player.level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player)).getLocation();
    }

    /** Only the visible tracer is offset. A wall in front of the hand clips it too. */
    static Vec3 emitter(Player player, Vec3 end, boolean twoHanded) {
        Vec3 eye = player.getEyePosition();
        Vec3 forward = player.getLookAngle();
        Vec3 right = flat(player).cross(new Vec3(0, 1, 0));
        Vec3 down = forward.cross(right);
        int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        // The light leaves the emitter at the end of the extended brass arms, clear
        // of the crosshair and the wearer's wrist. Aim and damage still use the eye ray.
        double reach = twoHanded ? 1.85 : 1.70;
        double travel = Math.min(1, eye.distanceTo(end) / (reach + .65));
        Vec3 tip = forward.scale(reach).add(down.scale(twoHanded ? .37 : .30))
                .add(right.scale(side * (twoHanded ? .09 : .58)));
        return limit(player, eye, eye.add(tip.scale(travel)));
    }

    private static boolean hostile(Player player, LivingEntity mob) {
        return mob instanceof Enemy && mob.isAlive() && mob.isAttackable()
                && !mob.isAlliedTo(player) && !player.isAlliedTo(mob) && player.canAttack(mob);
    }

    static List<LivingEntity> within(ServerLevel level, Player player, Vec3 point, double range) {
        return level.getEntitiesOfClass(LivingEntity.class, new AABB(point, point).inflate(range), mob ->
                hostile(player, mob) && mob.getBoundingBox().distanceToSqr(point) <= range * range
                        && player.hasLineOfSight(mob));
    }

    static List<LivingEntity> beam(ServerLevel level, Player player, Vec3 end, double width) {
        var eye = player.getEyePosition();
        // Cull to the swept segment before performing any line-of-sight checks.
        var hits = level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, end).inflate(width), mob -> {
            if (!hostile(player, mob)) return false;
            var box = mob.getBoundingBox().inflate(width);
            return (box.contains(eye) || box.clip(eye, end).isPresent()) && player.hasLineOfSight(mob);
        });
        hits.sort(Comparator.comparingDouble(mob -> mob.getBoundingBox().inflate(width)
                .clip(eye, end).orElse(eye).distanceToSqr(eye)));
        return hits;
    }

    static boolean clear(Player owner, Vec3 start, LivingEntity mob) {
        Vec3 center = mob.getBoundingBox().getCenter();
        return limit(owner, start, center).distanceToSqr(center) < 1.0e-6;
    }
}
