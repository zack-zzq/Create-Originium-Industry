package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.item.Armament;
import com.mealuet.create_originium_industry.item.animation.RelicStroke;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.model.CompositeModel;

/** One origin for all moving groups. No render pass changes combat state or accumulates time. */
final class ArmRenderer {
    private final HandParts parts;
    private final CompositeModel.Baked model;
    private final PoseStack pose;
    private final int pivot, height;
    final int light, glow;
    final float open, hit, turn, wave, time;
    final RelicStroke stroke;

    private ArmRenderer(HandParts parts, CompositeModel.Baked model, Armament arm, RelicStroke stroke, float age) {
        this.parts = parts;
        this.model = model;
        this.pose = parts.pose();
        this.stroke = stroke;
        pivot = arm.pivot;
        height = arm.crossPivot();
        open = stroke.load();
        hit = stroke.recoil();
        time = stroke.reduced() ? 0 : age;
        wave = stroke.reduced() ? 0 : Mth.sin(age * .19f);
        turn = stroke.axle();
        light = parts.light();
        glow = parts.lit(stroke.reduced() ? 11 : Math.round(Math.min(15, 8 + 3 * stroke.ready() + 4 * open + 2 * hit)));
    }

    static void draw(HandParts parts, CompositeModel.Baked model, Armament arm, RelicStroke stroke, float age) {
        var r = new ArmRenderer(parts, model, arm, stroke, age);
        r.push();
        r.move(arm.pivot, r.height, 0);
        r.draw("steel", r.light);
        r.draw("light", r.glow);
        if (arm.family() == Armament.Family.ABYSSAL) r.abyss(arm);
        else TribunalRenderer.draw(r, arm);
        r.pop();
    }

    void push() { pose.pushPose(); }
    void pop() { pose.popPose(); }
    void draw(String part, int brightness) { parts.draw(model.getPart(part), brightness); }
    void move(float x, float y, float z) { pose.translate(x / 16, y / 16, z / 16); }
    void rotate(Axis a, float degrees, float x, float y, float z) {
        pose.rotateAround(a.rotationDegrees(degrees), (x - pivot) / 16, (y - height) / 16, z / 16);
    }
    void scaleAt(float x, float y, float z, float dx, float dy, float dz) {
        move(x - pivot, y - height, z);
        pose.scale(dx, dy, dz);
        move(pivot - x, height - y, -z);
    }

    void hinge(String part, float x, float y, float angle, int brightness) {
        push();
        rotate(Axis.ZP, angle, x, y, 0);
        draw(part, brightness);
        pop();
    }
    void jaws(float x, float y, float angle) {
        hinge("upper", x, y, angle, light);
        hinge("lower", x, -y, -angle, light);
    }
    void slide(String part, float dx, float dy, int brightness) {
        push();
        move(dx, dy, 0);
        draw(part, brightness);
        pop();
    }
    void wheel(float x, float y) { hinge("wheel", x, y, turn, light); }
    void pennant(float x, float y, float x2, float y2) {
        push();
        rotate(Axis.ZP, 3 * wave + 10 * open - 19 * hit, x, y, 0);
        draw("silk", light);
        hinge("fringe", x2, y2, 7 * Mth.sin(time * .21f) - 12 * hit, light);
        pop();
    }

    private void abyss(Armament arm) {
        switch (arm) {
            case MARLIN -> {
                wheel(7.25f, 0);
                jaws(18, .75f, 11 * open - 16 * hit);
                slide("slide", -1.25f * open + 3.25f * hit, 0, glow);
                pennant(-6.25f, -.5f, -2, -6);
            }
            case THRENODY -> {
                wheel(19.25f, 0);
                jaws(19.25f, 0, 1.5f * wave + 13 * open - 17 * hit);
                hinge("tail", -9, 0, -turn * .5f, light);
                rib("rib", 21.625f, 0);
                rib("heart", 23.875f, 1.87f);
                rib("throat", 26.125f, 3.74f);
                pennant(15, -1, 8, -5);
            }
            case PALIMPSEST -> {
                wheel(16.5f, 0);
                hinge("curl", -8.5f, 2.25f, 7 * wave - 46 * open + 63 * hit, light);
                push();
                move(-.8125f * open + 1.125f * hit, 0, 0);
                jaws(20, 1, 9 * open - 11 * hit);
                draw("bristles", glow);
                slide("bead", 1.25f * hit, -.19f * wave - 1.12f * open + .98f * hit, glow);
                pop();
            }
            case ASTROLABE -> {
                wheel(18, 0);
                hinge("pointer", 18, 0, 54 + 3 * wave + 77 * open - 84 * hit, glow);
                jaws(21.375f, 4.9375f, 10 * open - 12 * hit);
                slide("slide", -1.125f * open + 2.125f * hit, 0, glow);
                push();
                rotate(Axis.ZP, 2 * wave - 6 * open + 14 * hit, 8.5f, -1.25f, 0);
                draw("flask", light);
                slide("liquid", 0, .48f * open - .51f * hit, glow);
                pop();
            }
            case LUCENT -> {
                wheel(6.125f, 0);
                jaws(6.125f, 0, 3.85f * open - 4.3f * hit);
                slide("slide", .87f * open + .79f * hit, 0, glow);
            }
        }
    }

    private void rib(String part, float x, float phase) {
        float tremor = stroke.reduced() ? 0 : Mth.sin(time * (.21f + .1f * open) + phase);
        hinge(part, x, 0, tremor * (3 + 11 * open) + 6 * hit, light);
    }
}
