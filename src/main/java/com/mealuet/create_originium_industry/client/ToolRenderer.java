package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.item.ToolDrive;
import com.mealuet.create_originium_industry.item.ToolMotion.Drive;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

import java.util.List;

final class ToolRenderer extends HeldItemExtension {
    private static final ModelResourceLocation DRILL = HandParts.model("impact_drill_body");
    private static final ModelResourceLocation BIT = HandParts.model("impact_drill_head");
    private static final ModelResourceLocation SAW = HandParts.model("flywheel_saw_body");
    private static final ModelResourceLocation BLADE = HandParts.model("flywheel_saw_head");
    private static final ModelResourceLocation WAND = HandParts.model("debug_wand_body");
    private static final ModelResourceLocation PROBE = HandParts.model("debug_wand_head");
    private static final ModelResourceLocation VENTS = HandParts.model("vents");
    private static final ModelResourceLocation HOT = HandParts.model("vents_hot");

    static void models(ModelEvent.RegisterAdditional event) {
        List.of(DRILL, BIT, SAW, BLADE, WAND, PROBE, VENTS, HOT).forEach(event::register);
    }

    static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new ToolRenderer(), COIItems.IMPACT_DRILL.get(), COIItems.FLYWHEEL_SAW.get(),
                COIItems.ORIGINIUM_DEBUG_WAND.get());
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm,
                                           ItemStack stack, float t, float equip, float swing) {
        var motion = ToolAnimations.motion(stack);
        float sign = arm == HumanoidArm.RIGHT ? 1 : -1;
        float load = motion.load(t);
        float sweep = load * Mth.sin(swing * Mth.PI);
        float strike = COIClientOptions.reduceFlicker() ? 0 : motion.stroke(t);
        float lower = equip * (1 - load);
        pose.translate(.56f * sign, -.52f - .6f * lower, -.72f);
        switch (motion.drive()) {
            case DRILL -> {
                pose.translate(-sign * .166f * load, 0, -.06f * load + strike * .019f);
                pose.mulPose(Axis.XP.rotationDegrees(-19 * load + strike * 1.1f));
                pose.mulPose(Axis.ZP.rotationDegrees(sign * (7 * load - 2 * sweep)));
            }
            case SAW -> {
                pose.translate(-sign * (.1f * load + .22f * sweep), -.045f * load - .115f * sweep, -.06f * load);
                pose.mulPose(Axis.YP.rotationDegrees(sign * (9 * load + 22 * sweep)));
                pose.mulPose(Axis.ZP.rotationDegrees(sign * (7 * load + 34 * sweep)));
                pose.mulPose(Axis.XP.rotationDegrees(-14 * load - 15 * sweep));
            }
            case PROBE -> {
                pose.translate(-sign * .09f * load, -.032f * load, -.043f * load);
                pose.mulPose(Axis.XP.rotationDegrees(-20 * load));
            }
        }
        return true;
    }

    @Override
    void draw(HandParts parts, ItemDisplayContext context, float t) {
        var motion = ToolAnimations.motion(parts.stack());
        var pose = parts.pose();
        var level = Minecraft.getInstance().level;
        float time = level == null ? 0 : (level.getGameTime() % 80 + t) * Mth.TWO_PI / 80;
        float pulse = COIClientOptions.reduceFlicker() ? .5f : .5f + .5f * Mth.sin(3 * time);
        boolean hot = ToolDrive.engaged(parts.stack());

        if (motion.drive() != Drive.PROBE) {
            parts.draw(motion.drive() == Drive.DRILL ? DRILL : SAW);
            int light = (int) (7 + 4 * motion.load(t) + motion.heat(t) * (2 + 2 * pulse));
            parts.draw(hot ? HOT : VENTS, lit(parts.light(), light));
        }
        pose.pushPose();
        switch (motion.drive()) {
            case DRILL -> {
                pose.translate(0, motion.stroke(t) / 16, 0);
                pose.mulPose(Axis.YP.rotationDegrees(motion.angle(t)));
                parts.draw(BIT);
            }
            case SAW -> {
                // The hub and guard are stationary. The axle is at (8,15,8) in the model.
                pose.translate(0, 7 / 16f, 0);
                pose.mulPose(Axis.ZP.rotationDegrees(-motion.angle(t)));
                pose.translate(0, -7 / 16f, 0);
                parts.draw(BLADE);
            }
            case PROBE -> {
                parts.draw(WAND);
                pose.translate(0, (.12f * Mth.sin(time) + .95f * motion.load(t)) / 16, 0);
                parts.draw(PROBE, lit(parts.light(), (int) (9 + 6 * motion.load(t))));
            }
        }
        pose.popPose();
    }

    private static int lit(int light, int minimum) {
        return LightTexture.pack(Math.max(minimum, LightTexture.block(light)), LightTexture.sky(light));
    }
}
