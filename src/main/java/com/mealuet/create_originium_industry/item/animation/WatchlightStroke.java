package com.mealuet.create_originium_industry.item.animation;

import com.mealuet.create_originium_industry.item.WatchlightCylinder;
import com.mealuet.create_originium_industry.item.WatchlightItem;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.mealuet.create_originium_industry.item.animation.WeaponGrip.ease;

/** The firing and loading clocks advance independently of frame rate and item wear. */
public record WatchlightStroke(float draw, float focus, float load, float latch, float shot, float bash, float breath,
                               float step, WatchlightCylinder cylinder, int incoming, boolean reduced) {
    public static WatchlightStroke at(float age, float walk, float amount, float draw, float use,
                                       float load, float latch, float shot, float swing, WatchlightCylinder cylinder,
                                       int incoming, boolean reduced) {
        float jab = ease(swing / 2.25f) * (1 - ease((swing - 2.25f) / 5));
        return new WatchlightStroke(draw, ease(use / WatchlightItem.FOCUS_TICKS), load, latch, shot, jab,
                reduced ? 0 : Mth.sin(age * .085f), reduced ? 0 : amount * Mth.sin(walk * .6662f),
                cylinder, incoming, reduced);
    }

    public float lift() {
        // Hip fire kicks from the current stance without snapping into the sights.
        return focus;
    }

    public float recoil() {
        return ease(shot / 1.2f) * (1 - ease((shot - 1.2f) / 5.6f));
    }

    public float cock() {
        return Math.max(focus * ease(shot), 1 - ease(shot / .85f));
    }

    public float open() {
        return ease(latch) * ease((load - 3) / 6) * (1 - ease((load - 26) / 6));
    }

    public float tip() {
        return ease(latch) * ease(load / 7) * (1 - ease((load - 28) / 8));
    }

    public float eject() {
        return ease((load - 9) / 6);
    }

    public float insert() {
        return ease((load - 19.5f) / 4.5f);
    }

    public float extractor() {
        return ease(latch) * ease((load - 8) / 2.5f) * (1 - ease((load - 12) / 4));
    }

    /** Present the next chamber after ignition. Rewind the empty spindle before loading. */
    public float degrees() {
        if (load > 0 && !cylinder.empty()) {
            // The live rounds stay in their bores. Renumber the sixfold-symmetric spindle after ejection.
            return load < 16 ? -60 * cylinder.spent() : 0;
        }
        float index = cylinder.spent() - (1 - ease((shot - .5f) / 4.5f));
        return -60 * index * (1 - ease(latch) * ease((load - 12) / 6));
    }

    public boolean inLoader(int slot) {
        return load >= 16 && slot >= cylinder.remaining() && slot < incoming;
    }

    public boolean ejecting(int slot) {
        return load < 16 && slot < cylinder.spent();
    }

    public WeaponGrip camera(int side) {
        return camera(side, null);
    }

    public WeaponGrip camera(int side, Vector3f support) {
        float lower = 1 - draw;
        float aim = lift();
        float kick = recoil() * (reduced ? .46f : 1);
        // Sight line along -Z. Leave a sliver of daylight between the bead and the crosshair.
        float x = 6.2f * (1 - aim) - 1.54f * tip() + 2 * lower - .9f * bash;
        float y = -5.85f + .25f * aim + .47f * kick + 1.13f * tip() - 8 * lower + .75f * bash
                + (.11f * breath + .19f * step) * (1 - aim);
        float z = -12.7f - .75f * aim + 1.65f * kick - .8f * tip() - 2.8f * bash;
        var hand = new Vector3f(side * x, y, z);
        var rotation = WeaponGrip.along(side, -23 * (1 - aim)
                + (37 + 35 * ease((load - 12) / 7)) * tip() + 32 * lower - 18 * bash,
                6 * (1 - aim) + 19 * kick + 20 * tip() - 17 * ease((load - 12) / 7) * tip() - 47 * lower - 23 * bash,
                -7 * (1 - aim) + 22 * tip() + 4 * kick - 34 * bash);
        return new WatchlightReload(this, side).camera(WeaponGrip.single(hand, rotation), support);
    }

    public WeaponGrip body(int side, Vector3f shoulder, float yaw, float pitch) {
        return body(side, shoulder, yaw, pitch, null);
    }

    public WeaponGrip body(int side, Vector3f shoulder, float yaw, float pitch, Vector3f support) {
        float lower = 1 - draw;
        float up = lift();
        float kick = recoil();
        var gaze = WeaponGrip.look(yaw * (.38f + .62f * up), pitch * (.4f + .6f * up));
        var direction = gaze.transform(new Vector3f(side * (.12f - .49f * up + .14f * tip() - .34f * bash),
                -.53f + .68f * up + .28f * kick + .62f * tip() - 1.64f * lower + .22f * bash
                        + (.018f * breath + .065f * step) * (1 - up), -1));
        float swingOut = -8 + 58 * ease((load - 12) / 7) - 55 * ease((load - 26) / 5);
        var controlled = gaze.slerp(new Quaternionf(), tip());
        var rotation = controlled.mul(WeaponGrip.along(side, -6 * (1 - up)
                + swingOut * tip() - 29 * bash,
                -17 + 17 * up + 22 * kick + 61 * tip() - 55 * ease((load - 12) / 7) * tip() - 49 * lower - 6 * bash,
                4 - 4 * up - 9 * tip() + 7 * kick - 29 * bash));
        var grip = WeaponGrip.single(direction.normalize(WeaponGrip.REACH).add(shoulder), rotation);
        return new WatchlightReload(this, side).body(grip, shoulder, support);
    }
}
