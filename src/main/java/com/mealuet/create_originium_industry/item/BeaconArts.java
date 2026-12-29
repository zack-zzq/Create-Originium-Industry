package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.network.RelicImpactPayload.Beat;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

import static com.mealuet.create_originium_industry.item.ArtStrike.middle;

/** Delayed prisms, incense, navigation instruments and two kinds of shelter. */
final class BeaconArts {
    private BeaconArts() {}

    static void strike(ArtStrike c) {
        switch (c.art()) {
            case STASIS -> {
                var point = c.focus(13, .42);
                c.trail(point);
                for (var mob : c.near(point, 1.4, 1))
                    if (c.magic(mob, 4)) bind(c, mob, 26);
            }
            case HOURGLASS -> {
                Vec3 point = c.focus(12.5, .5);
                c.cue(RelicTargets.emitter(c.player(), point, true), point, Beat.LAUNCH);
                hourglass(c, point, false);
                c.sustain(point, 12, 2);
            }
            case NIGHTFALL -> {
                Vec3 point = c.focus(11, .56);
                c.cue(RelicTargets.emitter(c.player(), point, true), point, Beat.LAUNCH);
                night(c, point, 0);
                c.sustain(point, 12, 3);
            }
            case INCENSE -> {
                for (var ally : c.friends(c.center(), 4.5)) {
                    cleanse(ally);
                    ally.clearFire();
                }
                for (var mob : c.near(c.center(), 4.5, 5)) c.effect(mob, MobEffects.WEAKNESS, 60, 0);
                c.pulse(c.center());
            }
            case BENEDICTION -> {
                Vec3 point = c.focus(6.5, .54);
                c.cue(RelicTargets.emitter(c.player(), point, false), point, Beat.LAUNCH);
                incense(c, point);
                c.sustain(point, 17, 3);
            }
            case EMBERS -> {
                c.pulse(c.center());
                for (var ally : c.friends(c.center(), 5)) {
                    ally.clearFire();
                    c.effect(ally, MobEffects.FIRE_RESISTANCE, 128, 0);
                }
                for (var mob : c.near(c.center(), 5, 6)) {
                    if (c.magic(mob, 5)) mob.igniteForSeconds(4);
                }
            }
            case SURVEY -> {
                var point = c.focus(18, .41);
                c.trail(point);
                for (var mob : c.near(point, 4, 8)) {
                    c.effect(mob, MobEffects.GLOWING, 178, 0);
                    if (middle(mob).distanceToSqr(point) < 1.5) c.magic(mob, 3);
                }
            }
            case TRIANGULATE -> {
                Vec3 point = c.focus(15, .52);
                c.cue(RelicTargets.emitter(c.player(), point, false), point, Beat.LAUNCH);
                scan(c, point, 0);
                c.sustain(point, 13, 2);
            }
            case RENDEZVOUS -> {
                Vec3 point = c.focus(10, .6);
                c.trail(point);
                for (var mob : c.near(point, 6.75, 10)) {
                    if (mob.hasEffect(MobEffects.GLOWING)) {
                        c.pull(mob, point, 1.12);
                        c.effect(mob, MobEffects.MOVEMENT_SLOWDOWN, 40, 2);
                        c.magic(mob, 6);
                        c.cue(middle(mob), point, Beat.RETURN);
                    } else c.effect(mob, MobEffects.GLOWING, 99, 0);
                }
            }
            case GUIDING_LIGHT -> guide(c);
            case SUNBREAK -> {
                c.pulse(c.center());
                for (var ally : c.friends(c.center(), 6)) {
                    cleanse(ally);
                    ally.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                    ally.removeEffect(MobEffects.BLINDNESS);
                    ally.removeEffect(MobEffects.DIG_SLOWDOWN);
                    ally.removeEffect(MobEffects.CONFUSION);
                    ally.heal(4);
                }
                for (var foe : c.near(c.center(), 6, 7)) {
                    c.effect(foe, MobEffects.GLOWING, 72, 0);
                    c.effect(foe, MobEffects.WEAKNESS, 43, 0);
                }
            }
            case SAFE_HARBOUR -> {
                c.pulse(c.center());
                // Shelter is limited to one rescue per cast, even in a large party.
                c.sustain(c.center(), 10, 6);
                for (var ally : c.friends(c.center(), 5))
                    c.effect(ally, MobEffects.DAMAGE_RESISTANCE, 60, 0);
            }
            case DRIZZLE -> {
                var point = c.focus(12, .54);
                c.trail(point);
                for (var mob : c.near(point, 2.75, 4)) {
                    if (c.magic(mob, 3.5f)) c.effect(mob, MobEffects.MOVEMENT_SLOWDOWN, 47, 1);
                }
            }
            case SLOW_RAIN -> {
                drizzle(c);
                c.sustain(c.center(), 18, 3);
            }
            case LULLABY -> {
                c.pulse(c.center());
                for (var foe : c.near(c.center(), 6.5, 9)) {
                    if (foe instanceof Mob mob) {
                        mob.getNavigation().stop();
                        mob.setTarget(null);
                        ArtEcho.sleep(mob, c.player(), 71);
                    }
                    bind(c, foe, 71);
                    c.effect(foe, MobEffects.WEAKNESS, 83, 1);
                }
            }
            default -> throw new IllegalArgumentException("Unknown beacon " + c.art());
        }
    }

    static void repeat(ArtStrike c, Vec3 point, int beat) {
        switch (c.art()) {
            case HOURGLASS -> hourglass(c, point, beat == 2);
            case NIGHTFALL -> night(c, point, beat);
            case BENEDICTION -> incense(c, point);
            case TRIANGULATE -> scan(c, point, beat);
            case SAFE_HARBOUR -> {
                if (beat < 6) c.pulse(c.center());
            }
            case SLOW_RAIN -> drizzle(c);
            default -> throw new IllegalArgumentException("Unknown signal " + c.art());
        }
    }

    private static void bind(ArtStrike c, LivingEntity mob, int duration) {
        c.effect(mob, MobEffects.MOVEMENT_SLOWDOWN, duration, 6);
        mob.setDeltaMovement(mob.getDeltaMovement().multiply(.22, 1, .22));
    }

    private static void hourglass(ArtStrike c, Vec3 point, boolean late) {
        c.cue(point, point, late ? Beat.RETURN : Beat.CONTACT);
        for (var mob : c.near(point, 2.9, 5)) {
            boolean trapped = mob.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (late) c.magic(mob, trapped ? 10 : 6);
            else bind(c, mob, 26);
        }
    }

    private static void night(ArtStrike c, Vec3 point, int beat) {
        c.cue(point, point, beat == 3 ? Beat.RETURN : Beat.CONTACT);
        var enemies = c.near(point, 4.2, 6);
        for (var mob : enemies) {
            if (beat < 3) {
                c.pull(mob, point, .43);
                bind(c, mob, 20);
            } else c.magic(mob, 6 + Math.min(5, enemies.size()));
        }
    }

    private static void cleanse(LivingEntity ally) {
        ally.removeEffect(MobEffects.POISON);
        ally.removeEffect(MobEffects.HUNGER);
        ally.removeEffect(MobEffects.WEAKNESS);
    }

    private static void incense(ArtStrike c, Vec3 point) {
        c.pulse(point);
        for (var ally : c.friends(point, 4)) ally.heal(1.5f);
        for (var mob : c.near(point, 4, 7)) {
            mob.knockback(.58, point.x - mob.getX(), point.z - mob.getZ());
            c.effect(mob, MobEffects.WEAKNESS, 40, 0);
        }
    }

    private static void scan(ArtStrike c, Vec3 point, int beat) {
        var targets = c.near(point, 5, 9);
        var target = targets.stream().min(Comparator.comparingDouble(mob ->
                (mob.hasEffect(MobEffects.GLOWING) ? 0 : 64) + middle(mob).distanceToSqr(point)));
        double a = beat * Math.PI * 2 / 3;
        var hit = target.map(ArtStrike::middle).orElse(point);
        var source = RelicTargets.limit(c.player(), hit, hit.add(Math.cos(a) * 2.7, 3.1, Math.sin(a) * 2.7));
        c.trace(source, hit);
        target.ifPresent(mob -> {
            c.magic(mob, mob.hasEffect(MobEffects.GLOWING) ? 5 : 3);
            c.effect(mob, MobEffects.GLOWING, 105, 0);
        });
    }

    private static void guide(ArtStrike c) {
        // Intersect an injured friend before the first foe or the world clipping plane.
        var stop = c.focus(14, .47);
        var patient = c.friends(c.center(), 14.5).stream().filter(ally -> ally != c.player()
                        && ally.getHealth() < ally.getMaxHealth()
                        && ally.getBoundingBox().inflate(.47).clip(c.eye(), stop).isPresent())
                .min(Comparator.comparingDouble(c.player()::distanceToSqr));
        if (patient.isPresent()) {
            var ally = patient.get();
            c.trail(middle(ally));
            ally.heal(3.5f);
            ally.clearFire();
            return;
        }
        c.trail(stop);
        for (var mob : c.near(stop, 1, 1)) {
            if (c.magic(mob, 4.5f)) c.effect(mob, MobEffects.GLOWING, 70, 0);
        }
    }

    private static void drizzle(ArtStrike c) {
        c.pulse(c.center());
        for (var ally : c.friends(c.center(), 5.75)) {
            ally.heal(1);
            ally.clearFire();
            c.effect(ally, MobEffects.SLOW_FALLING, 49, 0);
        }
    }
}
