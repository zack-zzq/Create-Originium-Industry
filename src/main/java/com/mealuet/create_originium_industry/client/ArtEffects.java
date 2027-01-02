package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.client.RelicEffects.Ribbon;
import com.mealuet.create_originium_industry.item.Armament;
import com.mealuet.create_originium_industry.network.RelicImpactPayload;
import com.mealuet.create_originium_industry.network.RelicImpactPayload.Beat;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import static com.mealuet.create_originium_industry.item.animation.EquipmentClock.TRAIL_TICKS;

/** Twelve-tick wakes in world space. One confirmed contact, independent of hand passes or FPS. */
final class ArtEffects {
    static final Vec3 X = new Vec3(1, 0, 0), Y = new Vec3(0, 1, 0), Z = new Vec3(0, 0, 1);
    static final double TAU = Math.PI * 2;
    final Ribbon pen;
    final Vec3 a, b, axis, u, v;
    final float t, opacity;
    final double grow, spin;
    final int ink, light;

    private ArtEffects(Ribbon r, RelicImpactPayload hit, Armament arm, float ticks) {
        pen = r;
        a = hit.origin();
        b = hit.end();
        t = Math.clamp(ticks / TRAIL_TICKS, 0, 1);
        opacity = (1 - t * t) * (r.reduced() ? .4f : 1);
        grow = 1 - Math.pow(1 - t, 3);
        spin = r.reduced() ? 0 : grow * TAU;
        axis = a.distanceToSqr(b) < .0001 ? Z : b.subtract(a).normalize();
        u = axis.cross(Math.abs(axis.y) > .95 ? X : Y).normalize();
        v = u.cross(axis).normalize();
        ink = arm.paint;
        light = arm.highlight;
    }

    static boolean particles(Level world, RelicImpactPayload hit) {
        var arm = Armament.of(hit.art());
        if (arm == null) return false;
        if (hit.beat() == Beat.LAUNCH || hit.beat() == Beat.FIZZLE) return true;
        Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        int color = arm.paint;
        var dust = new DustParticleOptions(new Vector3f(color >> 16, color >> 8 & 255, color & 255).div(255), .84f);
        var accent = switch (arm) {
            case MARLIN -> ParticleTypes.SPLASH;
            case THRENODY -> ParticleTypes.GLOW;
            case PALIMPSEST -> ParticleTypes.GLOW_SQUID_INK;
            case ASTROLABE -> ParticleTypes.BUBBLE_POP;
            case LUCENT, HAVEN, LODESTAR -> ParticleTypes.END_ROD;
            case DESTREZA -> ParticleTypes.WAX_ON;
            case PETREL -> ParticleTypes.CLOUD;
            case UNDERTIDE -> ParticleTypes.BUBBLE_POP;
            case EVENTIDE -> ParticleTypes.WITCH;
            case SAFFRON -> ParticleTypes.SMALL_FLAME;
            case WAYPOINT, FULGUR -> ParticleTypes.ELECTRIC_SPARK;
            case INKFALL -> ParticleTypes.SQUID_INK;
            case LIONFISH -> ParticleTypes.NAUTILUS;
            case DARTFROG -> ParticleTypes.GLOW;
            case LETHE -> ParticleTypes.FALLING_WATER;
        };
        int count = hit.art() == arm.tap || arm == Armament.PALIMPSEST ? 8 : 16;
        boolean around = hit.end().distanceToSqr(hit.origin()) < .03;
        for (int i = 0; i < count; ++i) {
            double theta = i * 2.39996;
            Vec3 offset = flat(theta).scale(around ? 1.7 + i * .07 : .23 + .23 * (i % 3));
            var point = (around || i % 2 == 0 ? hit.end() : hit.origin().lerp(hit.end(), (i + 1.) / count))
                    .add(offset).add(0, world.random.nextDouble() * .65 - .3, 0);
            if (point.distanceToSqr(camera) < 2.1) continue;
            world.addParticle(i % (arm == Armament.PALIMPSEST ? 5 : 3) == 0 ? accent : dust, point.x, point.y, point.z, .035 * offset.x,
                    .025 + .015 * (i % 5), .035 * offset.z);
        }
        return true;
    }

    static Vec3 flat(double theta) { return new Vec3(Math.cos(theta), 0, Math.sin(theta)); }
    Vec3 radial(double theta) { return u.scale(Math.cos(theta)).add(v.scale(Math.sin(theta))); }

    static boolean paint(Ribbon pen, RelicImpactPayload hit, float ticks) {
        var arm = Armament.of(hit.art());
        if (arm == null) return false;
        var f = new ArtEffects(pen, hit, arm, ticks);
        if (hit.beat() == Beat.FIZZLE) {
            f.arc(f.b, X, Z, 1.25 - .85 * f.grow, .036, 0, TAU, 0xe14261);
        } else if (hit.beat() == Beat.LAUNCH) f.ray(.049);
        else if (arm.family() == Armament.Family.ABYSSAL) f.abyss(hit);
        else if (arm.ranged()) OrdnanceEffects.paint(f, hit);
        else BeaconEffects.paint(f, hit);
        return true;
    }

    void arc(Vec3 point, Vec3 x, Vec3 y, double radius, double width, double start, double sweep, int color) {
        pen.arc(point, x, y, radius, width, start, sweep, color, 187 * opacity, Math.max(6, (int) (4.5 * Math.abs(sweep))));
    }

    void line(Vec3 start, Vec3 end, double width, int color) {
        // Face each short segment toward the viewer so a strand seen edge-on still reads.
        Vec3 normal = end.subtract(start).cross(pen.camera().subtract(start));
        if (normal.lengthSqr() < 1e-8) normal = u;
        pen.line(start, end, normal.normalize().scale(width), color, 206 * opacity);
    }

    void ray(double width) {
        if (a.distanceToSqr(b) < .001) return;
        var head = a.lerp(b, Math.min(1, grow * 2.4));
        var tail = a.lerp(b, Math.max(0, (t - .25) * 1.33));
        line(tail, head, width, ink);
        pen.line(tail, head, v.scale(.46 * width), light, 241 * opacity);
    }

    void spiral(int arms, double size, double lift, double loops) {
        for (int i = 0; i < arms; i++) {
            Vec3 prev = b;
            for (int step = 1; step <= 22; step++) {
                double q = step / 22.;
                Vec3 next = b.add(flat(spin + i * TAU / arms + q * loops * TAU).scale(size * q * (.32 + .68 * grow)))
                        .add(0, lift * (q * q - .33), 0);
                line(prev, next, .029 + .059 * q, i % 2 == 0 ? ink : light);
                prev = next;
            }
        }
    }

    void star(Vec3 point, Vec3 x, Vec3 y, double size, int points) {
        for (int i = 0; i < points; i++) {
            double theta = TAU * i / points + spin * .09;
            var dir = x.scale(Math.cos(theta)).add(y.scale(Math.sin(theta)));
            var perp = x.scale(-Math.sin(theta)).add(y.scale(Math.cos(theta))).scale(.089 * size);
            var core = point.add(dir.scale(.22 * size));
            pen.quad(point, core.subtract(perp), point.add(dir.scale(size)), core.add(perp), i % 2 == 0 ? light : ink,
                    208 * opacity);
        }
    }

    private void abyss(RelicImpactPayload hit) {
        switch (hit.art()) {
            case SILK_HOOK -> {
                for (int s : new int[]{-1, 1}) {
                    Vec3 knee = a.lerp(b, .65).add(u.scale(s * .32 * (1 - grow))).add(0, -.43 * grow, 0);
                    line(a, knee, .033, ink);
                    line(knee, b, .031, light);
                    arc(b, axis, u, .24 + .22 * grow, .055, s * -.5, s * 2.6, ink);
                }
            }
            case BREAKWATER -> {
                ray(.088);
                for (int i = 1; i <= 4; i++)
                    arc(a.lerp(b, i * .19), u, v, .14 + .94 * grow, .045, i + spin, 4.8, i % 2 == 1 ? light : ink);
            }
            case ABYSSAL_EYE -> {
                if (a.distanceToSqr(b) > .01) ray(.078);
                else spiral(4, 3.6, 1.25, .83);
            }
            case HUM -> {
                ray(.034);
                for (int i = 0; i < 3; ++i)
                    arc(a.lerp(b, (i + grow) / 3), u, v, .24 + i * .15 + t * .28, .031, 0, TAU, i == 1 ? light : ink);
            }
            case REFRAIN -> {
                for (int i = 0; i < 3; i++) {
                    double r = Math.max(.3, grow * 5.5 - .56 * i);
                    arc(b.add(0, i * .32 - .7, 0), X, Z, r, .048, spin * .34 + i * 2, 5.3, i == 1 ? light : ink);
                    Vec3 note = b.add(flat(spin * .34 + i * 2).scale(r));
                    star(note, X, Y, .47, 4);
                }
            }
            case SWAN_SONG -> {
                for (int i = 0; i < 10; i++) {
                    var out = flat(i * TAU / 10);
                    var pt = a.add(out.scale(2.55 + 1.5 * grow));
                    var top = pt.add(0, 2.6 * grow, 0);
                    line(pt.add(0, -.7, 0), top, .052, 0xe14261);
                    star(top, out.cross(Y), Y, .61, 4);
                }
                arc(a.add(0, -.51, 0), X, Z, .81 + 5.4 * grow, .079, 0, TAU, ink);
            }
            case INK_DAB -> {
                ray(.068);
                spiral(3, 1.97, .34, .23);
            }
            case KRAKEN -> tentacle();
            case VANISH -> spiral(6, 3.4, 2.23, .72);
            case MIST -> {
                for (int i = 0; i < 5; i++)
                    line(a.lerp(b, t * .68), b.add(radial(i * TAU / 5).scale(.26 + grow * .36)),
                            .026, i % 2 == 0 ? light : ink);
            }
            case AIRLOCK -> {
                ray(.042);
                for (int i = 0; i < 3; ++i) {
                    Vec3 point = b.add(0, .95 * grow, 0);
                    arc(point, flat(i * Math.PI / 3 + spin * .11), Y, .39 + .95 * grow, .036, 0, TAU, i == 1 ? ink : light);
                }
            }
            case REFRACTION -> {
                ray(.057);
                star(b, u, v, 2 * grow + .37, 12);
                arc(b, X, Z, .39 + 2.78 * grow, .043, 0, TAU, ink);
            }
            case GLINT -> {
                arc(b, axis, v, 1.35, .099, -2 + grow * 1.3, 1.88, light);
                arc(b, axis, v, 1.21, .041, -2 + grow * 1.3, 1.5, ink);
                star(b, u, v, .77, 4);
            }
            case STARFALL -> {
                Vec3 diagonal = u.scale(hit.beat() == Beat.RETURN ? -.71 : .71).add(v.scale(.71));
                arc(a, axis, diagonal, a.distanceTo(b) * (.66 + .29 * grow), .12, -1.04, 1.95, ink);
                arc(a, axis, diagonal, a.distanceTo(b) * (.69 + .29 * grow), .054, -.85, 1.69, light);
                star(b, u, v, 1.34, 8);
            }
            case RIPOSTE -> {
                if (hit.beat() == Beat.COUNTER) ray(.09);
                arc(b, u, v, .52 + .51 * grow, .068, spin * .16, TAU, light);
                star(b, u, v, .77 + .6 * grow, 6);
            }
            default -> throw new IllegalArgumentException(hit.art().name());
        }
    }

    private void tentacle() {
        Vec3 prev = a;
        for (int i = 1; i <= 20; i++) {
            double q = i / 20.;
            var next = a.lerp(b, q).add(0, Math.sin(q * Math.PI) * (2.02 - grow), 0)
                    .add(u.scale(.65 * Math.sin(q * TAU + spin * .31) * Math.sin(q * Math.PI)));
            double size = .24 - .199 * q;
            line(prev, next, size, ink);
            line(prev.add(0, size * .7, 0), next.add(0, size * .7, 0), size * .21, light);
            if (i % 3 == 0) arc(next, X, Z, size * .68, .029, 0, TAU, light);
            prev = next;
        }
    }
}
