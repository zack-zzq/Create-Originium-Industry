package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.index.COISounds;
import com.mealuet.create_originium_industry.network.RelicImpactPayload.Beat;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import static com.mealuet.create_originium_industry.item.ArtStrike.middle;

/** Hull cutters, soundings and pigment. The duration of a wake is independent of its renderer. */
final class AbyssalArts {
    private AbyssalArts() {}

    static void strike(ArtStrike c) {
        Player player = c.player();
        switch (c.art()) {
            case SILK_HOOK -> {
                var targets = c.cone(7.25, .77, 3);
                if (targets.isEmpty()) c.trail(c.aim(7.25));
                for (var mob : targets) {
                    c.trail(middle(mob));
                    if (c.physical(mob, 4)) c.pull(mob, c.center().add(c.flat().scale(1.4)), 1.15);
                }
            }
            case BREAKWATER -> {
                Vec3 tip = c.aim(8.5);
                int n = 0;
                for (var mob : RelicTargets.beam(c.level(), player, tip, .64)) {
                    if (++n > 5) break;
                    if (c.physical(mob, 10)) c.effect(mob, MobEffects.MOVEMENT_SLOWDOWN, 26, 2);
                }
                c.trail(tip);
                // Use vanilla collision for the lunge. No teleport through fences or doors.
                if (!player.isPassenger() && !player.isFallFlying() && !player.isSleeping()) {
                    double speed = Math.min(1.16, tip.distanceTo(c.eye()) * .23);
                    player.push(c.flat().x * speed, 0, c.flat().z * speed);
                    player.hurtMarked = true;
                }
            }
            case ABYSSAL_EYE -> {
                var eye = c.focus(12, .6);
                c.trail(eye);
                whirl(c, eye, false);
                c.sustain(eye, 13, 3);
            }
            case HUM -> {
                var point = c.focus(14, .51);
                c.trail(point);
                boolean heard = false;
                for (var mob : c.near(point, 2.2, 4)) heard |= c.magic(mob, 4);
                if (heard) c.friends(c.center(), 5).forEach(friend -> friend.heal(1.5f));
            }
            case REFRAIN -> {
                chorus(c);
                c.sustain(c.center(), 16, 3);
            }
            case SWAN_SONG -> {
                // Leave at least half a heart. Refuse the bargain if the caster is too weak.
                if (player.getHealth() <= 4) {
                    c.cue(c.center(), c.center(), Beat.FIZZLE);
                    return;
                }
                if (!player.isCreative()) player.setHealth(player.getHealth() - 4);
                for (var ally : c.friends(c.center(), 7)) {
                    c.effect(ally, MobEffects.DAMAGE_BOOST, 132, 0);
                    c.effect(ally, MobEffects.ABSORPTION, 132, 0);
                }
                for (var mob : c.near(c.center(), 7, 8)) c.effect(mob, MobEffects.WEAKNESS, 80, 0);
                c.trace(c.center(), c.center().add(c.flat()));
            }
            case INK_DAB -> {
                Vec3 splash = c.focus(11, .5);
                c.trail(splash);
                for (var mob : c.near(splash, 2, 4))
                    if (c.magic(mob, 3.5f)) c.effect(mob, MobEffects.MOVEMENT_SLOWDOWN, 43, 1);
            }
            case KRAKEN -> {
                Vec3 spot = c.focus(13, .5);
                c.cue(RelicTargets.emitter(player, spot, true), spot, Beat.LAUNCH);
                tentacle(c, spot, 0);
                c.sustain(spot, 14, 3);
            }
            case VANISH -> {
                c.effect(player, MobEffects.INVISIBILITY, 66, 0);
                c.effect(player, MobEffects.MOVEMENT_SPEED, 54, 1);
                for (var enemy : c.near(c.center(), 6, 10)) {
                    if (enemy instanceof Mob mob && mob.getTarget() == player) mob.setTarget(null);
                    c.effect(enemy, MobEffects.MOVEMENT_SLOWDOWN, 51, 2);
                }
                c.pulse(c.center());
            }
            case MIST -> {
                var targets = c.cone(8, .84, 6);
                if (targets.isEmpty()) c.trail(c.aim(8));
                for (var mob : targets) {
                    c.trail(middle(mob));
                    mob.clearFire();
                    if (c.magic(mob, 3)) c.effect(mob, MobEffects.WEAKNESS, 120, 0);
                }
                player.clearFire();
            }
            case AIRLOCK -> {
                var point = c.focus(13.5, .52);
                c.trail(point);
                for (var mob : c.near(point, 2.5, 5)) {
                    if (!c.magic(mob, 4.5f)) continue;
                    c.effect(mob, MobEffects.LEVITATION, 34, 0);
                    c.effect(mob, MobEffects.WEAKNESS, 150, 0);
                }
            }
            case REFRACTION -> {
                var point = c.focus(14, .5);
                var targets = c.near(point, 3.25, 6);
                boolean primed = targets.stream().anyMatch(mob -> mob.hasEffect(MobEffects.WEAKNESS)
                        || mob.hasEffect(MobEffects.LEVITATION));
                c.trail(point);
                for (var mob : targets) {
                    boolean sealed = mob.hasEffect(MobEffects.WEAKNESS) || mob.hasEffect(MobEffects.LEVITATION);
                    if (!c.magic(mob, sealed ? 10 : 5)) continue;
                    if (sealed) {
                        mob.removeEffect(MobEffects.WEAKNESS);
                        mob.removeEffect(MobEffects.LEVITATION);
                    }
                    if (primed) {
                        c.effect(mob, MobEffects.MOVEMENT_SLOWDOWN, 63, 2);
                        c.trace(point, middle(mob));
                    }
                }
            }
            case GLINT -> {
                Vec3 end = c.aim(5.25);
                var line = RelicTargets.beam(c.level(), player, end, .36);
                if (!line.isEmpty()) {
                    var foe = line.getFirst();
                    end = middle(foe);
                    if (c.physical(foe, 6)) foe.push(0, .28, 0);
                }
                c.trail(end);
            }
            case STARFALL -> {
                crosscut(c, false);
                c.sustain(c.center(), 12, 1);
            }
            case RIPOSTE -> {
                c.trace(c.center(), c.center().add(c.flat().scale(1.4)));
                c.sustain(c.center(), 12, 1);
            }
            default -> throw new IllegalArgumentException("Unknown sounding " + c.art());
        }
    }

    static void repeat(ArtStrike c, Vec3 point, int beat) {
        switch (c.art()) {
            case ABYSSAL_EYE -> whirl(c, point, beat == 3);
            case REFRAIN -> chorus(c);
            case KRAKEN -> tentacle(c, point, beat);
            case STARFALL -> crosscut(c, true);
            case RIPOSTE -> { /* Window closed without contact. */ }
            default -> throw new IllegalArgumentException("Unknown echo " + c.art());
        }
    }

    private static void whirl(ArtStrike c, Vec3 point, boolean finish) {
        c.pulse(point);
        for (var mob : c.near(point, 3.6, 7)) {
            c.magic(mob, finish ? 5 : 2);
            c.pull(mob, point, .64);
            c.effect(mob, MobEffects.MOVEMENT_SLOWDOWN, 24, 2);
        }
    }

    private static void chorus(ArtStrike c) {
        var point = c.center();
        c.pulse(point);
        int hits = 0;
        for (var mob : c.near(point, 5.5, 6)) if (c.magic(mob, 2.5f)) hits++;
        if (hits > 0) for (var friend : c.friends(point, 5.5)) friend.heal(1);
    }

    private static void tentacle(ArtStrike c, Vec3 point, int beat) {
        var targets = c.near(point, 4, 6);
        double a = beat * Math.PI * 2 / 3;
        Vec3 base = RelicTargets.limit(c.player(), point, point.add(1.45 * Math.cos(a), -.85, 1.45 * Math.sin(a)));
        if (targets.isEmpty()) {
            c.trace(base, point);
            return;
        }
        var snared = targets.get(beat % targets.size());
        if (!RelicTargets.clear(c.player(), base, snared)) base = point;
        c.trace(base, middle(snared));
        c.magic(snared, beat == 3 ? 5 : 3.5f);
        c.pull(snared, point, .33);
        c.effect(snared, MobEffects.MOVEMENT_SLOWDOWN, 24, 2);
    }

    private static void crosscut(ArtStrike c, boolean second) {
        double k = second ? -.78 : .78;
        Vec3 end = c.aim(5);
        c.cue(c.center().add(c.side().scale(k)).add(0, .55, 0), end, second ? Beat.RETURN : Beat.CONTACT);
        for (var mob : c.cone(5, .48, 4)) {
            if (second) c.magic(mob, 7);
            else c.physical(mob, 6);
        }
    }

    static void counter(ArtStrike c, LivingEntity attacker) {
        c.level().playSound(null, c.player().blockPosition(), COISounds.arm(Armament.LUCENT.sound("latch")),
                SoundSource.PLAYERS, .9f, 1.32f);
        c.cue(c.center(), middle(attacker), Beat.COUNTER);
        c.physical(attacker, 10);
        attacker.knockback(.65, c.player().getX() - attacker.getX(), c.player().getZ() - attacker.getZ());
    }
}
