package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.item.RelicArt;
import com.mealuet.create_originium_industry.network.RelicImpactPayload;

import static com.mealuet.create_originium_industry.client.ArtEffects.*;
import static com.mealuet.create_originium_industry.network.RelicImpactPayload.Beat.COUNTER;
import static com.mealuet.create_originium_industry.network.RelicImpactPayload.Beat.RETURN;

/** Gold needles, travelling droplets, feather vortices, signal marks and rain curtains. */
final class BeaconEffects {
    private BeaconEffects() {}

    static void paint(ArtEffects f, RelicImpactPayload hit) {
        double g = f.grow, turn = f.spin;
        int gold = f.light, ink = f.ink;
        var a = f.a;
        var b = f.b;
        var u = f.u;
        var v = f.v;
        switch (hit.art()) {
            case GILDED_THORN -> {
                f.ray(.047);
                for (int i = 0; i < 4; i++) {
                    var dir = f.radial(i * Math.PI / 2 + .72);
                    var point = b.add(dir.scale(.24 + g * .68));
                    f.line(point, b.subtract(f.axis.scale(.26)), .041, ink);
                    f.star(point, u, v, .21, 4);
                }
            }
            case GOLDEN_RULE -> {
                var head = a.lerp(b, Math.min(1, 2 * g));
                f.ray(.107);
                f.arc(head, u, f.axis, 1.92, .092, .33, 2.44, gold);
                for (int i = 0; i < 8; i++) {
                    var x = a.lerp(head, .13 * i);
                    var y = x.add(u.scale((i % 2 == 0 ? 1 : -1) * (1 - f.t))).add(f.axis.scale(.66));
                    f.line(x, y, .035, gold);
                }
            }
            case BRIAR_CROWN -> {
                boolean fired = hit.beat() == COUNTER;
                for (int i = 0; i < 12; i++) {
                    var dir = flat(i * TAU / 12 + .19 * turn);
                    var foot = a.add(dir.scale(1.53)).add(0, -.55, 0);
                    var tip = a.add(dir.scale(fired ? 1.65 + 3.3 * g : 1.19 + .58 * g)).add(0, .72, 0);
                    f.line(foot, tip, .055, i % 2 == 0 ? gold : ink);
                }
                f.arc(a, X, Z, 1.51, .039, 0, TAU, ink);
            }
            case QUICK_SILVER -> {
                var prev = a;
                for (int i = 1; i <= 13; i++) {
                    double q = i / 13.;
                    var x = a.lerp(b, q).add(0, .64 * Math.sin(Math.PI * q), 0);
                    f.line(prev, x, .022 + .079 * Math.exp(-61 * (q - g) * (q - g)), i % 3 == 0 ? ink : gold);
                    prev = x;
                }
                f.star(b, u, v, .38, 6);
            }
            case EPHEMERIS -> {
                for (int i = 0; i < 3; i++) {
                    var dir = flat(Math.PI * i / 3);
                    var other = dir.cross(Y).add(0, i * .47, 0).normalize();
                    f.arc(b, dir, other, 1.45 + 3.7 * g, .039, turn, 5.75, i == 1 ? ink : gold);
                    f.star(b.add(dir.scale(Math.cos(turn) * (1.45 + 3.7 * g)))
                            .add(other.scale(Math.sin(turn) * (1.45 + 3.7 * g))), dir, Y, .57, 8);
                }
            }
            case WHITE_BLADE -> {
                f.line(b, b.lerp(a, g), .065, gold);
                f.arc(b, u, v, .4 + 1.45 * (1 - g), .06, turn, 5.7, ink);
                f.star(a.lerp(b, .41 + .52 * g), u, v, .83, 4);
            }
            case PLUME -> {
                f.ray(.031);
                var p = a.lerp(b, .25 + .75 * g);
                for (int s : new int[]{-1, 1}) {
                    var joint = p.add(u.scale(s * .52)).add(v.scale(.55 - .59 * f.t));
                    var tip = joint.add(u.scale(s * .85)).subtract(f.axis.scale(.72));
                    f.line(p, joint, .073, gold);
                    f.line(joint, tip, .052, ink);
                }
            }
            case TAILWIND -> {
                f.ray(.08);
                for (int i = 1; i < 5; i++)
                    f.arc(b.lerp(a, i * .23), u, v, g * .8 + .52 / i, .043, turn * .47 + i, 3.7, gold);
            }
            case LEEWARD -> {
                if (hit.beat() == COUNTER) f.ray(.076);
                for (int i = 0; i < 3; i++)
                    f.arc(a.add(0, -.63 + i * .6, 0), X, Z, 1.26 + .36 * g, .053,
                            i * 2 + turn, 4.45, i == 1 ? ink : gold);
            }
            case REAP -> {
                f.arc(a, f.axis, u, 3.84 + .57 * g, .153, -2.3 + g, 2.95, ink);
                f.arc(a, f.axis, u, 3.99 + .57 * g, .053, -1.92 + g, 2.59, gold);
            }
            case SECOND_TIDE -> {
                f.arc(a, f.axis, v, 3.75 + .57 * g, .125, -1.4 + g, 2.05, ink);
                for (int i = 0; i < 5; ++i) {
                    var dir = f.radial(i * TAU / 5 + turn);
                    var pt = b.lerp(a, .93 * g).add(dir.scale(1.09 - .52 * g));
                    f.line(pt, pt.add(f.axis.scale(.75)), .065, i % 2 == 0 ? gold : ink);
                }
            }
            case BACKFLOW -> {
                for (int i = 0; i < 3; i++) {
                    boolean coming = hit.beat() == RETURN;
                    f.arc(a.add(0, i * .29 - .38, 0), X, Z, coming ? 1.5 + 2.32 * g : 5.3 - 3.35 * g, .074,
                            2 * i + (coming ? turn : -turn), 1.96, coming ? gold : ink);
                }
            }
            case STASIS -> {
                f.ray(.038);
                for (int i = 0; i < 3; ++i)
                    f.arc(b.add(0, i * .48 - .51, 0), X, Z, .57 + .63 * (1 - g), .047, turn, TAU, i == 1 ? ink : gold);
            }
            case HOURGLASS, NIGHTFALL -> glass(f, hit);
            case INCENSE -> f.spiral(3, 3.92, 2.17, .48);
            case BENEDICTION -> {
                f.arc(b.add(0, -.65, 0), X, Z, 4, .045, 0, TAU, ink);
                for (int i = 0; i < 8; ++i) {
                    var root = b.add(flat(i * TAU / 8).scale(3));
                    f.arc(root.add(0, .6 * g, 0), flat(i), Y, .28 + .49 * g, .042, turn * .58, 3.17, gold);
                }
            }
            case EMBERS -> {
                f.spiral(5, 4.73, -.72, .43);
                for (int i = 0; i < 11; ++i) {
                    var pt = b.add(flat(i * TAU / 11).scale(4 * g));
                    f.line(pt.add(0, -.68, 0), pt.add(0, g, 0), .067, 0xff7433);
                }
            }
            case SURVEY -> {
                f.ray(.029);
                f.arc(b, u, v, .69 + .4 * (1 - g), .036, 0, TAU, ink);
                for (int i = 0; i < 4; i++) {
                    var dir = f.radial(i * TAU / 4);
                    f.line(b.add(dir.scale(.46)), b.add(dir.scale(1.13)), .031, gold);
                }
            }
            case TRIANGULATE -> {
                f.ray(.061);
                f.arc(a, u, v, .58, .042, turn, TAU, gold);
                for (int i = 0; i < 3; ++i) {
                    var d = flat(i * TAU / 3 + .11 * turn);
                    var e = flat((i + 1) * TAU / 3 + .11 * turn);
                    f.line(b.add(d), b.add(e), .038, ink);
                }
            }
            case RENDEZVOUS -> {
                if (hit.beat() == RETURN) f.ray(.055);
                else for (int i = 0; i < 2; i++)
                    f.arc(b.add(0, -.59 + i, 0), X, Z, 5.6 - 4.3 * g, .047, turn + Math.PI * i, 5.92, i == 1 ? gold : ink);
            }
            case GUIDING_LIGHT -> {
                f.ray(.054);
                f.star(b, u, v, .73 + .52 * g, 8);
            }
            case SUNBREAK, SAFE_HARBOUR, SLOW_RAIN, DRIZZLE, LULLABY -> rain(f, hit);
            default -> throw new IllegalArgumentException(hit.art().name());
        }
    }

    private static void glass(ArtEffects f, RelicImpactPayload hit) {
        int n = hit.art() == RelicArt.HOURGLASS ? 4 : 8;
        double radius = (n == 4 ? 2.9 : 4.2) * (hit.beat() == RETURN ? 1 - .82 * f.grow : .94 + .07 * f.grow);
        for (int s : new int[]{-1, 1}) {
            var end = f.b.add(0, s * 1.375, 0);
            f.arc(end, X, Z, radius, .035, 0, TAU, f.ink);
            for (int i = 0; i < n; i++)
                f.line(end.add(flat(i * TAU / n + .17 * f.spin).scale(radius)), f.b, .025, f.light);
        }
        if (hit.beat() == RETURN) f.star(f.b, X, Z, radius + f.grow * 3, 12);
    }

    private static void rain(ArtEffects f, RelicImpactPayload hit) {
        boolean lamp = switch (hit.art()) {
            case SAFE_HARBOUR, SUNBREAK -> true;
            default -> false;
        };
        boolean small = hit.art() == RelicArt.DRIZZLE;
        boolean sleep = hit.art() == RelicArt.LULLABY;
        if (small) f.ray(.047);
        double range = small ? 2.35 : sleep ? 6.1 : 5;
        f.arc(f.b.add(0, -.71, 0), X, Z, range * (.58 + .42 * f.grow), .052, 0, TAU, f.ink);
        if (lamp || sleep) {
            var peak = f.b.add(0, 2.5 + .93 * f.grow, 0);
            for (int i = 0; i < 8; i++) {
                var edge = f.b.add(flat(i * TAU / 8).scale(range * .87)).add(0, 1.56, 0);
                f.line(peak, edge, .035, i % 2 == 0 ? f.ink : f.light);
                if (sleep) f.arc(edge, flat(i), Y, .4, .054, 1.8, 3.54, f.light);
            }
        }
        for (int i = 0; i < (small ? 12 : 26); ++i) {
            var pt = f.b.add(flat(i * 2.4).scale(range * (.36 + .065 * (i % 10))));
            pt = pt.add(0, -.69 + 3 * ((i * .27 + (lamp ? f.t : 1 - f.t)) % 1), 0);
            if (lamp) f.star(pt, X, Y, .18, 4);
            else f.line(pt, pt.add(.032, sleep ? .31 : .58, .032), .031, i % 2 == 0 ? f.ink : f.light);
        }
        if (hit.beat() == COUNTER) f.star(f.b, X, Y, 1.65, 8);
    }
}
