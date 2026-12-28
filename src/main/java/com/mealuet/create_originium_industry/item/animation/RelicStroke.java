package com.mealuet.create_originium_industry.item.animation;

import com.mealuet.create_originium_industry.item.Armament;
import com.mealuet.create_originium_industry.item.RelicArt;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.mealuet.create_originium_industry.item.animation.WeaponGrip.ease;

/**
 * Both cameras follow the same keyframes. Locations are in model pixels, relative to
 * the camera. The third-person pass projects their direction onto the two arm spheres.
 * An anchor's honed faces are ±Y. Stand them upright for the plunge and roll them onto
 * the horizontal cutting plane before swinging sideways.
 */
public record RelicStroke(boolean heavy, float draw, float ready, float load, float recoil, float motion,
                          float axle, boolean reduced, RelicArt art, Pose pose) {
    public record Pose(float x, float y, float z, float yaw, float elevation, float roll) {
        Pose blend(Pose to, float amount) {
            return new Pose(Mth.lerp(amount, x, to.x), Mth.lerp(amount, y, to.y), Mth.lerp(amount, z, to.z),
                    Mth.lerp(amount, yaw, to.yaw), Mth.lerp(amount, elevation, to.elevation),
                    Mth.lerp(amount, roll, to.roll));
        }
    }

    public static RelicStroke at(boolean heavy, float age, float walk, float amount, float draw, float ready,
                                 float swing, boolean backhand, float charge, RelicArt art, float elapsed,
                                 boolean reduced) {
        float breath = reduced ? 0 : Mth.sin(age * .083f);
        float step = reduced ? 0 : amount * Mth.sin(.6662f * walk);
        float lower = 1 - draw;
        var rest = heavy ? new Pose(.98f, -5.28f, -15.45f, 58, 24, -36)
                : new Pose(5.6f, -6.04f, -15.25f, 34, 47, 95);
        var hold = heavy ? new Pose(2.31f, -5.6f, -16.5f, 53, 33, -33)
                : new Pose(6.57f, -5.67f, -15.95f, 39, 44, 102);
        float load = ease(charge);
        float recoil = 0;
        float motion = 0;
        float axle = 0;
        Pose action = rest.blend(hold, load);
        if (art != null) {
            float contact = art.contact;
            float wind = Math.max(1, contact - 2.7f);
            float hit = ease((elapsed - wind) / (contact - wind));
            float finish = ease((elapsed - contact) / 3.3f);
            float release = ease((elapsed - contact - 3) / (art.duration - contact - 3));
            boolean tap = art == RelicArt.UNDERTOW || art == RelicArt.FIRST_LIGHT;
            Pose start = tap ? rest : hold;
            Pose pull;
            Pose touch;
            Pose follow;
            switch (art) {
                case UNDERTOW -> {
                    pull = new Pose(3, -4, -11, 32, 8, 61);
                    touch = new Pose(.86f, -2.8f, -19.7f, 1, 12, 71);
                    follow = new Pose(4.35f, -5.8f, -10.87f, 49, 11, 84);
                }
                case SOUNDING -> {
                    pull = new Pose(2.25f, 1.85f, -13, 12, 88, 0);
                    touch = new Pose(1.65f, -5.1f, -17.6f, 2, -18, 0);
                    follow = new Pose(1.8f, -5.22f, -15, 12, -14, 0);
                }
                case MAELSTROM -> {
                    pull = new Pose(3.6f, -4.2f, -11.9f, 86, 4, 90);
                    touch = new Pose(.78f, -3.3f, -17.2f, -3, 4, 90);
                    follow = new Pose(-2, -4.4f, -13, -81, 4, 90);
                }
                case FIRST_LIGHT -> {
                    pull = new Pose(7, -5, -12, 23, 45, 54);
                    touch = new Pose(4.65f, -5.1f, -17.8f, 22, -7, 38);
                    follow = new Pose(5.45f, -5.3f, -14.5f, 25, 13, 68);
                }
                case MERIDIAN -> {
                    pull = new Pose(6.3f, -4.8f, -12.2f, 26, 42, 96);
                    touch = new Pose(4.55f, -5.05f, -18.75f, 25, -8, 52);
                    follow = new Pose(5.6f, -5.45f, -13.95f, 29, 16, 78);
                }
                case VIGIL -> {
                    pull = new Pose(5.72f, -6.52f, -12.4f, -22, 4, 71);
                    touch = new Pose(5.45f, .43f, -15.8f, 8, 75, 63);
                    follow = new Pose(6.9f, .2f, -15.2f, 16, 84, 40);
                }
                default -> throw new IllegalArgumentException(art.name());
            }
            // A continuous sweep carries the open jaws through contact. The anchor
            // never stalls in the middle of the arc to wait for a second keyframe.
            float windup = ease(elapsed / wind);
            action = start.blend(pull, windup);
            if (art == RelicArt.MAELSTROM) {
                float cut = ease((elapsed - wind) / (2 * (contact - wind)));
                float press = 4 * cut * (1 - cut);
                var path = pull.blend(follow, cut);
                action = action.blend(new Pose(Mth.lerp(press, path.x, touch.x), Mth.lerp(press, path.y, touch.y),
                        Mth.lerp(press, path.z, touch.z), path.yaw, path.elevation, path.roll), windup);
            } else {
                action = action.blend(touch, hit).blend(follow, finish);
            }
            action = action.blend(rest, release);
            load = (tap ? windup : 1) * (1 - release);
            recoil = hit * (1 - release);
            motion = (tap ? windup : 1) * (1 - release);
            axle = reduced ? 0 : (heavy ? -360 : 360) * ease(elapsed / art.duration);
        } else if (charge <= 0 && swing >= 0 && swing < (heavy ? 16 : 10)) {
            float weight = ease(swing / (heavy ? 2.1f : 1.5f));
            float cut = ease((swing - (heavy ? 2.1f : 1.5f)) / (heavy ? 5 : 3.2f));
            float leave = ease((swing - (heavy ? 7.1f : 4.7f)) / (heavy ? 8.9f : 5.3f));
            float side = backhand ? -1 : 1;
            if (heavy) {
                action = rest.blend(new Pose(2.8f * side, -4.62f, -12.7f, 65 * side, 14, 90),
                        weight).blend(new Pose(-1.8f * side, -5.1f, -14.6f, -58 * side, 14, 90), cut);
            } else {
                action = rest.blend(new Pose(7.3f, -3, -12.75f, 26, 56, 3), weight)
                        .blend(new Pose(3.23f, -5.2f, -16.4f, -31, -8, 40), cut);
            }
            action = action.blend(rest, leave);
            recoil = cut * (1 - leave);
            motion = weight * (1 - leave);
            axle = 90 * recoil;
        }

        Pose stowed = new Pose(rest.x + 4.15f, rest.y - 9.5f, rest.z + 1, rest.yaw + 18,
                rest.elevation - 62, rest.roll - 42);
        float bob = (.13f * breath + .21f * step - .38f * (1 - ready)) * (1 - motion);
        action = new Pose(action.x, action.y + bob, action.z, action.yaw,
                action.elevation + bob * 5, action.roll).blend(stowed, lower);
        return new RelicStroke(heavy, draw, ready, load * draw, recoil * draw, motion * draw,
                axle + 90 * load - 45 * (1 - ready), reduced, art, action);
    }

    public WeaponGrip camera(int side, boolean both) {
        Pose p = pose;
        if (reduced) {
            Pose quiet = heavy ? new Pose(1.2f, -5.45f, -14.8f, 54, 22, -32)
                    : new Pose(6.3f, -5.5f, -14.75f, 31, 41, 90);
            p = quiet.blend(p, 1 - draw * .5f);
        }
        float x = p.x + (heavy && !both ? 3.5f : 0);
        var center = new Vector3f(side * x, p.y, p.z);
        var rotation = WeaponGrip.along(side, p.yaw, p.elevation, p.roll);
        return heavy && both ? WeaponGrip.firstPerson(center, rotation) : WeaponGrip.single(center, rotation);
    }

    /** A transverse towing eye clears the torso during a throw. */
    public float fold() {
        return heavy ? ease((73 - Math.abs(pose.yaw)) / 32) : 0;
    }

    public WeaponGrip body(int side, Vector3f shoulder, float yaw, float pitch, boolean both) {
        float aim = .42f + .58f * Math.max(load, motion);
        // A charged plunge lands on the deck even while looking down.
        if (art == RelicArt.SOUNDING) pitch *= 1 - recoil;
        Quaternionf view = WeaponGrip.look(Mth.clamp(yaw, -1.24f, 1.24f) * aim,
                Mth.clamp(pitch, -1.15f, 1.15f) * aim);
        // A prism points away from the forearm. In the body view the shoulder is below
        // the eyes, so drop the wrist and lift the lens to meet the same outgoing ray.
        float focus = art == RelicArt.FIRST_LIGHT || art == RelicArt.MERIDIAN ? recoil : 0;
        float x = heavy ? pose.x * .11f : (pose.x - 5.5f) * .165f;
        float y = (pose.y + 2.3f - 2.15f * focus) * .19f;
        var reach = view.transform(new Vector3f(x * side, y, Math.min(-.62f, (pose.z + 6) / 8.2f)));
        float rotation = heavy ? pose.roll * (.32f + .68f * motion) : pose.roll * .22f;
        if (Armament.of(art) != null) rotation = Mth.lerp(motion, rotation, pose.roll);
        float carry = heavy ? 9 * (1 - motion) * (1 - load) : 0;
        var angle = view.mul(WeaponGrip.along(side, pose.yaw + carry - 9 * focus, pose.elevation + 24 * focus, rotation));
        if (heavy && both) return WeaponGrip.thirdPerson(shoulder, reach, angle);
        return WeaponGrip.single(reach.normalize(WeaponGrip.REACH).add(shoulder), angle);
    }
}
