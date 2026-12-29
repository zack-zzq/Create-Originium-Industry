package com.mealuet.create_originium_industry.item.animation;

import com.mealuet.create_originium_industry.item.Armament;
import com.mealuet.create_originium_industry.item.RelicArt;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import static com.mealuet.create_originium_industry.item.Armament.*;
import static com.mealuet.create_originium_industry.item.animation.WeaponGrip.*;

/** The magazine, support wrist and shield use the same receiver-space path in both views. */
public record OrdnanceStroke(Armament arm, WatchlightStroke clock, RelicArt art, int side, boolean crouched,
                             boolean operating) {
    public boolean rifle() { return arm == INKFALL || arm == FULGUR; }

    public float scale() { return rifle() ? .83f : arm == LIONFISH ? .79f : .86f; }

    /** Turn the shoulders so the stock is supported by the firing side, like a marksman's stance. */
    public float shoulderTurn() {
        return operating && rifle() ? side * clock.draw() * (1.035f - .2f * clock.tip()) : 0;
    }

    public float recoil() {
        float power = art == arm.charged ? 1.28f : art == arm.alternate ? .86f : 1;
        return clock.recoil() * power * (clock.reduced() ? .48f : 1);
    }

    public float action() {
        if (art == null) return 0;
        return ease(clock.shot() / 1.8f) * (1 - ease((clock.shot() - art.duration * .51f) / (art.duration * .49f)));
    }

    public float brace() {
        float raised = crouched ? clock.focus() : 0;
        return Math.max(raised, art == arm.alternate ? action() : 0) * (1 - clock.tip());
    }

    public float assist() {
        return new WatchlightReload(clock, side).assist();
    }

    /** Unseat vertically. Carry the magazine to the belt, align it then press it home. */
    public Vector3f travel() {
        float clear = clock.eject() * (1 - clock.insert()) * clock.open();
        float belt = ease((clock.load() - 12) / 3.5f) * (1 - ease((clock.load() - 16) / 3.5f));
        return new Vector3f(-1.75f * belt, -4.9f - 2.5f * belt, -side * (.62f + 2.95f * belt)).mul(clear);
    }

    public Vector3f cell() {
        return switch (arm) {
            case INKFALL -> new Vector3f(8.125f, .5f, 0);
            case LIONFISH -> new Vector3f(7.125f, .4375f, 0);
            case DARTFROG -> new Vector3f(8.375f, .25f, 0);
            case FULGUR -> new Vector3f(8.25f, -.75f, 0);
            default -> throw new IllegalArgumentException("No cassette");
        };
    }

    public Vector3f palm() {
        var point = cell().add(travel()).add(.38f, -1.49f, -side * 1.85f);
        if (!arm.twoHanded) return point;
        float guard = art == RelicArt.NACRE ? action() : 0;
        Vector3f rest = switch (arm) {
            case INKFALL -> new Vector3f(8.12f, -1.51f, -side * 2.52f);
            case FULGUR -> new Vector3f(8.43f, -1.62f, -side * 2.69f);
            case LIONFISH -> new Vector3f(2 + 3.5f * guard, -.66f + 2.28f * guard,
                    -side * (9.85f - 3.48f * guard));
            default -> throw new IllegalArgumentException("No forward grip");
        };
        return rest.lerp(point, ease((clock.load() - 1) / 7) * (1 - ease((clock.load() - 26) / 8))
                * ease(clock.latch()));
    }

    private float kick() {
        return recoil() * switch (arm) {
            case INKFALL -> 11;
            case LIONFISH -> 8;
            case DARTFROG -> 6;
            case FULGUR -> 4;
            default -> 0;
        };
    }

    public WeaponGrip camera(Vector3f home) {
        float lower = 1 - clock.draw(), aim = clock.focus(), rest = 1 - aim, reload = clock.tip();
        // A holstered receiver leaves the other wrist free, even during a cancelled reload.
        if (!operating) {
            float carry = arm == LIONFISH ? 10.8f : 9.25f;
            return single(new Vector3f(side * (carry + lower), -8.25f - 11 * lower + .18f * clock.step(), -17),
                    along(side, -8, 2 - 27 * lower, -18));
        }
        float lift = switch (arm) {
            case INKFALL -> 11.69f;
            case LIONFISH -> 12.32f;
            case FULGUR -> 9.41f;
            default -> 8.69f;
        };
        float x = (arm == LIONFISH ? 8.21f : 6.87f) * rest + 1.5f * lower + .24f * recoil() - reload * 2.74f;
        float y = -6.95f * rest - lift * aim + .3f * recoil() + 3.3f * reload - 10 * lower
                + (.14f * clock.breath() + .19f * clock.step()) * rest;
        float z = (arm == LIONFISH ? -17 : arm == DARTFROG ? -14.25f : -18.5f)
                - 1.47f * aim + 1.8f * recoil() - 1.6f * reload;
        var wrist = new Vector3f(side * x, y, z);
        var turn = along(side, -18 * rest - 12 * reload + 26 * lower,
                4 * rest + kick() + 7 * reload - 39 * lower,
                -8 * rest + 4 * recoil() + 32 * reload - 9 * lower);
        if (!arm.twoHanded && assist() == 0) return single(wrist, turn);
        var second = turn.transform(palm()).add(wrist);
        if (!arm.twoHanded) {
            var restPoint = home == null ? new Vector3f(-10 * side, -15, -9) : new Vector3f(home);
            second = restPoint.lerp(second, assist());
        }
        return new WeaponGrip(wrist, turn, wrist, second);
    }

    public WeaponGrip body(Vector3f shoulder, float yaw, float pitch, Vector3f home) {
        float lower = 1 - clock.draw(), free = 1 - clock.focus(), reload = clock.tip();
        if (!operating) {
            var forearm = new Vector3f(side * .24f, -1.03f - lower, -1).normalize(REACH);
            return single(forearm.add(shoulder), along(side, 6, -12 - 10 * lower, -16));
        }
        var view = look(Mth.clamp(yaw, -1.18f, 1.18f), Mth.clamp(pitch, -1.21f, 1.21f))
                .slerp(new Quaternionf(), .78f * reload);
        float across = arm == LIONFISH ? -5 : -19;
        var turn = new Quaternionf(view).mul(along(side, across * free - 8 * reload,
                -18 * free + kick() + 27 * reload - 33 * lower, -6 * free + 4 * recoil() + 29 * reload));
        var direction = view.transform(new Vector3f(side * (rifle() ? .38f - .18f * reload : .06f),
                -.4f - .48f * free + .15f * recoil() + .38f * reload - 1.25f * lower, -1));
        var handle = new Vector3f(direction).normalize(REACH).add(shoulder);
        float assist = arm.twoHanded ? 1 : assist();
        if (assist == 0) return single(handle, turn);
        var offset = turn.transform(palm()).mul(-.5f * scale());
        // At extreme head turns, turn the stock with the shoulders before either hand loses contact.
        if (offset.distanceSquared(shoulder) > REACH * REACH - .25f) {
            var safe = along(side, -21, -16 * free, 18 * reload);
            for (int i = 0; i < 10 && offset.distanceSquared(shoulder) > REACH * REACH - .25f; i++) {
                turn.slerp(safe, .22f);
                offset = turn.transform(palm()).mul(-.5f * scale());
            }
        }
        var pair = coupled(shoulder, direction, turn, offset);
        if (arm.twoHanded || assist == 1) return new WeaponGrip(pair.leading(), turn, pair.leading(), pair.trailing());
        handle.lerp(pair.leading(), assist).sub(shoulder).normalize(REACH).add(shoulder);
        var second = home == null ? new Vector3f(-side, -8.35f, -.45f) : new Vector3f(home).add(shoulder);
        second.lerp(new Vector3f(pair.trailing()).add(shoulder), assist).normalize(REACH).sub(shoulder);
        return new WeaponGrip(handle, turn, handle, second);
    }
}
