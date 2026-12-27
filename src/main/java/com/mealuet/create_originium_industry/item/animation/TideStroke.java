package com.mealuet.create_originium_industry.item.animation;

import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.mealuet.create_originium_industry.item.animation.WeaponGrip.ease;

/** Bring the edge into line before accelerating. Recover through a separate low guard. */
public record TideStroke(float draw, float recovery, float cut, float arc, float low,
                         float breath, float step, boolean reducedMotion) {
    public static TideStroke at(float age, float walk, float amount, float draw, float recovery,
                                float sinceSwing, boolean reduced) {
        float cut = ease(sinceSwing / 1.85f) * (1 - ease((sinceSwing - 7) / 4.3f));
        float arc = ease((sinceSwing - 1.85f) / 4.65f);
        float low = ease((sinceSwing - 7) / 3.6f) * (1 - ease((sinceSwing - 10.6f) / 6));
        return new TideStroke(draw, recovery, cut * draw, arc, low * draw,
                reduced ? 0 : Mth.sin(.084f * age), reduced ? 0 : amount * Mth.sin(walk * .6662f),
                reduced);
    }

    /**
     * The blade runs along local X, with bevels at ±Y and the broad faces at ±Z.
     * Use one fixed cutting plane through contact. As arc advances, the change
     * in the blade direction is exactly along -Y, regardless of hand or gaze.
     */
    private static Quaternionf plane(int side, float diagonal, float lift) {
        return new Quaternionf().rotationX(lift * Mth.DEG_TO_RAD)
                .rotateZ(-side * diagonal * Mth.DEG_TO_RAD).rotateY(Mth.HALF_PI);
    }

    public WeaponGrip camera(int side, boolean both) {
        float lower = 1 - draw;
        float x = .35f + 4.9f * lower + (both ? 0 : 4.3f);
        float y = -4.95f + .11f * breath + .14f * step - .56f * (1 - recovery) - 8 * lower;
        var center = new Vector3f(side * x, y, -13.8f + .8f * lower);
        var rotation = WeaponGrip.along(side, 65 + 13 * lower, 22 - 29 * lower + .85f * breath, -14 - 43 * lower);
        if (low > 0 && !reducedMotion) {
            center.lerp(new Vector3f((x + 1.8f) * side, -6.4f, -13.8f), low);
            rotation.slerp(WeaponGrip.along(side, -42, 4, 9), low);
        }
        if (cut > 0) {
            float scale = reducedMotion ? .46f : 1;
            float angle = (60 - 118 * arc) * scale * Mth.DEG_TO_RAD;
            var plane = plane(side, 64, 19);
            var path = new Vector3f((Mth.cos(angle) - .62f) * 6.1f * scale, 1.4f * Mth.sin(angle), 0);
            plane.transform(path).add((both ? 3.05f : 4.6f) * side, -5.55f, -14.85f);
            center.lerp(path, cut);
            rotation.slerp(plane.rotateZ(angle), cut);
        }
        return both ? WeaponGrip.firstPerson(center, rotation) : WeaponGrip.single(center, rotation);
    }

    public WeaponGrip body(int side, Vector3f shoulder, float yaw, float pitch, boolean both) {
        float lower = 1 - draw;
        float turn = Mth.clamp(yaw, -1.24f, 1.24f);
        float tilt = Mth.clamp(pitch, -1.15f, 1.15f);
        var aim = WeaponGrip.look(turn * .46f, tilt * .46f);
        var rotation = aim.mul(WeaponGrip.along(side, 38 + 21 * lower, 37 - 48 * lower + breath + 3 * step,
                9 - 35 * lower), new Quaternionf());
        var preference = aim.transform(new Vector3f(side * .22f, -.52f - 1.2f * lower
                + .018f * breath + .08f * step, -1));
        if (low > 0) {
            preference.lerp(aim.transform(new Vector3f(.16f * side, -.76f, -1)), low);
            rotation.slerp(aim.mul(WeaponGrip.along(side, 4, -27, 14)), low);
        }
        if (cut > 0) {
            var look = WeaponGrip.look(turn, tilt);
            float angle = (71 - 132 * arc) * Mth.DEG_TO_RAD;
            var plane = look.mul(plane(side, 47, -4), new Quaternionf());
            var path = sweep(side, angle);
            var stroke = plane.rotateZ(angle, new Quaternionf());
            if (both) {
                // The two fixed arm lengths also move the haft. Roll the bevel to
                // follow the resulting tangent at the middle of the cutting edge.
                var here = WeaponGrip.thirdPerson(shoulder, path, stroke).center();
                float next = angle + .01f;
                var drift = WeaponGrip.thirdPerson(shoulder, sweep(side, next), plane.rotateZ(next))
                        .center().sub(here).mul(100);
                float roll = (float) Math.atan2(drift.dot(stroke.transformPositiveZ(new Vector3f())),
                        23 + drift.dot(stroke.transformPositiveY(new Vector3f())));
                stroke.rotateX(roll);
            }
            preference.lerp(path, cut);
            rotation.slerp(stroke, cut);
        }
        if (both) return WeaponGrip.thirdPerson(shoulder, preference, rotation);
        preference.y -= .65f;
        return WeaponGrip.single(preference.normalize(WeaponGrip.REACH).add(shoulder), rotation);
    }

    private static Vector3f sweep(int side, float angle) {
        float s = Mth.sin(angle);
        return new Vector3f(.12f * side * s, -.15f + .36f * s, -1);
    }

    public float gearDegrees() {
        return -135 * (1 - recovery) + (reducedMotion ? 0 : 6 * low - 8 * cut * (1 - arc));
    }

    public float compression() {
        return .81f * (1 - recovery) + cut * (.63f * arc - .15f);
    }
}
