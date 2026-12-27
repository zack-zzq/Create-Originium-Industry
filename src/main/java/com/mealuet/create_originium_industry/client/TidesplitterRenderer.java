package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.index.COIItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** The three tide marks show the same recovery as the attack indicator. */
final class TidesplitterRenderer extends HeldItemExtension {
    private static final ModelResourceLocation BLADE = HandParts.model("tide_body");
    private static final ModelResourceLocation GUARD = HandParts.model("tide_guard");
    private static final List<ModelResourceLocation> MARKS = List.of(HandParts.model("tide_channel_0"),
            HandParts.model("tide_channel_1"), HandParts.model("tide_channel_2"));
    private static final Map<AbstractClientPlayer, Tide> HOLDERS = new WeakHashMap<>();
    private static final Map<ItemStack, Tide> RENDERED = new WeakHashMap<>();

    private static final class Tide {
        float last, now;
        float swingFrom, swingTo;

        static float cut(float phase) {
            return ease(phase / .36f) * ease((1 - phase) / .6f);
        }

        private static float ease(float progress) {
            float s = Mth.clamp(progress, 0, 1);
            return s * s * (3 - 2 * s);
        }

        void tick(AbstractClientPlayer player) {
            boolean main = player.swingingArm == InteractionHand.MAIN_HAND;
            swingFrom = main ? player.getAttackAnim(0) : 0;
            swingTo = main ? player.getAttackAnim(1) : 0;
            last = now;
            if (player == Minecraft.getInstance().player) {
                now = player.getAttackStrengthScale(.5f);
            } else if (player.swinging && player.swingingArm == InteractionHand.MAIN_HAND && player.swingTime == 0) {
                // Spectators see the swing packet but don't run the other player's attack code.
                now = 0;
            } else {
                now = Math.min(1, now + 1 / player.getCurrentItemAttackStrengthDelay());
            }
        }
    }

    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player)) return;
        ItemStack stack = player.getMainHandItem();
        if (!stack.is(COIItems.TIDESPLITTER.get())) {
            HOLDERS.remove(player);
            return;
        }
        var tide = HOLDERS.computeIfAbsent(player, ignored -> new Tide());
        tide.tick(player);
        RENDERED.put(stack, tide);
    }

    private static Tide resolve(ItemStack stack) {
        var tide = RENDERED.get(stack);
        if (tide != null) return tide;
        // A durability correction can replace the stack between two client ticks, mid-swing.
        for (var entry : HOLDERS.entrySet()) {
            if (entry.getKey().getMainHandItem() == stack) {
                RENDERED.put(stack, entry.getValue());
                return entry.getValue();
            }
        }
        return null;
    }

    private static float charge(ItemStack stack, float t) {
        var tide = resolve(stack);
        return tide == null ? 1 : Mth.lerp(t, tide.last, tide.now);
    }

    static void models(ModelEvent.RegisterAdditional event) {
        event.register(BLADE);
        event.register(GUARD);
        MARKS.forEach(event::register);
    }

    static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new TidesplitterRenderer(), COIItems.TIDESPLITTER.get());
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm,
                                           ItemStack stack, float t, float equip, float swing) {
        float sign = arm == HumanoidArm.RIGHT ? 1 : -1;
        float ready = charge(stack, t);
        float cut = Tide.cut(swing);
        float arc = cut * Mth.sin(Mth.TWO_PI * swing);
        // Vanilla drops a slow sword out of view for most of its recovery. Keep the gauge in sight.
        float lower = player.getItemInHand(arm == player.getMainArm()
                ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND).is(stack.getItem()) ? 0 : equip;
        pose.translate(sign * (.55f - .32f * cut), -.54f + .055f * ready + .055f * arc - .6f * lower,
                -.72f - .04f * cut);
        pose.mulPose(Axis.YP.rotationDegrees(sign * (17 * cut - 5 * ready)));
        pose.mulPose(Axis.ZP.rotationDegrees(sign * (34 * cut - 5 * ready)));
        pose.mulPose(Axis.XP.rotationDegrees(-13 * cut - 4 * (1 - ready)));
        return true;
    }

    @Override
    void draw(HandParts parts, ItemDisplayContext context, float t) {
        float charge = charge(parts.stack(), t);
        var pose = parts.pose();
        var tide = resolve(parts.stack());
        if (tide != null && (context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND)) {
            // Roll the blade forward around the grip as the vanilla arm rises.
            float sign = context == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND ? 1 : -1;
            pose.translate(0, -.25, 0);
            float phase = Mth.lerp(t, tide.swingFrom, tide.swingTo);
            // The arm peaks early in the vanilla swing. Lead it a little to keep the point out front.
            float roll = Tide.ease(phase / .28f) * Tide.ease((1 - phase) / .63f);
            pose.mulPose(Axis.ZP.rotationDegrees(-sign * 97 * roll));
            pose.translate(0, .25, 0);
        }
        parts.draw(BLADE);
        pose.pushPose();
        pose.translate(0, -.65f * (1 - charge) / 16, 0);
        parts.draw(GUARD);
        pose.popPose();
        // Pressure pushes the inlay out through the dark channels, one segment at a time.
        for (int i = 0; i < MARKS.size(); ++i) {
            float reveal = Mth.clamp(charge * 3 - i, 0, 1);
            if (reveal == 0) continue;
            float pivot = (11.625f + 3.375f * i - 8) / 16;
            pose.pushPose();
            pose.translate(0, pivot, 0);
            pose.scale(1, reveal, 1);
            pose.translate(0, -pivot, 0);
            parts.draw(MARKS.get(i), parts.lit((int) (8 + 7 * reveal)));
            pose.popPose();
        }
    }
}
