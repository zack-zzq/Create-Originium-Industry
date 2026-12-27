package com.mealuet.create_originium_industry.item.animation;

import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.mealuet.create_originium_industry.item.animation.WeaponGrip.ease;

/** A bail in the hand and a weighted cage swinging on the two brass pins. */
public record LanternStroke(float draw, float step, float breath, float lift, float swing, float flame) {
    public static LanternStroke at(float age, float walk, float amount, float draw, float swing, boolean reduced) {
        float raise = ease(swing / 2) * (1 - ease((swing - 2) / 6));
        float step = reduced ? 0 : amount * Mth.sin(walk * .6662f);
        float breath = reduced ? 0 : Mth.sin(age * .088f);
        float follow = ease((swing - 1) / 2.5f) * (1 - ease((swing - 3.5f) / 5));
        float roll = reduced ? 0 : (raise - follow) * 21 + (1 - draw) * 22
                + 3 * breath + 9 * amount * Mth.sin(walk * .6662f - .83f);
        return new LanternStroke(draw, step, breath, raise, roll, reduced ? 0 : Mth.sin(age * .27f));
    }

    public WeaponGrip camera(int side, float cross) {
        float lower = 1 - draw;
        float x = Mth.lerp(cross, 12.15f, -8.4f) + 3.25f * lower;
        float y = -.73f - .8f * cross + .09f * breath + .21f * step + .95f * lift - 10 * lower;
        float z = -16.65f - 1.45f * cross - 1.15f * lift;
        var wrist = new Vector3f(side * x, y, z);
        var rotation = new Quaternionf().rotationY(side * (.27f - .61f * cross)).rotateX(.22f);
        // Grip the outer end of the bail so the lamp hangs clear of the forearm.
        var bail = new Vector3f(wrist).add(-side * 1.98f, .33f, 0);
        return new WeaponGrip(bail, rotation, wrist, null);
    }

    public WeaponGrip body(int side, Vector3f shoulder, float yaw, float pitch, float cross) {
        var gaze = WeaponGrip.look(.29f * yaw, .17f * pitch);
        var reach = gaze.transform(new Vector3f(.17f * side, -.82f + .04f * breath + .09f * step + .35f * lift, -1));
        reach.lerp(new Vector3f(-1.15f * side, -.88f + .04f * step, -1), cross);
        reach.y -= 2.1f * (1 - draw);
        var wrist = reach.normalize(WeaponGrip.REACH).add(shoulder);
        var rotation = new Quaternionf().rotationY(side * (.35f - .71f * cross)).rotateX(.15f);
        return WeaponGrip.single(wrist, rotation);
    }

    /** Slip the bail around the forearm while the palm is working the cylinder. */
    public static WeaponGrip onWrist(int side, WeaponGrip pose, Vector3f wrist, float amount) {
        if (wrist == null) return pose;
        var tilt = new Quaternionf().rotationY(-side * 1.13f).rotateX(.22f);
        var offset = new Vector3f(pose.center()).sub(pose.leading());
        var hook = offset.lerp(new Vector3f(3.1f * side, -.82f, 1.45f), amount).add(wrist);
        return new WeaponGrip(hook, new Quaternionf(pose.attitude()).slerp(tilt, amount), wrist, null);
    }
}
