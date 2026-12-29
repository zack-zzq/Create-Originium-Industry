package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.entity.WatchlightBolt;
import com.mealuet.create_originium_industry.index.COISounds;
import com.mealuet.create_originium_industry.network.RelicImpactPayload.Beat;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

import static com.mealuet.create_originium_industry.item.ArtStrike.middle;
import static com.mealuet.create_originium_industry.item.RelicArt.*;

/** Eye rays, target caps and every secondary hit are resolved by the server. */
final class OrdnanceArts {
    private OrdnanceArts() {}

    static void strike(ArtStrike c) {
        switch (c.art()) {
            case INK_SHOT, OPENING_SHOT, DEEP_BLIND -> ink(c);
            case FIN_BOLT, NACRE -> {
                single(c, 15, c.art() == NACRE ? 6 : 5);
                if (c.art() == NACRE) c.sustain(c.center(), 17, 1);
            }
            case FIN_FAN, COBALT_RAIN -> fan(c);
            case TOXIN, CONTAGION -> venoms(c);
            case STATIC_ARC, GROUNDING, FARADAY -> induction(c);
            default -> throw new IllegalArgumentException("Unknown trigger " + c.art());
        }
    }

    private static boolean pierce(ArtStrike c, LivingEntity foe, float amount) {
        return foe.hurt(c.level().damageSources().source(WatchlightBolt.DAMAGE, c.player(), c.player()), amount);
    }

    private static LivingEntity first(ArtStrike c, Vec3 end, double margin) {
        var line = RelicTargets.beam(c.level(), c.player(), end, margin);
        return line.isEmpty() ? null : line.getFirst();
    }

    private static void single(ArtStrike c, double range, float power) {
        var end = c.aim(range);
        var foe = first(c, end, .24);
        c.trail(foe == null ? end : middle(foe));
        if (foe != null && pierce(c, foe, power)) c.effect(foe, MobEffects.MOVEMENT_SLOWDOWN, 36, 0);
    }

    private static void ink(ArtStrike c) {
        if (c.art() == INK_SHOT) {
            single(c, 21, 7);
            return;
        }
        Vec3 end = c.aim(31);
        var line = RelicTargets.beam(c.level(), c.player(), end, .17);
        if (c.art() == OPENING_SHOT) {
            if (!line.isEmpty()) {
                var foe = line.getFirst();
                end = middle(foe);
                pierce(c, foe, foe.getHealth() >= foe.getMaxHealth() * .8f ? 15 : 10);
            }
        } else {
            // The folded bipod braces a penetrating shot, stopping at the third hull.
            int n = 0;
            for (var foe : line) {
                if (pierce(c, foe, 9)) {
                    c.effect(foe, MobEffects.GLOWING, 92, 0);
                    c.effect(foe, MobEffects.WEAKNESS, 60, 0);
                    c.effect(foe, MobEffects.MOVEMENT_SLOWDOWN, 40, 1);
                }
                if (++n == 3) {
                    end = middle(foe);
                    break;
                }
            }
        }
        c.trail(end);
    }

    /** Three narrow lanes. Empty lanes leave a visible trace. A wide foe can take just one hit. */
    private static void fan(ArtStrike c) {
        boolean quill = c.art() == FIN_FAN;
        Set<LivingEntity> struck = new HashSet<>();
        for (int i : new int[]{0, -1, 1}) {
            var direction = c.forward().add(c.side().scale(i * (quill ? .29 : .19))).normalize();
            var end = RelicTargets.limit(c.player(), c.eye(), c.eye().add(direction.scale(quill ? 14 : 21)));
            var foe = first(c, end, quill ? .5 : .41);
            c.trail(foe == null ? end : middle(foe));
            if (foe == null || !struck.add(foe) || !pierce(c, foe, quill ? 6 : 5)) continue;
            if (quill) foe.knockback(.88, -direction.x, -direction.z);
            else poison(c, foe, 68);
        }
    }

    private static void poison(ArtStrike c, LivingEntity foe, int ticks) {
        // Venom-resistant enemies still suffer the chill of the cobalt solution.
        if (foe.isInvertedHealAndHarm()) c.effect(foe, MobEffects.MOVEMENT_SLOWDOWN, ticks, 1);
        else c.effect(foe, MobEffects.POISON, ticks, 0);
    }

    private static void venoms(ArtStrike c) {
        var end = c.aim(22);
        var foe = first(c, end, .21);
        c.trail(foe == null ? end : middle(foe));
        if (foe == null || !pierce(c, foe, c.art() == TOXIN ? 4 : 6)) return;
        poison(c, foe, 83);
        if (c.art() == CONTAGION) {
            var center = middle(foe);
            int spread = 0;
            for (var next : c.near(center, 4.25, 4)) {
                if (next == foe) continue;
                c.cue(center, middle(next), Beat.RETURN);
                if (c.magic(next, 3)) poison(c, next, 65);
                if (++spread == 3) break;
            }
        }
    }

    private static void shock(ArtStrike c, LivingEntity foe, float power, boolean pull) {
        boolean airborne = !foe.onGround() && !foe.isInWaterOrBubble();
        if (!c.magic(foe, power + (airborne ? 3 : 0))) return;
        if (!pull) return;
        c.effect(foe, MobEffects.MOVEMENT_SLOWDOWN, 31, 3);
        if (airborne) {
            var v = foe.getDeltaMovement();
            foe.setDeltaMovement(v.x * .4, Math.min(-.46, v.y), v.z * .4);
            foe.hurtMarked = true;
        }
    }

    private static void induction(ArtStrike c) {
        var end = c.aim(23);
        var foe = first(c, end, .33);
        if (foe != null) end = middle(foe);
        c.trail(end);
        if (c.art() == FARADAY) {
            // Move the field just clear of a collider so the burst can reach the near surface.
            if (foe == null) end = end.lerp(c.eye(), .008);
            field(c, end);
            c.sustain(end, 11, 2);
        } else if (foe != null) {
            shock(c, foe, c.art() == STATIC_ARC ? 6 : 8, c.art() == GROUNDING);
            if (c.art() == GROUNDING) {
                Set<LivingEntity> visited = new HashSet<>();
                visited.add(foe);
                for (int i = 0; i < 2; i++) {
                    var next = c.near(end, 4.75, 4).stream().filter(e -> !visited.contains(e)).findFirst().orElse(null);
                    if (next == null) break;
                    visited.add(next);
                    c.cue(end, middle(next), Beat.RETURN);
                    end = middle(next);
                    shock(c, next, 5 - i, true);
                }
            }
        }
    }

    private static void field(ArtStrike c, Vec3 point) {
        for (var foe : c.near(point, 3.5, 5)) shock(c, foe, 3, true);
        c.cue(point, point, Beat.RETURN);
    }

    static void counter(ArtStrike c, LivingEntity attacker) {
        c.cue(c.center().add(c.flat().scale(.97)), middle(attacker), Beat.COUNTER);
        c.magic(attacker, 7);
        attacker.knockback(.85, -c.flat().x, -c.flat().z);
        c.level().playSound(null, c.player().blockPosition(), COISounds.arm(Armament.LIONFISH.sound("seat")),
                SoundSource.PLAYERS, .67f, .72f);
    }

    static void repeat(ArtStrike c, Vec3 point, int beat) {
        if (c.art() == FARADAY) {
            field(c, point);
            c.level().playSound(null, BlockPos.containing(point), COISounds.arm(Armament.FULGUR.sound("latch")),
                    SoundSource.PLAYERS, .39f, .85f + beat * .23f);
        } else if (c.art() == NACRE) {
            c.cue(c.center(), c.center().add(c.flat().scale(1.24)), Beat.FIZZLE);
        }
    }
}
