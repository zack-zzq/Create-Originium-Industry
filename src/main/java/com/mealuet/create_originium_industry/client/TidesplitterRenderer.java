package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.item.animation.TideStroke;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.model.CompositeModel;

/** Return pistons drive the winding gear and uncover three luminous sight glasses. */
final class TidesplitterRenderer {
    private static final String[] MARKS = {"tide_0", "tide_1", "tide_2"};

    private TidesplitterRenderer() {}

    static void draw(HandParts parts, CompositeModel.Baked model, TideStroke stroke) {
        var pose = parts.pose();
        pose.pushPose();
        // The inventory model is centered on the blade. Move its grip onto the hand.
        pose.translate(13f / 16, 0, 0);
        parts.draw(model.getPart("steel"), parts.light());
        parts.draw(model.getPart("sapphire"), parts.lit((int) (8 + 7 * stroke.recovery())));

        pose.pushPose();
        pose.translate(-stroke.compression() / 16, 0, 0);
        parts.draw(model.getPart("guard"), parts.light());
        pose.popPose();

        pose.pushPose();
        pose.rotateAround(Axis.ZP.rotationDegrees(stroke.gearDegrees()), (8.75f - 13f) / 16, 0, 0);
        parts.draw(model.getPart("gear"), parts.light());
        pose.popPose();

        for (int i = 0; i < MARKS.length; i++) {
            float reveal = Mth.clamp(stroke.recovery() * 3 - i, 0, 1);
            pose.pushPose();
            pose.scale(1, .5f + .5f * reveal, .84f + .16f * reveal);
            parts.draw(model.getPart(MARKS[i]), parts.lit((int) (15 * reveal)));
            pose.popPose();
        }
        pose.popPose();
    }
}
