package com.mealuet.create_originium_industry.item.animation;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

import static com.mealuet.create_originium_industry.item.animation.WeaponGrip.REACH;
import static com.mealuet.create_originium_industry.item.animation.WeaponGrip.ease;

/** A single gun-space path for the free wrist, the speedloader and its cartridges. */
public record WatchlightReload(WatchlightStroke stroke, int side) {
    public float assist() {
        return ease(stroke.latch()) * ease(stroke.load() / 4) * (1 - ease((stroke.load() - 31) / 4));
    }

    /** Slide the gun up in the firing hand so the exposed chambers clear the thumb. */
    public Vector3f mount() {
        return new Vector3f(.55f, 1.34f, 0).mul(stroke.tip());
    }

    public float hinge() {
        return -side * 66 * stroke.open();
    }

    public float withdraw() {
        return ease((stroke.load() - 24) / 3);
    }

    /** Move up from the belt, align with the spindle, then push straight in. */
    public Vector3f feed() {
        float pickup = 1 - ease((stroke.load() - 15.5f) / 4);
        return new Vector3f(-3.6f * (1 - stroke.insert()), -4.1f * pickup, -side * 2.15f * pickup);
    }

    public Vector3f loader() {
        float away = withdraw();
        return feed().add(-2.2f * away, -2.5f * away, -side * 1.65f * away);
    }

    /** Offset from the firing hand, in the same model pixels as the yoke and cartridge rims. */
    public Vector3f palm() {
        float t = stroke.load();
        float angle = hinge() * Mth.DEG_TO_RAD;
        var spindle = new Vector3f(0, .125f + 2.375f * Mth.cos(angle), 2.375f * Mth.sin(angle));
        // The heel of the hand nudges the crane out and presses the extractor from the front.
        float close = ease((t - 20) / 4);
        var press = new Vector3f(3.95f - stroke.extractor() - 2.25f * close, -1.55f + .98f * close, -side * (2.32f + .45f * close));
        var seat = loader().add(-.78f, -2.64f, -side * 1.55f);
        float carry = ease((t - 12) / 3.5f) * (1 - ease((t - 26) / 3));
        return mount().add(spindle).add(press.lerp(seat, carry));
    }

    public WeaponGrip camera(WeaponGrip grip, Vector3f home) {
        float a = assist();
        if (a == 0) return grip;
        var target = grip.attitude().transform(palm()).add(grip.center());
        var rest = home == null ? new Vector3f(-9 * side, -14, -9) : new Vector3f(home);
        var wrist = rest.lerp(target, a);
        return new WeaponGrip(grip.center(), grip.attitude(), grip.leading(), wrist);
    }

    public WeaponGrip body(WeaponGrip grip, Vector3f shoulder, Vector3f home) {
        float a = assist();
        if (a == 0) return grip;
        var offset = grip.attitude().transform(palm()).mul(-.5f);
        float belt = ease((stroke.load() - 12) / 3) * (1 - ease((stroke.load() - 16) / 3));
        var preferred = new Vector3f(.08f * side, -.23f + .19f * stroke.extractor() - .27f * belt, -1);
        var pair = WeaponGrip.coupled(shoulder, preferred, grip.attitude(), offset);
        // Approach and leave on the two shoulder spheres. Between those phases the
        // wrists meet their exact contacts, with the whole weapon pivoting between them.
        var main = new Vector3f(grip.center()).lerp(pair.leading(), a)
                .sub(shoulder).normalize(REACH).add(shoulder);
        var rest = home == null ? new Vector3f(-side, -8.35f, -.45f) : new Vector3f(home).add(shoulder);
        var other = rest.lerp(new Vector3f(pair.trailing()).add(shoulder), a)
                .normalize(REACH).sub(shoulder);
        return new WeaponGrip(main, grip.attitude(), main, other);
    }
}
