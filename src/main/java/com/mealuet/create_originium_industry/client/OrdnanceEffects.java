package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.network.RelicImpactPayload;
import net.minecraft.world.phys.Vec3;

import static com.mealuet.create_originium_industry.client.ArtEffects.*;
import static com.mealuet.create_originium_industry.item.RelicArt.*;
import static com.mealuet.create_originium_industry.network.RelicImpactPayload.Beat.*;

/** One tracer per server lane. The seed for a fork or a barb never depends on render frame rate. */
final class OrdnanceEffects {
    private OrdnanceEffects() {}

    static void paint(ArtEffects f, RelicImpactPayload hit) {
        double g = f.grow;
        var tip = f.a.lerp(f.b, Math.min(1, 2.4 * g));
        var art = hit.art();
        switch (art) {
            case INK_SHOT, OPENING_SHOT, DEEP_BLIND -> {
                f.ray(art == INK_SHOT ? .038 : .069);
                int rings = art == DEEP_BLIND ? 6 : art == OPENING_SHOT ? 3 : 1;
                for (int i = 1; i <= rings; i++) {
                    var axis = f.a.lerp(tip, (i + .3) / (rings + .3));
                    f.arc(axis, f.u, f.v, (.08 + .44 * g) * i / rings, .027, i * 1.47 + f.spin, 5.24,
                            i % 2 == 0 ? f.ink : f.light);
                }
                if (art == OPENING_SHOT) {
                    f.star(f.b, f.u, f.v, 1.06 * g, 8);
                    f.arc(f.b, f.u, f.v, .76, .032, 0, TAU, f.ink);
                }
                if (art == DEEP_BLIND) {
                    for (int i = 0; i < 9; i++) {
                        var stain = f.b.add(f.radial(i * 2.4).scale(g * (i % 3 + 1) * .42));
                        f.line(f.b, stain, .043, 0x432471);
                    }
                }
            }
            case FIN_BOLT, FIN_FAN, NACRE -> {
                f.ray(.037);
                for (int i : new int[]{-1, 1}) {
                    var back = tip.subtract(f.axis.scale(.68)).add(f.u.scale(.29 * i));
                    f.line(back, tip, .047, f.light);
                    f.line(tip, back.add(f.axis.scale(.13)).add(f.v.scale(.21)), .025, f.ink);
                }
                if (art == NACRE) {
                    double radius = (.46 + g * .68) * (hit.beat() == COUNTER ? 1.25 : .74);
                    for (int i = 0; i < 9; i++) {
                        var edge = f.a.add(f.radial(TAU * i / 9).scale(radius));
                        f.line(f.a.add(f.axis.scale(.31)), edge, .026, f.light);
                        f.arc(f.a, f.u, f.v, radius, .037, TAU * i / 9, .61, f.ink);
                    }
                    if (hit.beat() == COUNTER) f.star(f.b, f.u, f.v, 1.21 * g, 10);
                }
            }
            case TOXIN, CONTAGION, COBALT_RAIN -> {
                f.ray(.035);
                int streaks = art == CONTAGION && hit.beat() == CONTACT ? 2 : 1;
                for (int j = 0; j < streaks; j++) {
                    Vec3 last = f.a;
                    for (int i = 1; i <= 13; i++) {
                        double u = i / 13.;
                        var next = f.a.lerp(tip, u)
                                .add(f.radial(u * TAU * 1.5 + j * Math.PI + f.spin)
                                        .scale(Math.sin(u * Math.PI) * (art == TOXIN ? .11 : .24)));
                        if (i % 3 != 1) f.line(last, next, .026, j == 1 ? f.ink : f.light);
                        last = next;
                    }
                }
                if (hit.beat() == RETURN) f.arc(f.b, X, Z, .82 * g, .04, 0, TAU, f.ink);
                if (art == COBALT_RAIN) f.star(f.b, f.v, f.u, .74 * g, 5);
            }
            case STATIC_ARC, GROUNDING, FARADAY -> {
                if (art == FARADAY && hit.beat() == RETURN) {
                    double r = 3.5 * (.22 + .78 * g);
                    f.arc(f.b, X, Z, r, .039, 0, TAU, f.ink);
                    f.arc(f.b.add(0, -.78, 0), X, Z, r * .86, .032, 0, TAU, f.light);
                    for (int i = 0; i < 6; ++i) {
                        var edge = f.b.add(flat(TAU * i / 6 + f.spin * .22).scale(r));
                        arc(f, edge.add(0, 1.32, 0), edge.add(0, -.72, 0), i + 2, .13);
                    }
                } else {
                    arc(f, f.a, f.b, 0, .17);
                    if (art != STATIC_ARC) arc(f, f.a, f.b, 1, .39);
                    f.star(f.b, f.u, f.v, (.18 + .71 * g), 6);
                }
            }
            default -> { }
        }
    }

    private static void arc(ArtEffects f, Vec3 a, Vec3 b, int seed, double radius) {
        var last = a;
        int n = Math.clamp((int) (a.distanceTo(b) * 2.1), 6, 25);
        for (int i = 1; i <= n; i++) {
            var next = a.lerp(b, (double) i / n);
            if (i < n) next = next.add(f.radial(i * 3.48 + seed * 2.86 + .35 * f.spin)
                    .scale(radius * (.58 + .42 * Math.sin(i * 14.64 + seed))));
            f.line(last, next, .057, f.ink);
            f.line(last, next, .022, f.light);
            last = next;
        }
    }
}
