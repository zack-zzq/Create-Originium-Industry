package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.item.WatchlightCylinder;
import com.mealuet.create_originium_industry.item.animation.WatchlightStroke;
import com.mealuet.create_originium_industry.network.WatchlightCyclePayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.model.CompositeModel;

import static com.mealuet.create_originium_industry.item.animation.WeaponGrip.ease;

/** Local X is the bore. The yoke hinges below it and the spindle turns inside the yoke. */
public final class WatchlightRenderer {
    private static final float X = 5.375f, Y = .625f;

    private WatchlightRenderer() {}

    public static void signal(Player player, WatchlightCyclePayload packet) {
        if (!(player instanceof AbstractClientPlayer client)) return;
        var actor = WeaponActor.of(client);
        if (actor != null) actor.signal(client, packet);
    }

    static void draw(HandParts parts, CompositeModel.Baked model, WatchlightStroke action, int side) {
        var pose = parts.pose();
        pose.pushPose();
        pose.translate(X / 16, Y / 16, 0);
        parts.draw(model.getPart("steel"), parts.light());

        pose.pushPose();
        pose.translate(-.44f * action.recoil() / 16, 0, 0);
        parts.draw(model.getPart("barrel"), parts.lit(Math.round(12 * action.focus())));
        if (action.shot() < (action.reduced() ? .55f : 1.65f)) {
            parts.draw(model.getPart("flash"), parts.lit(15));
        }
        pose.popPose();

        pose.pushPose();
        pose.rotateAround(Axis.ZP.rotationDegrees(35 * action.cock()), -X / 16, (2.75f - Y) / 16, 0);
        parts.draw(model.getPart("hammer"), parts.light());
        pose.popPose();
        pose.pushPose();
        pose.rotateAround(Axis.ZP.rotationDegrees(-24 * action.lift()), (2 - X) / 16, (.875f - Y) / 16, 0);
        parts.draw(model.getPart("trigger"), parts.light());
        pose.popPose();

        pose.rotateAround(Axis.XP.rotationDegrees(-side * 66 * action.open()), 0, (.125f - Y) / 16, 0);
        parts.draw(model.getPart("crane"), parts.light());
        spin(pose, action.degrees());
        parts.draw(model.getPart("cylinder"), parts.light());
        pose.pushPose();
        pose.translate(-action.extractor() / 16, 0, 0);
        parts.draw(model.getPart("extractor"), parts.light());
        pose.popPose();
        loader(parts, model, action);
        for (int slot = 0; slot < WatchlightCylinder.CAPACITY; ++slot) {
            cartridge(parts, model, action, slot);
        }
        pose.popPose();
    }

    private static void spin(PoseStack pose, float degrees) {
        pose.rotateAround(Axis.XP.rotationDegrees(degrees), 0, (2.5f - Y) / 16, 0);
    }

    /** A spring clip lets the player charge the cylinder even with the lantern in the other hand. */
    private static void loader(HandParts parts, CompositeModel.Baked model, WatchlightStroke action) {
        if (action.incoming() == 0 || action.load() <= 17 || action.load() >= 28) return;
        float away = ease((action.load() - 24) / 4);
        float scale = ease(action.insert() * 4) * (1 - away) * ease(action.latch());
        if (scale < .001f) return;
        var pose = parts.pose();
        pose.pushPose();
        float travel = 5 * (1 - action.insert()) + away * 3;
        pose.translate((1 - X - travel) / 16, (2.5f - Y - away * 2) / 16, 0);
        pose.scale(scale, scale, scale);
        pose.mulPose(Axis.ZP.rotationDegrees(away * 51));
        pose.translate((X - 1) / 16, (Y - 2.5f) / 16, 0);
        parts.draw(model.getPart("loader"), parts.light());
        pose.popPose();
    }

    private static void cartridge(HandParts parts, CompositeModel.Baked model, WatchlightStroke action, int slot) {
        var pose = parts.pose();
        boolean inserting = action.load() >= 16;
        var cylinder = action.cylinder();
        if (inserting && slot >= action.incoming() || !inserting && slot >= cylinder.loaded()) return;
        if (inserting && action.insert() <= 0 || !inserting && action.eject() >= 1) return;
        pose.pushPose();
        spin(pose, 60 * slot);
        float scale = 1;
        float travel = 0;
        if (inserting) {
            float in = action.insert();
            scale = ease(in * 4) * ease(action.latch());
            travel = (1 - in) * 5;
        } else if (action.eject() > 0) {
            float out = action.eject();
            travel = out * (3.75f + .33f * slot);
            scale = 1 - ease((out - .6f) / .4f);
            pose.translate(0, out * out * .16f, 0);
            pose.rotateAround(Axis.ZP.rotationDegrees(64 * out * out), (2 - X) / 16, (3.3125f - Y) / 16, 0);
        }
        if (scale > .001f) {
            pose.translate(-travel / 16, 0, 0);
            if (scale < 1) {
                pose.translate((2 - X) / 16, (3.3125f - Y) / 16, 0);
                pose.scale(scale, scale, scale);
                pose.translate((X - 2) / 16, (Y - 3.3125f) / 16, 0);
            }
            parts.draw(model.getPart("casing"), parts.light());
            if (inserting || slot >= cylinder.spent()) parts.draw(model.getPart("charge"), parts.lit(13));
        }
        pose.popPose();
    }
}
