package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.item.WatchlightCylinder;
import com.mealuet.create_originium_industry.item.animation.WatchlightReload;
import com.mealuet.create_originium_industry.item.animation.WatchlightStroke;
import com.mealuet.create_originium_industry.network.WatchlightCyclePayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.model.CompositeModel;
import org.joml.Vector3f;

import static com.mealuet.create_originium_industry.item.animation.WeaponGrip.ease;

/** Local X is the bore. The yoke hinges below it and the spindle turns inside the yoke. */
public final class WatchlightRenderer {
    private static final float X = 5.375f, Y = .625f;

    private WatchlightRenderer() {}

    public static void signal(Player player, WatchlightCyclePayload packet) {
        if (!(player instanceof AbstractClientPlayer client)) return;
        WeaponActor.signal(client, packet);
    }

    static void draw(HandParts parts, CompositeModel.Baked model, WatchlightStroke action, int side) {
        var pose = parts.pose();
        pose.pushPose();
        var reload = new WatchlightReload(action, side);
        translate(pose, reload.mount().add(X, Y, 0));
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
        pose.rotateAround(Axis.ZP.rotationDegrees(-24 * (1 - ease((action.shot() - 1) / 3))), (2 - X) / 16, (.875f - Y) / 16, 0);
        parts.draw(model.getPart("trigger"), parts.light());
        pose.popPose();

        loader(parts, model, reload);
        pose.pushPose();
        hinge(pose, reload);
        parts.draw(model.getPart("crane"), parts.light());
        spin(pose, action.degrees());
        parts.draw(model.getPart("cylinder"), parts.light());
        pose.pushPose();
        pose.translate(-action.extractor() / 16, 0, 0);
        parts.draw(model.getPart("extractor"), parts.light());
        pose.popPose();
        pose.popPose();

        // The collar can withdraw while the rounds stay in their chambers.
        for (int slot = 0; slot < WatchlightCylinder.CAPACITY; ++slot) {
            pose.pushPose();
            if (action.inLoader(slot)) translate(pose, reload.feed());
            hinge(pose, reload);
            spin(pose, action.degrees());
            cartridge(parts, model, action, slot);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void translate(PoseStack pose, Vector3f v) {
        pose.translate(v.x / 16, v.y / 16, v.z / 16);
    }

    private static void hinge(PoseStack pose, WatchlightReload reload) {
        pose.rotateAround(Axis.XP.rotationDegrees(reload.hinge()), 0, (.125f - Y) / 16, 0);
    }

    private static void spin(PoseStack pose, float degrees) {
        pose.rotateAround(Axis.XP.rotationDegrees(degrees), 0, (2.5f - Y) / 16, 0);
    }

    private static float visible(WatchlightStroke action) {
        return ease((action.load() - 16) / 1.5f) * ease(action.latch());
    }

    private static void loader(HandParts parts, CompositeModel.Baked model, WatchlightReload reload) {
        var action = reload.stroke();
        if (action.incoming() == 0 || action.load() <= 16 || action.load() >= 27) return;
        float scale = visible(action) * (1 - ease((action.load() - 25.5f) / 1.5f));
        if (scale < .001f) return;
        var pose = parts.pose();
        pose.pushPose();
        translate(pose, reload.loader());
        hinge(pose, reload);
        spin(pose, action.degrees());
        pose.translate((1 - X) / 16, (2.5f - Y) / 16, 0);
        pose.scale(scale, scale, scale);
        pose.mulPose(Axis.ZP.rotationDegrees(reload.withdraw() * 42));
        pose.translate((X - 1) / 16, (Y - 2.5f) / 16, 0);
        parts.draw(model.getPart("loader"), parts.light());
        pose.popPose();
    }

    private static void cartridge(HandParts parts, CompositeModel.Baked model, WatchlightStroke action, int slot) {
        var pose = parts.pose();
        boolean inserting = action.load() >= 16;
        var cylinder = action.cylinder();
        if (inserting && slot >= action.incoming() || !inserting && slot >= cylinder.loaded()) return;
        if (action.ejecting(slot) && action.eject() >= 1) return;
        pose.pushPose();
        spin(pose, 60 * slot);
        float scale = 1;
        float travel = 0;
        if (action.inLoader(slot)) {
            scale = visible(action);
        } else if (action.ejecting(slot) && action.eject() > 0) {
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
