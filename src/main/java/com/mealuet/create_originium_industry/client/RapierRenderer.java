package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.item.animation.RapierStroke;
import com.mojang.math.Axis;
import net.neoforged.neoforge.client.model.CompositeModel;

final class RapierRenderer {
    private static final float CENTER = 10.25f;

    private RapierRenderer() {}

    static void draw(HandParts parts, CompositeModel.Baked model, RapierStroke action) {
        var pose = parts.pose();
        pose.pushPose();
        pose.translate(CENTER / 16, 0, 0);
        parts.draw(model.getPart("steel"), parts.light());
        parts.draw(model.getPart("gem"), parts.lit(Math.round(6 + 9 * action.recovery())));
        for (int sign = -1; sign <= 1; sign += 2) {
            pose.pushPose();
            // The longer bow needs less angular travel to clear the knuckles.
            float sweep = action.spread() * (sign > 0 ? -.74f : 1.12f);
            pose.rotateAround(Axis.ZP.rotationDegrees(sweep),
                    (3.5f - CENTER) / 16, sign * .875f / 16, 0);
            parts.draw(model.getPart(sign > 0 ? "upper" : "lower"), parts.light());
            pose.popPose();
        }
        pose.translate(action.travel() / 16, 0, 0);
        parts.draw(model.getPart("foil"), parts.lit(action.reduced() ? 0 : Math.round(13 * action.thrust())));
        pose.popPose();
    }
}
