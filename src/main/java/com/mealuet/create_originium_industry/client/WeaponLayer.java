package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.item.RapierItem;
import com.mealuet.create_originium_industry.item.animation.RapierStroke;
import com.mealuet.create_originium_industry.item.animation.TideStroke;
import com.mealuet.create_originium_industry.item.animation.WeaponGrip;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.model.CompositeModel;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/** Share grip positions between the skin, equipment layers and the animated meshes. */
public final class WeaponLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final Map<PlayerModel<?>, Frame> POSES = new WeakHashMap<>();

    private WeaponLayer(PlayerRenderer renderer) {
        super(renderer);
    }

    static void register(EntityRenderersEvent.AddLayers event) {
        POSES.clear();
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) renderer.addLayer(new WeaponLayer(renderer));
        }
    }

    @FunctionalInterface
    private interface Animation {
        void draw(HandParts parts, CompositeModel.Baked mesh);
    }

    private record Held(HumanoidArm arm, ItemStack stack, CompositeModel.Baked mesh,
                        WeaponGrip grip, Animation animation) {
        void draw(PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            var center = grip.center();
            pose.translate(center.x / 16, center.y / 16, center.z / 16);
            pose.mulPose(grip.attitude());
            var parts = new HandParts(stack, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            animation.draw(parts, mesh);
            pose.popPose();
        }
    }

    private record Frame(int owner, Held main, Held off) {
        Held weapon(HumanoidArm arm) {
            if (main != null && main.arm == arm) return main;
            if (off != null && off.arm == arm) return off;
            return null;
        }

        Vector3f hand(HumanoidArm arm) {
            var held = weapon(arm);
            if (held != null) return held.grip.leading();
            return main != null ? main.grip.trailing() : off.grip.trailing();
        }
    }

    private static Vector3f shoulder(PlayerModel<?> model, HumanoidArm arm) {
        ModelPart bone = arm == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        return new Vector3f(-bone.x, 0, bone.z);
    }

    private static Frame frame(AbstractClientPlayer player, PlayerModel<?> model, float t) {
        var actor = WeaponActor.of(player);
        if (actor == null || player.isSpectator() || player.isSleeping()) return null;
        var main = held(player, actor.motion(player, InteractionHand.MAIN_HAND, t), model, t, true);
        var off = main != null && main.grip.trailing() != null ? null
                : held(player, actor.motion(player, InteractionHand.OFF_HAND, t), model, t, false);
        if (off != null && off.grip.trailing() != null) main = null;
        if (main == null && off == null) return null;
        return new Frame(player.getId(), main, off);
    }

    private static Held held(AbstractClientPlayer player, WeaponActor.Motion motion, PlayerModel<?> model,
                             float t, boolean main) {
        if (motion == null) return null;
        var mc = Minecraft.getInstance();
        var baked = mc.getItemRenderer().getModel(motion.stack(), player.level(), player, player.getId());
        if (!(baked instanceof CompositeModel.Baked mesh) || mesh.getPart("steel") == null) return null;
        var arm = main ? player.getMainArm() : player.getMainArm().getOpposite();
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        if (motion.gun() != null) {
            var action = motion.gun().sample(player, motion, t);
            var grip = model == null ? action.camera(side)
                    : action.body(side, shoulder(model, arm), model.head.yRot, model.head.xRot);
            return new Held(arm, motion.stack(), mesh, grip,
                    (parts, bakedGun) -> WatchlightRenderer.draw(parts, bakedGun, action, side));
        }
        if (motion.stack().getItem() instanceof RapierItem) {
            var action = RapierStroke.at(player.tickCount + t, player.walkAnimation.position(t), player.walkAnimation.speed(t),
                    motion.draw(), motion.recovery(), motion.swing(), COIClientOptions.reduceFlicker());
            var grip = model == null ? action.camera(side)
                    : action.body(side, shoulder(model, arm), model.head.yRot, model.head.xRot);
            return new Held(arm, motion.stack(), mesh, grip, (parts, foil) -> RapierRenderer.draw(parts, foil, action));
        }
        // Two hands at rest. A shield or food temporarily borrows the supporting arm.
        boolean both = main ? !player.isUsingItem() || player.getUsedItemHand() != InteractionHand.OFF_HAND
                : player.getMainHandItem().isEmpty();
        var stroke = TideStroke.at(player.tickCount + t, player.walkAnimation.position(t), player.walkAnimation.speed(t),
                motion.draw(), motion.recovery(), motion.swing(), COIClientOptions.reduceFlicker());
        var grip = model == null ? stroke.camera(side, both)
                : stroke.body(side, shoulder(model, arm), model.head.yRot, model.head.xRot, both);
        return new Held(arm, motion.stack(), mesh, grip,
                (parts, blade) -> TidesplitterRenderer.draw(parts, blade, stroke));
    }

    /** Called after vanilla walking, crouching, attack rotation and sleeve setup. */
    public static void prepare(PlayerModel<?> model, AbstractClientPlayer player, float age) {
        // PlayerRenderer.renderHand requests a neutral (age zero) pose for a single arm.
        if (age == 0) return;
        var frame = frame(player, model, Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true));
        if (frame == null) {
            POSES.remove(model);
            return;
        }
        POSES.put(model, frame);
        boolean slim = player.getSkin().model() == PlayerSkin.Model.SLIM;
        for (var arm : HumanoidArm.values()) {
            var wrist = frame.hand(arm);
            if (wrist == null) continue;
            boolean right = arm == HumanoidArm.RIGHT;
            var angles = WeaponGrip.modelAngles(shoulder(model, arm), wrist, right ? 1 : -1, slim);
            var bone = right ? model.rightArm : model.leftArm;
            bone.setRotation(angles.x, angles.y, angles.z);
            (right ? model.rightSleeve : model.leftSleeve).copyFrom(bone);
        }
    }

    /** Suppress only a hand that has an actual replacement in this model's render pass. */
    public static boolean occupied(PlayerModel<?> model, int owner, HumanoidArm arm) {
        var frame = POSES.get(model);
        return frame != null && frame.owner == owner && frame.hand(arm) != null;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float swing, float amount, float t, float age, float yaw, float pitch) {
        var model = getParentModel();
        var frame = POSES.get(model);
        if (frame == null || frame.owner != player.getId()) return;
        pose.pushPose();
        pose.translate(0, model.rightArm.y / 16, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        if (frame.main != null) frame.main.draw(pose, buffers, light);
        if (frame.off != null) frame.off.draw(pose, buffers, light);
        pose.popPose();
    }

    static void firstPerson(RenderHandEvent event) {
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || player.isScoping() || player.isAutoSpinAttack()) return;
        var frame = frame(player, null, event.getPartialTick());
        if (frame == null) return;
        var arm = event.getHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        var wrist = frame.hand(arm);
        if (wrist == null) return;
        event.setCanceled(true);
        if (!player.isInvisible() && mc.getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)
            drawHand(event, renderer, player, arm, wrist);
        var weapon = frame.weapon(arm);
        if (weapon != null) weapon.draw(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight());
    }

    private static void drawHand(RenderHandEvent event, PlayerRenderer renderer, AbstractClientPlayer player,
                                 HumanoidArm arm, Vector3f wrist) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        var pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(wrist.x / 16, wrist.y / 16, wrist.z / 16);
        var direction = new Vector3f(wrist).sub(side * 10.5f, -11.25f, .1f);
        pose.mulPose(new Quaternionf().rotationTo(0, -1, 0, direction.x, direction.y, direction.z));
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        // Undo the neutral shoulder pivot and vanilla arm bob. Rendering through
        // PlayerRenderer keeps actual sleeves, skin width and RenderArmEvent layers.
        float inset = player.getSkin().model() == PlayerSkin.Model.SLIM ? .5f : 1;
        pose.translate(side * inset / 16, -8.72f / 16, 0);
        pose.mulPose(Axis.ZP.rotation(-side * .1f));
        pose.translate(side * 5f / 16, -2f / 16, 0);
        if (arm == HumanoidArm.RIGHT)
            renderer.renderRightHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
        else renderer.renderLeftHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
        pose.popPose();
    }
}
