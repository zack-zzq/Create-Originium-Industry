package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.item.animation.RelicStroke;
import com.mojang.math.Axis;
import net.neoforged.neoforge.client.model.CompositeModel;

/** All pivots use the model's grip coordinates, including the inventory centering offset. */
final class RelicRenderer {
    private RelicRenderer() {}

    static void draw(HandParts parts, CompositeModel.Baked model, RelicStroke stroke) {
        var pose = parts.pose();
        boolean heavy = stroke.heavy();
        float center = heavy ? 11 : 8;
        float open = stroke.load();
        float press = stroke.recoil();
        int lit = parts.lit(Math.round(stroke.reduced() ? 11 : 7 + 3 * stroke.ready() + 5 * open));
        pose.pushPose();
        pose.translate(center / 16, 0, 0);
        parts.draw(model.getPart("steel"), parts.light());
        for (int s = -1; s <= 1; s += 2) {
            pose.pushPose();
            float angle = heavy ? -21 * open + 15 * press : 24 * open - 11 * press;
            pose.rotateAround(Axis.ZP.rotationDegrees(s * angle), ((heavy ? 25.5f : 11.125f) - center) / 16,
                    heavy ? 0 : s * 2.125f / 16, 0);
            parts.draw(model.getPart(s > 0 ? "upper" : "lower"), parts.light());
            pose.popPose();
        }
        pose.pushPose();
        float rotation = stroke.axle() * (stroke.reduced() ? .25f : 1);
        if (heavy) pose.rotateAround(Axis.ZP.rotationDegrees(rotation), (8.5f - center) / 16, 0, 0);
        else pose.mulPose(Axis.XP.rotationDegrees(rotation));
        parts.draw(model.getPart(heavy ? "drum" : "iris"), heavy ? parts.light() : lit);
        pose.popPose();

        pose.pushPose();
        pose.translate((-.82f * open + .9f * press) / 16, 0, 0);
        parts.draw(model.getPart(heavy ? "piston" : "carriage"), parts.light());
        pose.popPose();
        parts.draw(model.getPart(heavy ? "gauge" : "wick"), lit);
        pose.popPose();
    }
}
