package com.mealuet.create_originium_industry.item.animation;

import com.mealuet.create_originium_industry.item.Armament;
import com.mealuet.create_originium_industry.item.RelicArt;
import com.mealuet.create_originium_industry.item.animation.RelicStroke.Pose;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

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

    /** A foreshortened cuff hides the optics. Turn the display side toward the
     * eye while keeping the outer wrist away from the centre of the reticle. */
    public static WeaponGrip camera(Armament arm, RelicStroke stroke, int side, boolean both) {
        Pose pose = stroke.pose();
        float weight = stroke.draw();
        float free = 1 - stroke.recoil();
        Pose view = switch (arm) {
            case LODESTAR -> p(5.98f, -6.76f, -19.5f, 40 + 12 * free, 6, 19);
            case WAYPOINT -> p(5.2f, -7.125f, -22.25f, 29 + 9 * free, 4, 13);
            case SAFFRON -> p(7.75f, .25f, -21.62f, -21, -42, 54);
            case PETREL -> p(6.75f, -5.25f, -18.625f, 53, 25, 26);
            default -> null;
        };
        if (view == null) return stroke.camera(side, both);
        float contact = switch (arm) {
            case WAYPOINT -> .82f;
            case SAFFRON -> .53f;
            case LODESTAR -> .52f;
            default -> .16f;
        };
        Pose adjusted = pose.blend(view, weight * (contact + (.92f - contact) * free) * (1 - .55f * stroke.motion() * free));
        return WeaponGrip.single(new Vector3f(side * adjusted.x(), adjusted.y(), adjusted.z()),
                WeaponGrip.along(side, adjusted.yaw(), adjusted.elevation(), adjusted.roll()));
    }

    private static Shape stance(Armament arm) {
        return switch (arm) {
            case INKFALL, LIONFISH, DARTFROG, FULGUR -> throw new IllegalArgumentException("Use the trigger stroke");
            case MARLIN -> new Shape(p(1, -5.5f, -16, 52, 21, -30), p(1.2f, -5, -16, 36, 13, 3),
                    p(3, -5, -13, 25, 8, 0), p(1, -3, -21, -3, 3, 1), 12);
            case THRENODY -> new Shape(p(1.75f, -5.25f, -16, 57, 24, -21), p(2.25f, -5, -17, 47, 39, -7),
                    p(2, -2, -14, 36, 58, 10), p(-1, -5, -18, -15, -4, 22), 15);
            case PALIMPSEST -> new Shape(p(1.6f, -5.125f, -16, 55, 25, -12), p(2, -3, -16, 45, 29, 22),
                    p(3, -3, -13, 65, 30, 56), p(-1, -4, -17, -39, 0, 77), 12);
            case ASTROLABE -> new Shape(p(1, -5.5f, -16, 52, 23, -21), p(1.8f, -4.2f, -17, 29, 19, -8),
                    p(2, -4, -14, 39, 12, -12), p(.8f, -3.8f, -20, 1, 9, 18), 12);
            case DESTREZA -> new Shape(p(5, -5.76f, -16, 36, 31, -24), p(5.0f, -4, -16, 27, 46, 34),
                    p(7.25f, -1, -12.5f, 51, 40, 54), p(2, -5, -17, -31, -11, 54), 10);
            case LODESTAR -> new Shape(p(5.625f, -5.5f, -14, 21, 10, -26), p(4, -4.125f, -16, 11, 16, 1),
                    p(6, -5, -11, 38, 20, -12), p(1.75f, -3, -19, -8, 7, 9), 9);
            case PETREL -> new Shape(p(5.75f, -5.625f, -15.75f, 33, 39, -13), p(6, -4.5f, -15.5f, 37, 56, 24),
                    p(6, -3, -13, 38, 63, -11), p(4, -5, -18, -13, -7, 13), 10);
            case UNDERTIDE -> new Shape(p(1, -4.9375f, -15.25f, 54, 22, -47), p(2, -4.25f, -14, 73, 30, -61),
                    p(2, -4, -13, 64, 16, 88), p(-1.7f, -4, -16, -54, 8, 88), 15);
            case EVENTIDE -> new Shape(p(1, -5.5f, -16.125f, 56, 23, -23), p(2, -4, -14.5f, 48, 33, 15),
                    p(3, -3, -13, 48, 55, 5), p(-2, -5, -16.375f, -27, 5, 34), 12);
            case SAFFRON -> new Shape(p(6.5f, -.47f, -16.5f, 12, -61, 82), p(6, 1, -18, 13, -48, 73),
                    p(7, 0, -14, 55, -44, 66), p(3, -2, -18, -15, -14, 74), 10);
            case WAYPOINT -> new Shape(p(5.75f, -5.67f, -15, 14, 6, -14), p(5, -4.33f, -16, 10, 13, -5),
                    p(6, -4.625f, -12, 26, 12, 0), p(2.625f, -3, -19, -6, 3, -9), 10);
            case HAVEN -> new Shape(p(6.125f, -5.625f, -16.25f, 38, 41, -19), p(5, -3, -15, 33, 68, 2),
                    p(6, -4, -13, 50, 36, 11), p(3, -5, -17, -6, -5, 18), 11);
            case LETHE -> new Shape(p(5.25f, -5.5f, -15, 42, 37, -19), p(5.5f, -3.5f, -15, 39, 62, -11),
                    p(7, -3, -13, 30, 47, -4), p(4, -4, -18, -12, -5, 19), 11);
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
            case GILDED_THORN -> new Action(p(7, -5, -12, 26, -9, 34), p(3, -3, -19, -6, 6, 23),
                    p(5, -4, -15, 0, 28, -19), 3);
            case GOLDEN_RULE -> new Action(p(7, -3, -13, 65, 24, 75), p(3, -4, -17, 0, 9, 91),
                    p(.5f, -4, -16, -57, 7, 88), 4);
            case BRIAR_CROWN -> new Action(p(6, -6, -13, 37, 27, 40), p(4, -4, -17, -30, 37, 83),
                    p(5, -3, -15, -42, 41, 76), 12);
            case QUICK_SILVER -> new Action(p(6, -4, -13, 30, 3, -55), p(3, -4, -18, -4, 14, 23),
                    p(4, -4, -15, 11, 20, -13), 3);
            case EPHEMERIS -> new Action(p(5, -5, -14, 32, 8, -33), p(3, -2, -17, 1, 47, -8),
                    p(5, -.6f, -16, 30, 62, 22), 6);
            case WHITE_BLADE -> new Action(p(7, -3, -12, 45, 35, 56), p(3, -4, -20, -3, 8, 65),
                    p(2, -5, -17, -37, 9, 76), 5);
            case PLUME -> new Action(p(7, -4, -13, 40, 54, 6), p(4, -4, -18, 12, 12, -4),
                    p(6, -3, -15, 27, 32, -26), 4);
            case TAILWIND -> new Action(p(7, -4.875f, -12, 34, 11, -41), p(2, -3, -21, -4, 6, 0),
                    p(2, -4, -19, -21, 14, 22), 4);
            case LEEWARD -> new Action(p(7, -3, -13, 55, 48, 26), p(5, -4, -16, -32, 23, 73),
                    p(4, -5, -16, -43, 34, 94), 9);
            case REAP -> new Action(p(3, -4, -13, 79, 10, 91), p(.7f, -4, -17, 12, 8, 91),
                    p(-2, -4, -14, -71, 12, 91), 4);
            case SECOND_TIDE -> new Action(p(2, -6, -16, 28, -27, 19), p(1, -3, -18, 3, 28, 14),
                    p(2, -1, -13, 35, 80, 18), 4.5f);
            case BACKFLOW -> new Action(p(3, -4, -12, 74, 24, 73), p(1, -3, -18, 12, 15, 87),
                    p(-2, -4, -14, -58, 4, 91), 5);
            case STASIS -> new Action(p(2, -3, -13, 46, 43, -23), p(.6f, -4, -19, 6, 14, -3),
                    p(2, -4, -16, 27, 16, 12), 3);
            case HOURGLASS -> new Action(p(3, -3, -14, 44, 53, -36), p(1, -4, -18, 12, 11, 67),
                    p(-1, -4, -16, -24, 23, 97), 5);
            case NIGHTFALL -> new Action(p(2, 0, -14, 22, 79, 13), p(1, -6, -16, 8, -22, -11),
                    p(-1, -5.5f, -16, -13, -6, -57), 6);
            case INCENSE -> new Action(p(8, 0, -13, 52, -52, 82), p(5, -1, -17, 3, -25, 89),
                    p(4, 0, -16, -21, -53, 71), 4);
            case BENEDICTION -> new Action(p(8, -2, -13, 24, -58, 60), p(4, 1, -19, 1, -19, 83),
                    p(4, 1, -17, 12, -45, 97), 8);
            case EMBERS -> new Action(p(2, 0, -13, -46, -41, 94), p(4, 1, -18, 9, -14, 70),
                    p(7, -1, -15, 54, -28, 51), 4);
            case SURVEY -> new Action(p(6, -6, -13, 22, -9, -17), p(4, -4, -18, 9, 2, -31),
                    p(5, -5, -16, 22, 16, -21), 4);
            case TRIANGULATE -> new Action(p(5, -5, -13, 29, 16, 4), p(4, -3, -17, 8, 27, -8),
                    p(3, -4, -16, -2, 16, -21), 6);
            case RENDEZVOUS -> new Action(p(6, -4, -14, 42, 14, -4), p(2, -3, -18, -6, 3, 19),
                    p(6, -5, -12, 37, 26, -36), 5);
            case GUIDING_LIGHT -> new Action(p(7, -4, -13, 47, 29, 18), p(4, -4, -18, 11, 14, 4),
                    p(5, -5, -16, 28, 28, -6), 4);
            case SUNBREAK -> new Action(p(7, -5, -14, 55, 40, 5), p(4, 1, -15, 25, 84, -5),
                    p(4, 0, -14, 27, 81, 32), 9);
            case SAFE_HARBOUR -> new Action(p(6, -4, -14, 66, 44, -17), p(6, -1, -16, 43, 68, 25),
                    p(6, 0, -15, 50, 72, -21), 10);
            case DRIZZLE -> new Action(p(6, -4, -14, 48, 34, 3), p(4, -4, -17, 9, 14, -17),
                    p(4, -4, -15, -14, 36, -32), 4);
            case SLOW_RAIN -> new Action(p(6, -6, -13, 54, 39, -6), p(5, 0, -14, 33, 74, 21),
                    p(5, -.5f, -15, 31, 80, -12), 9);
            case LULLABY -> new Action(p(7, -3, -14, 60, 43, -18), p(4, -1, -16, 14, 63, 41),
                    p(5, -2, -16, -24, 64, 83), 8);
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
            if (art == RelicArt.BACKFLOW) {
                float beat = tick - art.contact;
                pose = pose.blend(p(-2, -5, -13, -72, 8, 88), ease((beat - 5) / 5))
                        .blend(p(1, -4, -17, -6, 11, 90), ease((beat - 10) / 3))
                        .blend(p(3, -3, -14, 72, 17, 90), ease((beat - 13) / 3));
                last = art.contact + 16;
                impact *= 1 - ease((beat - 3) / 5) + ease((beat - 10) / 3);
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
