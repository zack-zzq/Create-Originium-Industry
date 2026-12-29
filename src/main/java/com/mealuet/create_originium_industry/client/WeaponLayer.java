package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.item.InquisitionLanternItem;
import com.mealuet.create_originium_industry.item.RapierItem;
import com.mealuet.create_originium_industry.item.ArmamentItem;
import com.mealuet.create_originium_industry.item.OrdnanceItem;
import com.mealuet.create_originium_industry.item.animation.OrdnanceStroke;
import com.mealuet.create_originium_industry.item.RelicCast;
import com.mealuet.create_originium_industry.item.RelicWeaponItem;
import com.mealuet.create_originium_industry.item.animation.LanternStroke;
import com.mealuet.create_originium_industry.item.animation.RapierStroke;
import com.mealuet.create_originium_industry.item.animation.ArmStroke;
import com.mealuet.create_originium_industry.item.animation.RelicStroke;
import com.mealuet.create_originium_industry.item.animation.TideStroke;
import com.mealuet.create_originium_industry.item.animation.WatchlightReload;
import com.mealuet.create_originium_industry.item.animation.WatchlightStroke;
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
        var primary = actor.motion(player, InteractionHand.MAIN_HAND, t);
        var secondary = actor.motion(player, InteractionHand.OFF_HAND, t);
        if (primary != null && secondary != null) {
            Frame pair = null;
            if (primary.gun() != null && secondary.stack().getItem() instanceof InquisitionLanternItem)
                pair = reload(player, model, t, primary, secondary, true);
            if (secondary.gun() != null && primary.stack().getItem() instanceof InquisitionLanternItem)
                pair = reload(player, model, t, secondary, primary, false);
            if (pair != null) return pair;
        }
        var main = held(player, primary, model, t, player.getMainArm());
        var off = main != null && main.grip.trailing() != null ? null
                : held(player, secondary, model, t, player.getMainArm().getOpposite());
        if (off != null && off.grip.trailing() != null) main = null;
        if (main == null && off == null) return null;
        return new Frame(player.getId(), main, off);
    }

    private static CompositeModel.Baked mesh(AbstractClientPlayer player, ItemStack stack) {
        var baked = Minecraft.getInstance().getItemRenderer().getModel(stack, player.level(), player, player.getId());
        return baked instanceof CompositeModel.Baked mesh && mesh.getPart("steel") != null ? mesh : null;
    }

    /** Only the speedloader borrows the lamp hand. At all other times both hands pose independently. */
    private static Frame reload(AbstractClientPlayer player, PlayerModel<?> model, float t,
                                WeaponActor.Motion firearm, WeaponActor.Motion light, boolean primaryGun) {
        var action = firearm.gun().sample(player, firearm, t);
        if (action.latch() == 0 || RelicWeaponItem.occupiesBothHands(firearm.stack())) return null;
        var gunMesh = mesh(player, firearm.stack());
        var lampMesh = mesh(player, light.stack());
        if (gunMesh == null || lampMesh == null) return null;
        var arm = primaryGun ? player.getMainArm() : player.getMainArm().getOpposite();
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        float assist = new WatchlightReload(action, side).assist();
        if (assist == 0) return null;
        var lamp = lantern(player, model, t, light, lampMesh, arm.getOpposite());
        var gun = gun(player, model, firearm, gunMesh, arm, action, lamp.grip.leading());
        var grip = LanternStroke.onWrist(-side, lamp.grip, gun.grip.trailing(), assist);
        var hanging = new Held(lamp.arm, lamp.stack, lamp.mesh, grip, lamp.animation);
        return new Frame(player.getId(), primaryGun ? gun : hanging, primaryGun ? hanging : gun);
    }

    private static Held gun(AbstractClientPlayer player, PlayerModel<?> model, WeaponActor.Motion motion,
                            CompositeModel.Baked mesh, HumanoidArm arm,
                            WatchlightStroke action, Vector3f support) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        var stack = motion.stack();
        if (stack.getItem() instanceof OrdnanceItem item) {
            boolean operating = arm == player.getMainArm()
                    && (!player.isUsingItem() || player.getUsedItemHand() != InteractionHand.OFF_HAND);
            var stroke = new OrdnanceStroke(item.arm, action, motion.gun().shotArt(), side,
                    player.isShiftKeyDown(), operating);
            if (model != null && operating && stroke.rifle()) {
                float angle = stroke.shoulderTurn();
                model.body.yRot = model.jacket.yRot = angle;
                model.rightArm.x = -5 * net.minecraft.util.Mth.cos(angle);
                model.rightArm.z = 5 * net.minecraft.util.Mth.sin(angle);
                model.leftArm.x = -model.rightArm.x;
                model.leftArm.z = -model.rightArm.z;
            }
            var pose = model == null ? stroke.camera(support)
                    : stroke.body(shoulder(model, arm), model.head.yRot, model.head.xRot, support);
            return new Held(arm, stack, mesh, pose, (parts, baked) -> {
                if (model != null) parts.pose().scale(stroke.scale(), stroke.scale(), stroke.scale());
                OrdnanceRenderer.draw(parts, baked, stroke);
            });
        }
        var grip = model == null ? action.camera(side, support)
                : action.body(side, shoulder(model, arm), model.head.yRot, model.head.xRot, support);
        return new Held(arm, stack, mesh, grip, (parts, baked) -> WatchlightRenderer.draw(parts, baked, action, side));
    }

    private static Held lantern(AbstractClientPlayer player, PlayerModel<?> model, float t, WeaponActor.Motion motion,
                                CompositeModel.Baked mesh, HumanoidArm arm) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        var action = LanternStroke.at(player.tickCount + t, player.walkAnimation.position(t), player.walkAnimation.speed(t),
                motion.draw(), motion.swing(), COIClientOptions.reduceFlicker());
        var grip = model == null ? action.camera(side)
                : action.body(side, shoulder(model, arm), model.head.yRot, model.head.xRot);
        boolean camera = model == null;
        return new Held(arm, motion.stack(), mesh, grip,
                (parts, lamp) -> LanternRenderer.draw(parts, lamp, action, camera));
    }

    private static Held held(AbstractClientPlayer player, WeaponActor.Motion motion, PlayerModel<?> model,
                             float t, HumanoidArm arm) {
        if (motion == null) return null;
        var mesh = mesh(player, motion.stack());
        if (mesh == null) return null;
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        if (motion.gun() != null)
            return gun(player, model, motion, mesh, arm, motion.gun().sample(player, motion, t), null);
        if (motion.stack().getItem() instanceof InquisitionLanternItem)
            return lantern(player, model, t, motion, mesh, arm);
        if (motion.stack().getItem() instanceof RapierItem) {
            var action = RapierStroke.at(player.tickCount + t, player.walkAnimation.position(t), player.walkAnimation.speed(t),
                    motion.draw(), motion.recovery(), motion.swing(), COIClientOptions.reduceFlicker());
            var grip = model == null ? action.camera(side)
                    : action.body(side, shoulder(model, arm), model.head.yRot, model.head.xRot);
            return new Held(arm, motion.stack(), mesh, grip, (parts, foil) -> RapierRenderer.draw(parts, foil, action));
        }
        // Two hands at rest. A shield or food temporarily borrows the supporting arm.
        boolean both = arm == player.getMainArm() ? !player.isUsingItem() || player.getUsedItemHand() != InteractionHand.OFF_HAND
                : player.getMainHandItem().isEmpty();
        if (motion.stack().getItem() instanceof RelicWeaponItem item) {
            boolean main = arm == player.getMainArm() && player.getMainHandItem().is(item);
            var cast = main ? RelicCast.active(player) : null;
            var art = cast != null && item.owns(cast.art()) ? cast.art() : null;
            float charge = main ? RelicCast.charge(player, item, t) : 0;
            if (item instanceof ArmamentItem naval) {
                float age = player.tickCount + t;
                var action = ArmStroke.at(naval.arm, age, player.walkAnimation.position(t), player.walkAnimation.speed(t),
                        motion.draw(), motion.recovery(), motion.swing(), motion.backhand(), charge, art,
                        art == null ? 0 : cast.elapsed() + t, COIClientOptions.reduceFlicker());
                var frame = model == null ? ArmStroke.camera(naval.arm, action, side, both)
                        : action.body(side, shoulder(model, arm), model.head.yRot, model.head.xRot, both);
                return new Held(arm, motion.stack(), mesh, frame,
                        (parts, blade) -> ArmRenderer.draw(parts, blade, naval.arm, action, age));
            }
            var stroke = RelicStroke.at(item.twoHanded, player.tickCount + t, player.walkAnimation.position(t),
                    player.walkAnimation.speed(t), motion.draw(), motion.recovery(), motion.swing(), motion.backhand(),
                    charge, art, art == null ? 0 : cast.elapsed() + t, COIClientOptions.reduceFlicker());
            var grip = model == null ? stroke.camera(side, both)
                    : stroke.body(side, shoulder(model, arm), model.head.yRot, model.head.xRot, both);
            return new Held(arm, motion.stack(), mesh, grip, (parts, blade) -> RelicRenderer.draw(parts, blade, stroke, model != null));
        }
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
        var elbow = WeaponGrip.cameraElbow(side);
        var direction = new Vector3f(wrist).sub(elbow).normalize();
        pose.mulPose(new Quaternionf().rotationTo(0, -1, 0, direction.x, direction.y, direction.z));
        pose.mulPose(Axis.ZP.rotationDegrees(180));
        // Undo the neutral shoulder pivot and vanilla arm bob. Rendering through
        // PlayerRenderer keeps actual sleeves, skin width and RenderArmEvent layers.
        float inset = player.getSkin().model() == PlayerSkin.Model.SLIM ? .5f : 1;
        // Extend the cuff past the lower frustum without moving the hand on the grip.
        float back = Math.max(8.72f, (wrist.y - .7f * wrist.z + 2.6f)
                / Math.max(.6f, direction.y - .7f * direction.z));
        float length = Math.min(1.85f, (back + 3.28f) / 12);
        pose.scale(1, length, 1);
        pose.translate(side * inset / 16, -(12 - 3.28f / length) / 16, 0);
        pose.mulPose(Axis.ZP.rotation(-side * .1f));
        pose.translate(side * 5f / 16, -2f / 16, 0);
        if (arm == HumanoidArm.RIGHT)
            renderer.renderRightHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
        else renderer.renderLeftHand(pose, event.getMultiBufferSource(), event.getPackedLight(), player);
        pose.popPose();
    }
}
