package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.item.Armament;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.neoforged.neoforge.client.model.CompositeModel;

/** Named baked groups share one origin, in pixels relative to the hand. */
class ArmRig {
    private final HandParts parts;
    private final CompositeModel.Baked model;
    private final PoseStack pose;
    final int pivot, height, light;

    ArmRig(HandParts parts, CompositeModel.Baked model, Armament arm) {
        this.parts = parts;
        this.model = model;
        this.pose = parts.pose();
        pivot = arm.pivot;
        height = arm.crossPivot();
        light = parts.light();
    }

    void begin() {
        push();
        move(pivot, height, 0);
        draw("steel", light);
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
}
