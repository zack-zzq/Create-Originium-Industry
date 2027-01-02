package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.item.DaybreakItem;
import com.mealuet.create_originium_industry.item.RelicArt;
import com.mealuet.create_originium_industry.item.WhalefallItem;
import com.mealuet.create_originium_industry.item.animation.EquipmentClock;
import com.mealuet.create_originium_industry.network.RelicImpactPayload;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayDeque;

import static com.mealuet.create_originium_industry.item.animation.EquipmentClock.TRAIL_TICKS;

/** A single confirmed strike draws its own depth-tested ribbon in world space.
 * The first and third person item renderers never spawn particles or advance time. */
public final class RelicEffects {
    private static final int OCEAN = 0x2086bd, FOAM = 0x68fff0, ROSE = 0xe04956, GOLD = 0xffbe4b, WHITE = 0xfff9d1;
    private static final double TAU = Math.PI * 2;
    private static final EquipmentClock CLOCK = new EquipmentClock();
    private static final ArrayDeque<Wake> ACTIVE = new ArrayDeque<>();
    private static final DustParticleOptions MIST = new DustParticleOptions(new Vector3f(.26f, .91f, 1), .76f);
    private static final DustParticleOptions EMBER = new DustParticleOptions(new Vector3f(1, .54f, .14f), .63f);
    private record Wake(Level level, RelicImpactPayload hit, long start) {}

    private RelicEffects() {}

    public static void add(Level world, RelicImpactPayload hit) {
        if (world == null || world != Minecraft.getInstance().level
                || !(hit.origin().distanceToSqr(hit.end()) <= 32 * 32)) return;
        if (ACTIVE.size() >= 32) ACTIVE.removeFirst();
        ACTIVE.addLast(new Wake(world, hit, CLOCK.now()));
        if (COIClientOptions.reduceFlicker()) return;
        if (ArtEffects.particles(world, hit)) return;
        Vec3 point = hit.end();
        switch (hit.art()) {
            case FIRST_LIGHT, MERIDIAN, UNDERTOW -> {
                boolean anchor = hit.art() == RelicArt.UNDERTOW;
                int count = Math.min(26, (int) (point.distanceTo(hit.origin()) * 2));
                for (int i = 2; i <= count; i++) {
                    Vec3 p = hit.origin().lerp(point, i / (double) count);
                    if (p.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) < 6.25)
                        continue;
                    world.addParticle(anchor ? MIST : EMBER, p.x, p.y, p.z, 0, .015, 0);
                }
            }
            case SOUNDING, MAELSTROM, VIGIL -> {
                boolean light = hit.art() == RelicArt.VIGIL;
                if (hit.art() != RelicArt.SOUNDING) point = hit.origin();
                for (int i = 0; i < 24; i++) {
                    var ray = flat(i * TAU / 24);
                    var p = point.add(ray.scale(light ? 2 : 1.4)).add(0, -.4, 0);
                    var outward = ray.scale(.11);
                    world.addParticle(light ? ParticleTypes.END_ROD : ParticleTypes.SPLASH,
                            p.x, p.y, p.z, outward.x, .05 + i % 3 * .026, outward.z);
                }
            }
        }
    }

    static void clear() {
        ACTIVE.clear();
        CLOCK.reset();
    }

    static void tick(ClientTickEvent.Post event) {
        var game = Minecraft.getInstance();
        var world = game.level;
        if (world == null) {
            clear();
            return;
        }
        CLOCK.tick(game.isPaused(), world.tickRateManager().runsNormally());
        if (!ACTIVE.isEmpty()) ACTIVE.removeIf(w -> w.level != world || CLOCK.expired(w.start));
    }

    static float toolPhase(float partialTick) {
        return CLOCK.pulse(partialTick) * Mth.TWO_PI;
    }

    private static Vec3 flat(double a) {
        return new Vec3(Math.cos(a), 0, Math.sin(a));
    }

    static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) return;
        var game = Minecraft.getInstance();
        var camera = event.getCamera().getPosition();
        var buffers = game.renderBuffers().bufferSource();
        // Double-sided POSITION_COLOR quads, depth tested with colour writes only.
        var layer = RenderType.debugStructureQuads();
        var ribbon = new Ribbon(buffers.getBuffer(layer), event.getPoseStack().last().pose(), camera,
                COIClientOptions.reduceFlicker());
        float t = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (var wake : ACTIVE) {
            if (wake.level != game.level || wake.hit.origin().distanceToSqr(camera) > 72 * 72) continue;
            float elapsed = CLOCK.age(wake.start, t);
            if (elapsed < TRAIL_TICKS) ribbon.paint(wake.hit, elapsed);
        }
        buffers.endBatch(layer);
    }

    record Ribbon(VertexConsumer out, Matrix4f matrix, Vec3 camera, boolean reduced) {
        void paint(RelicImpactPayload hit, float ticks) {
            if (ArtEffects.paint(this, hit, ticks)) return;
            float time = ticks / TRAIL_TICKS;
            float fade = (1 - time) * (reduced ? .42f : 1);
            double grow = 1 - Math.pow(1 - time, 3);
            var end = hit.end();
            var origin = hit.origin();
            switch (hit.art()) {
                case FIRST_LIGHT, MERIDIAN, UNDERTOW -> {
                    var ray = end.subtract(origin).normalize();
                    if (ray.lengthSqr() < .01 || origin.distanceToSqr(end) < .32) return;
                    var u = ray.cross(new Vec3(0, 1, 0)).normalize();
                    if (u.lengthSqr() < .1) u = new Vec3(1, 0, 0);
                    var v = ray.cross(u).normalize();
                    boolean hook = hit.art() == RelicArt.UNDERTOW;
                    boolean focus = hit.art() == RelicArt.MERIDIAN;
                    var a = origin;
                    var b = hook ? end.lerp(a, time * time) : end;
                    double radius = (focus ? .109 : .051) * (1 - time * .84);
                    boolean near = camera.distanceToSqr(a) < 6.25;
                    if (near) radius *= .53;
                    if (hook && !reduced) {
                        chain(a, b, ray, u, v, fade);
                    } else {
                        line(a, b, u.scale(radius), hook ? OCEAN : ROSE, 96 * fade);
                        line(a, b, v.scale(radius), hook ? FOAM : GOLD, 98 * fade);
                        line(a, b, u.add(v).normalize().scale(radius * .25), WHITE, 215 * fade);
                        if (!reduced) {
                            int bands = focus ? 4 : 1;
                            for (int i = 1; i <= bands; i++) {
                                var point = a.lerp(b, (i - .22 + .21 * grow) / bands);
                                double r = (.18 + grow * .45) * i / bands;
                                arc(point, u, v, r, .034, i + time, TAU, GOLD, 171 * fade, 12);
                            }
                            if (focus) prism(a, b, u, v, near, grow, fade);
                        }
                    }
                    if (!hook) {
                        var p = end.subtract(ray.scale(.04));
                        double s = (focus ? .92 : .48) * (1 - time);
                        line(p.add(v.scale(-s)), p.add(v.scale(s)), u.scale(.031), WHITE, 218 * fade);
                        line(p.add(u.scale(-s * .62)), p.add(u.scale(s * .62)), v.scale(.026), GOLD, 195 * fade);
                    }
                }
                case SOUNDING, MAELSTROM, VIGIL -> {
                    boolean vigil = hit.art() == RelicArt.VIGIL;
                    boolean slam = hit.art() == RelicArt.SOUNDING;
                    var p = (slam ? end : origin).add(0, -.71, 0);
                    double reach = vigil ? DaybreakItem.WARD_RADIUS
                            : slam ? WhalefallItem.PLUNGE_RADIUS : WhalefallItem.SWEEP_RADIUS;
                    double radius = reach * (.22 + .78 * grow);
                    double turn = reduced ? 0 : grow * 1.3;
                    Vec3 u = flat(turn), v = flat(turn + TAU / 4);
                    arc(p, u, v, radius, .046, 0, TAU, vigil ? GOLD : FOAM, 200 * fade, 40);
                    if (reduced) return;
                    if (vigil) {
                        arc(p, u, v, radius * .72, .03, 0, TAU, ROSE, 168 * fade, 12);
                        for (int i = 0; i < 12; i++) {
                            var at = p.add(flat(turn + i * TAU / 12).scale(radius));
                            var side = flat(turn + (i + 3) * TAU / 12);
                            double h = ((i % 3) == 0 ? 2.4 : .99) * (1 - time * time);
                            quad(at, at.add(side.scale(.16)).add(0, h * .38, 0), at.add(0, h, 0),
                                    at.add(side.scale(-.16)).add(0, h * .38, 0), i % 3 == 0 ? WHITE : GOLD, 136 * fade);
                        }
                    } else if (slam) {
                        // A crown of broken water at the impact. The sweep below
                        // stays low so the user can read the attack from behind.
                        arc(p, u, v, radius * .57, .035, 0, TAU, WHITE, 121 * fade, 18);
                        for (int i = 0; i < 12; ++i) {
                            double a = i * TAU / 12;
                            var out = flat(a);
                            var base = p.add(out.scale(radius * .75));
                            var half = flat(a + TAU / 4).scale(.12);
                            double height = (.83 + .35 * (i % 3)) * Math.sin(Math.PI * grow);
                            var peak = base.add(out.scale(.39)).add(0, height, 0);
                            var fold = base.add(0, height * .44, 0);
                            quad(base.subtract(half), peak, fold, base, OCEAN, 182 * fade);
                            quad(base, fold, peak, base.add(half), FOAM, 143 * fade);
                            line(base.add(half), peak, half.scale(.14), WHITE, 166 * fade);
                        }
                    } else {
                        for (int i = 0; i < 3; ++i) {
                            var up = v.add(0, .18, 0).normalize();
                            var crest = p.add(0, .61 + i * .14, 0);
                            arc(crest, u, up, radius * .9, .09, TAU * i / 3, 1.75, OCEAN, 163 * fade, 12);
                            arc(crest, u, up, radius * .9 + .066, .026, TAU * i / 3, 1.52, FOAM, 185 * fade, 11);
                        }
                    }
                }
            }
        }

        /** Alternating links disappear through the winch at a fixed pitch. */
        void chain(Vec3 a, Vec3 b, Vec3 ray, Vec3 u, Vec3 v, float fade) {
            double length = a.distanceTo(b);
            for (int i = 0; i < 26 && i * .31 + .14 <= length; i++) {
                boolean even = i % 2 == 0;
                Vec3 center = b.subtract(ray.scale(i * .31 + .14));
                arc(center, ray.scale(2), even ? u : v, .095, .021, TAU / 16, TAU,
                        even ? FOAM : WHITE, 213 * fade, 8);
            }
            line(a, b, v.scale(.018), OCEAN, 155 * fade);
        }

        /** Four rotating vanes focus into the same clipped endpoint as the central ray. */
        void prism(Vec3 a, Vec3 b, Vec3 u, Vec3 v, boolean near, double grow, float fade) {
            double width = Math.min(a.distanceTo(b) * .12, near ? .23 : .54) * (1 - grow * .76);
            for (int i = 0; i < 4; i++) {
                double angle = i * TAU / 4 + grow * 1.8;
                var arm = u.scale(Math.cos(angle)).add(v.scale(Math.sin(angle)));
                var petal = a.lerp(b, .21).add(arm.scale(width));
                var side = arm.scale(.026);
                int color = i % 2 == 0 ? ROSE : WHITE;
                line(a, petal, side, color, 185 * fade);
                line(petal, a.lerp(b, .83), side, GOLD, 163 * fade);
            }
        }

        void arc(Vec3 at, Vec3 u, Vec3 v, double r, double width, double angle, double sweep,
                 int color, float alpha, int steps) {
            Vec3 a = at, b = at;
            for (int i = 0; i <= steps; ++i) {
                double rot = angle + i * sweep / steps;
                Vec3 dir = u.scale(Math.cos(rot)).add(v.scale(Math.sin(rot)));
                Vec3 c = at.add(dir.scale(r + width)), d = at.add(dir.scale(r - width));
                if (i > 0) quad(a, b, c, d, color, alpha);
                a = d;
                b = c;
            }
        }

        void line(Vec3 a, Vec3 b, Vec3 radius, int color, float alpha) {
            quad(a.subtract(radius), a.add(radius), b.add(radius), b.subtract(radius), color, alpha);
        }

        void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color, float alpha) {
            int ink = color | (Mth.clamp((int) alpha, 0, 255) << 24);
            vertex(a, ink);
            vertex(b, ink);
            vertex(c, ink);
            vertex(d, ink);
        }

        void vertex(Vec3 p, int color) {
            out.addVertex(matrix, (float) (p.x - camera.x), (float) (p.y - camera.y), (float) (p.z - camera.z))
                    .setColor(color);
        }
    }
}
