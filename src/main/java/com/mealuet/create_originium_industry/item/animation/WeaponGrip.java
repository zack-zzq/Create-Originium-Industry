package com.mealuet.create_originium_industry.item.animation;

import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Right-handed coordinates in model pixels. X points to the player's right, Y up,
 * and -Z forward. Origins are at the camera or halfway between the shoulders.
 */
public record WeaponGrip(Vector3f center, Quaternionf attitude, Vector3f leading, Vector3f trailing) {
    public static final float SPACING = 5.52f;
    public static final float REACH = 8.41f;

    /** Shared aim point behind the wrist for the first-person sleeve. */
    public static Vector3f cameraElbow(int side) {
        return new Vector3f(side * 10.5f, -11.25f, .1f);
    }

    public static float ease(float value) {
        float x = Mth.clamp(value, 0, 1);
        return x * x * (3 - 2 * x);
    }

    /** The vanilla head axes for both yaw and pitch flip in the hand layer's half-turn around Z. */
    public static Quaternionf look(float yaw, float pitch) {
        return new Quaternionf().rotationY(-yaw).rotateX(-pitch);
    }

    public static Quaternionf along(float side, float yaw, float elevation, float bank) {
        return new Quaternionf().rotationY((90 - yaw * side) * Mth.DEG_TO_RAD)
                .rotateZ(elevation * Mth.DEG_TO_RAD).rotateX(bank * side * Mth.DEG_TO_RAD);
    }

    public static WeaponGrip single(Vector3f handle, Quaternionf attitude) {
        return new WeaponGrip(handle, attitude, handle, null);
    }

    /** Both hands stay on the same rigid haft even as it rolls through a cut. */
    public static WeaponGrip firstPerson(Vector3f center, Quaternionf attitude) {
        return pair(center, attitude, attitude.transform(new Vector3f(SPACING * .5f, 0, 0)));
    }

    /**
     * Each hand is one arm length from a shoulder. Offset the shoulders by
     * the two grip positions. The allowable haft centers then form a circle,
     * and the preferred stance selects the point on it facing the player’s aim.
     */
    public static WeaponGrip thirdPerson(Vector3f shoulder, Vector3f preferred, Quaternionf attitude) {
        Vector3f offset = attitude.transform(new Vector3f(SPACING * .5f, 0, 0));
        return coupled(shoulder, preferred, attitude, offset);
    }

    /** The wrists can also contact two different parts of an assembly during a reload. */
    static WeaponGrip coupled(Vector3f shoulder, Vector3f preferred, Quaternionf attitude, Vector3f offset) {
        Vector3f axis = new Vector3f(shoulder).sub(offset);
        float radius = Mth.sqrt(Math.max(0, REACH * REACH - axis.lengthSquared()));
        axis.normalize();
        Vector3f center = new Vector3f(preferred).fma(-preferred.dot(axis), axis);
        if (center.lengthSquared() < .0001f) center.set(0, 0, -1).fma(axis.z, axis);
        return pair(center.normalize(radius), attitude, offset);
    }

    private static WeaponGrip pair(Vector3f center, Quaternionf attitude, Vector3f offset) {
        return new WeaponGrip(center, attitude, new Vector3f(center).add(offset), new Vector3f(center).sub(offset));
    }

    /** Aim the unscaled vanilla cuboid from its actual shoulder pivot to the wrist. */
    public static Vector3f modelAngles(Vector3f shoulder, Vector3f wrist, int side, boolean slim) {
        var ray = new Vector3f(wrist).sub(shoulder);
        float inset = side * (slim ? .5f : 1);
        // The vanilla model basis is rotated by half a turn around Z.
        var turn = new Quaternionf().rotationTo(-inset, Mth.sqrt(REACH * REACH - inset * inset), 0,
                -ray.x, -ray.y, ray.z);
        // Extract ModelPart's ZYX order from the rotated basis. The bundled
        // JOML 1.10.5 quaternion accessor gives a different roll for oblique arms.
        var x = turn.transformPositiveX(new Vector3f());
        var y = turn.transformPositiveY(new Vector3f());
        var z = turn.transformPositiveZ(new Vector3f());
        return new Vector3f((float) Math.atan2(y.z, z.z),
                (float) Math.atan2(-x.z, Math.hypot(x.x, x.y)), (float) Math.atan2(x.y, x.x));
    }
}
