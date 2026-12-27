package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.item.animation.LanternStroke;
import com.mojang.math.Axis;
import net.neoforged.neoforge.client.model.CompositeModel;

final class LanternRenderer {
    private LanternRenderer() {}

    static void draw(HandParts parts, CompositeModel.Baked mesh, LanternStroke motion, boolean camera) {
        var pose = parts.pose();
        pose.pushPose();
        if (camera) pose.scale(.77f, .77f, .77f);
        // The baked model is centered for the inventory. Carry it from the handle.
        pose.translate(0, -6.25f / 16, 0);
        parts.draw(mesh.getPart("steel"), parts.light());
        pose.rotateAround(Axis.XP.rotationDegrees(motion.swing()), 0, 2.75f / 16, 0);
        parts.draw(mesh.getPart("frame"), parts.light());
        parts.draw(mesh.getPart("panes"), parts.lit(11 + Math.round(motion.flame())));
        pose.translate(0, motion.flame() * .18f / 16, 0);
        parts.draw(mesh.getPart("flame"), parts.lit(15));
        pose.popPose();
    }
}
