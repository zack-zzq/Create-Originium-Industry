package com.mealuet.create_originium_industry.item.animation;

import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.mealuet.create_originium_industry.item.animation.WeaponGrip.ease;

/** The spring compresses on the downstroke, then the winding gear settles. */
public record TideStroke(float draw, float recovery, float wind, float sweep, float follow,
                         float breath, float step, boolean reducedMotion) {
    public static TideStroke at(float age, float walk, float amount, float draw, float recovery,
                                float sinceSwing, boolean reduced) {
        float wind = ease(sinceSwing / 1.85f) * (1 - ease((sinceSwing - 1.85f) / 2.7f));
        float sweep = ease((sinceSwing - 1.85f) / 4.7f) * (1 - ease((sinceSwing - 7.5f) / 8));
        float follow = ease((sinceSwing - 4.4f) / 3.25f) * (1 - ease((sinceSwing - 8) / 6));
        return new TideStroke(draw, recovery, wind, sweep, follow,
                reduced ? 0 : Mth.sin(.084f * age), reduced ? 0 : amount * Mth.sin(walk * .6662f),
                reduced);
    }

    public WeaponGrip camera(int side, boolean both) {
        float lower = 1 - draw;
        float strength = reducedMotion ? .44f : 1;
        float x = .35f + (.9f * wind - 2.1f * sweep) * strength + 4.9f * lower + (both ? 0 : 4.3f);
        float y = -4.95f + .11f * breath + .14f * step - .56f * (1 - recovery)
                + (.87f * wind + 1.06f * sweep - 1.35f * follow) * strength - 8 * lower;
        float z = -13.8f + (1.04f * wind - 2.8f * sweep + 1.1f * follow) * strength + .8f * lower;
        var center = new Vector3f(side * x, y, z);
        var rotation = WeaponGrip.along(side, 65 + (15 * wind - 126 * sweep) * strength + 13 * lower,
                22 + (29 * wind - 39 * sweep) * strength - 29 * lower + .85f * breath,
                -14 + (32 * wind - 61 * sweep + 25 * follow) * strength - 43 * lower);
        return both ? WeaponGrip.firstPerson(center, rotation) : WeaponGrip.single(center, rotation);
    }

    public WeaponGrip body(int side, Vector3f shoulder, float yaw, float pitch, boolean both) {
        float lower = 1 - draw;
        float turn = Mth.clamp(yaw, -1.24f, 1.24f);
        float tilt = Mth.clamp(pitch, -1.15f, 1.15f);
        float facing = .46f + .46f * sweep;
        Quaternionf aim = new Quaternionf().rotationY(turn * facing).rotateX(-tilt * facing);
        var rotation = aim.mul(WeaponGrip.along(side, 38 + 34 * wind - 102 * sweep + 21 * lower,
                37 + 29 * wind - 53 * sweep - 48 * lower + breath + 3 * step, 9 + 27 * wind - 94 * sweep
                        + 20 * follow - 35 * lower), new Quaternionf());
        var preference = aim.transform(new Vector3f(side * (.22f + .6f * wind - .58f * sweep),
                -.52f + .68f * wind + .36f * sweep - .39f * follow - 1.2f * lower
                        + .018f * breath + .08f * step, -1));
        if (both) return WeaponGrip.thirdPerson(shoulder, preference, rotation);
        preference.y -= .65f;
        return WeaponGrip.single(preference.normalize(WeaponGrip.REACH).add(shoulder), rotation);
    }

    public float gearDegrees() {
        return -135 * (1 - recovery) + (reducedMotion ? 0 : 6 * follow - 8 * wind);
    }

    public float compression() {
        return .81f * (1 - recovery) + .48f * sweep - .15f * follow;
    }
}
