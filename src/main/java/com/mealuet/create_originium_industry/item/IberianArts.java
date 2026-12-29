package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.network.RelicImpactPayload.Beat;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;

import static com.mealuet.create_originium_industry.item.ArtStrike.middle;

/** Four close-quarters mechanisms. The other Iberian instruments live in BeaconArts. */
final class IberianArts {
    private IberianArts() {}

    static void strike(ArtStrike c) {
        var p = c.player();
        switch (c.art()) {
            case GILDED_THORN -> {
                Vec3 end = c.aim(5.5);
                var line = RelicTargets.beam(c.level(), p, end, .33);
                if (!line.isEmpty()) {
                    var target = line.getFirst();
                    end = middle(target);
                    if (c.physical(target, 5)) coat(c, target);
                }
                c.trail(end);
            }
            case GOLDEN_RULE -> {
                Vec3 end = c.aim(13);
                c.trail(end);
                int pierced = 0;
                for (var mob : RelicTargets.beam(c.level(), p, end, .81)) {
                    if (++pierced > 5) break;
                    boolean primed = mob.hasEffect(MobEffects.POISON) || mob.hasEffect(MobEffects.WEAKNESS);
                    if (c.physical(mob, primed ? 10 : 7)) coat(c, mob);
                }
            }
            case BRIAR_CROWN -> {
                c.pulse(c.center());
                c.sustain(c.center(), 18, 1);
            }
            case QUICK_SILVER -> quicksilver(c);
            case EPHEMERIS -> {
                for (var ally : c.friends(c.center(), 6)) {
                    c.effect(ally, MobEffects.MOVEMENT_SPEED, 100, 1);
                    c.effect(ally, MobEffects.DIG_SPEED, 100, 0);
                }
                for (var mob : c.near(c.center(), 6, 8)) {
                    c.effect(mob, MobEffects.MOVEMENT_SLOWDOWN, 105, 1);
                    c.effect(mob, MobEffects.GLOWING, 105, 0);
                }
                c.pulse(c.center());
            }
            case WHITE_BLADE -> {
                var foes = c.cone(6.5, .63, 5);
                if (foes.isEmpty()) c.trail(c.aim(6.5));
                for (var mob : foes) {
                    boolean marked = mob.hasEffect(MobEffects.GLOWING);
                    c.trail(middle(mob));
                    if (c.magic(mob, marked ? 9 : 5) && marked) c.pull(mob, c.center().add(c.flat().scale(2.5)), .64);
                }
            }
            case PLUME -> {
                // A small amount of aim assist, still restricted to the visible cone.
                var closest = c.cone(13.5, .93, 1);
                var point = closest.isEmpty() ? c.aim(13.5) : middle(closest.getFirst());
                if (!closest.isEmpty() && c.magic(closest.getFirst(), 4.5f)) {
                    c.effect(closest.getFirst(), MobEffects.GLOWING, 73, 0);
                }
                c.trail(point);
            }
            case TAILWIND -> {
                var tip = c.aim(7.5);
                var line = RelicTargets.beam(c.level(), p, tip, .44);
                if (!line.isEmpty()) {
                    var mob = line.getFirst();
                    tip = middle(mob);
                    if (c.physical(mob, mob.hasEffect(MobEffects.GLOWING) ? 12 : 9)) {
                        mob.knockback(1.1, p.getX() - mob.getX(), p.getZ() - mob.getZ());
                    }
                }
                c.trail(tip);
                c.effect(p, MobEffects.MOVEMENT_SPEED, 41, 0);
            }
            case LEEWARD -> {
                c.sustain(c.center(), 10, 3);
                c.pulse(c.center());
                c.effect(p, MobEffects.SLOW_FALLING, 45, 0);
            }
            case REAP -> {
                c.trace(c.center(), c.aim(4.875));
                for (var mob : c.cone(4.875, -.11, 6)) c.physical(mob, 6.5f);
            }
            case SECOND_TIDE -> {
                boolean low = p.getHealth() <= p.getMaxHealth() * .5f;
                int count = 0;
                c.trace(c.center(), c.aim(5.375));
                for (var mob : c.cone(5.375, .23, 5))
                    if (c.physical(mob, low ? 10 : 8)) count++;
                if (count > 0) {
                    p.heal(Math.min(3, count) + (low ? 3 : 1));
                    if (low) c.effect(p, MobEffects.DAMAGE_RESISTANCE, 36, 0);
                }
            }
            case BACKFLOW -> {
                c.pulse(c.center());
                for (var mob : c.near(c.center(), 5.3, 8)) {
                    if (c.physical(mob, 4)) c.pull(mob, c.center(), .96);
                }
                c.sustain(c.center(), 13, 1);
            }
            default -> BeaconArts.strike(c);
        }
    }

    private static void coat(ArtStrike c, LivingEntity mob) {
        // Undead resist venom. The brittle golden coating still weakens them.
        c.effect(mob, MobEffects.POISON, 68, 0);
        c.effect(mob, MobEffects.WEAKNESS, 94, 0);
    }

    private static void quicksilver(ArtStrike c) {
        var start = c.focus(12, .45);
        c.trail(start);
        var hit = new HashSet<LivingEntity>();
        for (int jump = 0; jump < 3; ++jump) {
            var point = start;
            var next = c.near(point, jump == 0 ? 1 : 3.7, 8).stream().filter(mob -> !hit.contains(mob)).findFirst();
            if (next.isEmpty()) return;
            var mob = next.get();
            hit.add(mob);
            start = middle(mob);
            if (jump > 0) c.trace(point, start);
            if (c.magic(mob, 5 - jump)) c.effect(mob, MobEffects.GLOWING, 87, 0);
        }
    }

    static void repeat(ArtStrike c, Vec3 point, int beat) {
        switch (c.art()) {
            case BRIAR_CROWN -> { /* No incoming blow. */ }
            case LEEWARD -> {
                if (beat < 3) c.pulse(c.center());
            }
            case BACKFLOW -> {
                c.cue(c.center(), c.center(), Beat.RETURN);
                for (var mob : c.near(c.center(), 3.8, 8)) {
                    if (c.physical(mob, 8)) mob.push(0, .27, 0);
                }
            }
            default -> BeaconArts.repeat(c, point, beat);
        }
    }

    static void thorns(ArtStrike c, LivingEntity attacker) {
        c.cue(c.center(), middle(attacker), Beat.COUNTER);
        for (var mob : c.near(c.center(), 5.25, 6)) {
            if (c.magic(mob, 6)) coat(c, mob);
        }
    }
}
