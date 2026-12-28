package com.mealuet.create_originium_industry.item.animation;

import com.mealuet.create_originium_industry.item.Armament;
import com.mealuet.create_originium_industry.item.RelicArt;
import com.mealuet.create_originium_industry.item.animation.RelicStroke.Pose;
import net.minecraft.util.Mth;

import static com.mealuet.create_originium_industry.item.animation.WeaponGrip.ease;

/**
 * Grip-space choreography shared by both cameras. A sequence contains anticipation,
 * contact and follow-through, with optional second contact. Rotations are continuous
 * and deliberately unwrapped: a horizontal cut rolls its sharpened edge into the swing.
 */
public final class ArmStroke {
    private ArmStroke() {}

    record Shape(Pose idle, Pose prime, Pose drawBack, Pose cut, float swingTime) {}
    record Action(Pose wind, Pose hit, Pose exit, float settle) {}

    static Pose p(float x, float y, float z, float yaw, float pitch, float roll) {
        return new Pose(x, y, z, yaw, pitch, roll);
    }

    private static Shape stance(Armament arm) {
        return switch (arm) {
            case MARLIN -> new Shape(p(1, -5.5f, -16, 52, 21, -30), p(1.2f, -5, -16, 36, 13, 3),
                    p(3, -5, -13, 25, 8, 0), p(1, -3, -21, -3, 3, 1), 12);
            case THRENODY -> new Shape(p(1.75f, -5.25f, -16, 57, 24, -21), p(2.25f, -5, -17, 47, 39, -7),
                    p(2, -2, -14, 36, 58, 10), p(-1, -5, -18, -15, -4, 22), 15);
            case PALIMPSEST -> new Shape(p(1.6f, -5.125f, -16, 55, 25, -12), p(2, -3, -16, 45, 29, 22),
                    p(3, -3, -13, 65, 30, 56), p(-1, -4, -17, -39, 0, 77), 12);
            case ASTROLABE -> new Shape(p(1, -5.5f, -16, 52, 23, -21), p(1.8f, -4.2f, -17, 29, 19, -8),
                    p(2, -4, -14, 39, 12, -12), p(.8f, -3.8f, -20, 1, 9, 18), 12);
            case LUCENT -> new Shape(p(5.3f, -5.9f, -15.4f, 38, 38, -16), p(6, -4.5f, -16, 45, 62, -13),
                    p(7, -3, -13, 50, 26, 59), p(2.6f, -5, -17, -34, 1, 59), 9);
        };
    }

    private static Action action(RelicArt art) {
        return switch (art) {
            case SILK_HOOK -> new Action(p(3, -5, -13, 36, 3, 60), p(1, -3.5f, -20, -4, 6, 78),
                    p(4, -2, -12, 57, 30, 25), 4);
            case BREAKWATER -> new Action(p(2, -5.5f, -12.5f, 21, 10, -4), p(.7f, -3.7f, -22, 1, 5, 2),
                    p(1, -4, -20, 4, 3, -20), 4);
            case ABYSSAL_EYE -> new Action(p(2, 1, -13, 41, 78, 3), p(.8f, -2.5f, -20, 2, -9, 14),
                    p(-1, -5, -17, -45, 3, 89), 6);
            case HUM -> new Action(p(3, -5, -13, 51, 43, -17), p(1, -4, -19, 14, 12, 6),
                    p(2, -3, -16, 26, 20, 19), 3);
            case REFRAIN -> new Action(p(1, -5, -15, 58, 60, -13), p(-1, -4.5f, -16, -21, 56, 8),
                    p(1, -3, -17, 42, 37, 25), 7);
            case SWAN_SONG -> new Action(p(3, -4, -13, 52, 14, 20), p(.6f, 2, -14, 23, 85, -9),
                    p(.7f, .5f, -16, 34, 69, -12), 7);
            case INK_DAB -> new Action(p(2, -3, -14, 34, 22, 8), p(.6f, -4, -20, 3, 2, -15),
                    p(1, -3, -16, 16, 25, 0), 2.5f);
            case KRAKEN -> new Action(p(3, -3, -13, 60, 32, 38), p(-1, -4, -18, -3, -4, 55),
                    p(-2, -2, -15, -46, 17, 76), 5);
            case VANISH -> new Action(p(1, -5, -13, -41, 34, 25), p(1, -2, -16, 11, 23, 85),
                    p(2.5f, -3, -14, 85, 12, 73), 5);
            case MIST -> new Action(p(2, -5, -14, 34, 6, 0), p(1, -3.5f, -19, 8, 7, -8),
                    p(1.5f, -4, -17, -16, 8, -32), 3);
            case AIRLOCK -> new Action(p(2, -5, -15, 25, -14, 0), p(1, -4.5f, -18, 5, 16, -3),
                    p(2, -2.5f, -16, 23, 48, -9), 5);
            case REFRACTION -> new Action(p(2, -3, -13, 46, 21, -66), p(1, -3.5f, -20, 1, 7, 43),
                    p(2, -4, -16, 32, 25, 77), 5);
            case GLINT -> new Action(p(6, -7, -14, 16, -36, 5), p(3, -4, -19, 2, 11, 5),
                    p(3, -.5f, -15, -6, 67, 5), 3);
            case STARFALL -> new Action(p(7, -1, -13, 56, 44, 42), p(3, -3, -18, 1, 9, 42),
                    p(.5f, -5, -14, -51, -18, 42), 4);
            case RIPOSTE -> new Action(p(7, -5, -15, 26, 41, 32), p(6, -4.6f, -16, -39, 54, 66),
                    p(6, -4, -15, -30, 57, 68), 10);
            default -> throw new IllegalArgumentException(art.name());
        };
    }

    public static RelicStroke at(Armament arm, float age, float step, float speed, float draw, float ready,
                                 float swing, boolean backhand, float charge, RelicArt art, float tick,
                                 boolean reduced) {
        var shape = stance(arm);
        var rest = shape.idle;
        float load = ease(charge), impact = 0, weight = 0, spin = 0;
        Pose pose = rest.blend(shape.prime, load);
        if (art != null) {
            Action a = action(art);
            boolean tap = art == arm.tap;
            float split = Math.max(1.45f, art.contact - 3.2f);
            float wind = ease(tick / split);
            float strike = ease((tick - split) / (art.contact - split));
            float thru = ease((tick - art.contact) / a.settle);
            float last = art.contact + a.settle;
            pose = (tap ? rest : shape.prime).blend(a.wind, wind).blend(a.hit, strike).blend(a.exit, thru);
            impact = strike;
            if (art == RelicArt.STARFALL) {
                // The server makes the second cut twelve ticks after the first.
                float beat = tick - art.contact;
                pose = pose.blend(p(1, -1, -13, -49, 43, -44), ease((beat - 4) / 5))
                        .blend(p(4, -4, -19, 0, 9, -44), ease((beat - 9) / 3))
                        .blend(p(7, -6, -14, 47, -15, -44), ease((beat - 12) / 2.7f));
                last = art.contact + 14.7f;
                impact *= 1 - ease((beat - 2) / 5) + ease((beat - 9) / 3);
            }
            float leave = ease((tick - last) / (art.duration - last));
            pose = pose.blend(rest, leave);
            load = (tap ? .57f * wind : 1) * (1 - leave);
            weight = (tap ? wind : 1) * (1 - leave);
            spin = 360 * ease(tick / art.duration);
            impact *= 1 - leave;
        } else if (charge <= 0 && swing >= 0 && swing < shape.swingTime) {
            float progress = swing / shape.swingTime;
            float rise = ease(progress / .21f), hit = ease((progress - .21f) / .32f);
            float leave = ease((progress - .53f) / .47f);
            Pose from = backhand ? shape.cut : shape.drawBack, to = backhand ? shape.drawBack : shape.cut;
            pose = rest.blend(from, rise).blend(to, hit).blend(rest, leave);
            weight = rise * (1 - leave);
            impact = hit * (1 - leave);
        }
        float sway = reduced ? 0 : (.15f * Mth.sin(age * .09f) + .23f * speed * Mth.sin(step * .67f)) * (1 - weight);
        var stowed = p(rest.x() + 3.8f, rest.y() - 10, rest.z() + 1.4f, rest.yaw() + 26, rest.elevation() - 66, rest.roll() - 35);
        pose = p(pose.x(), pose.y() + sway - .42f * (1 - ready), pose.z(), pose.yaw(),
                pose.elevation() + 4 * sway, pose.roll()).blend(stowed, 1 - draw);
        return new RelicStroke(arm.twoHanded, draw, ready, load * draw, impact * draw, weight * draw,
                (reduced ? 0 : spin) + 86 * load - 37 * (1 - ready), reduced, art, pose);
    }
}
