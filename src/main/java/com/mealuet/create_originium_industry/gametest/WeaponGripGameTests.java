package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.item.WatchlightCylinder;
import com.mealuet.create_originium_industry.item.WatchlightItem;
import com.mealuet.create_originium_industry.item.animation.LanternStroke;
import com.mealuet.create_originium_industry.item.animation.RapierStroke;
import com.mealuet.create_originium_industry.item.animation.TideStroke;
import com.mealuet.create_originium_industry.item.animation.WatchlightReload;
import com.mealuet.create_originium_industry.item.animation.WatchlightStroke;
import com.mealuet.create_originium_industry.item.animation.WeaponGrip;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Check the exact shoulder and wrist math on a headless dedicated server. */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class WeaponGripGameTests {
    private WeaponGripGameTests() {}

    @GameTest(template = "empty", batch = "workshop")
    public static void lanternPairsAndTravelsWithTheSupportingWrist(GameTestHelper helper) {
        var light = LanternStroke.at(0, 0, 0, 1, 100, false);
        var foil = RapierStroke.at(0, 0, 0, 1, 1, 100, false);
        for (int side : new int[]{1, -1}) {
            var shoulder = new Vector3f(5 * side, 0, 0);
            var other = new Vector3f(shoulder).negate();
            for (boolean camera : new boolean[]{true, false}) {
                var blade = camera ? foil.camera(side) : foil.body(side, shoulder, 0, 0);
                var lamp = camera ? light.camera(-side) : light.body(-side, other, 0, 0);
                helper.assertTrue(blade.center().x * side > 0 && lamp.center().x * side < 0, "uncrossed thrust");
                for (int i = 0; i <= 48; ++i) {
                    var aiming = WatchlightStroke.at(0, 0, 0, 1, i / 4f, 0, 0, 100, 100,
                            new WatchlightCylinder(6, 0), 0, false);
                    var recoil = WatchlightStroke.at(0, 0, 0, 1, 0, 0, 0, i / 4f, 100,
                            new WatchlightCylinder(6, 1), 0, false);
                    for (var pose : new WatchlightStroke[]{aiming, recoil}) {
                        var single = camera ? pose.camera(side) : pose.body(side, shoulder, 0, 0);
                        var paired = camera ? pose.camera(side, lamp.leading())
                                : pose.body(side, shoulder, 0, 0, lamp.leading());
                        helper.assertTrue(single.equals(paired), "same aim with and without a lantern");
                        // In first person the bore reaches the optical axis, never the lamp side.
                        float lateral = paired.leading().x * side;
                        if (camera && pose.focus() == 1) helper.assertTrue(lateral == 0, "iron sights centered");
                        else helper.assertTrue(lateral > 0, "firearm stays on its own side");
                        helper.assertTrue(paired.trailing() == null && lamp.leading().x * side < 0, "free lamp arm");
                    }
                }
                for (int i = 0; i <= 144; ++i) {
                    var action = WatchlightStroke.at(0, 0, 0, 1, 0, i / 4f, 1, 100, 100,
                            new WatchlightCylinder(6, 6), 6, false);
                    var fire = camera ? action.camera(side, lamp.leading())
                            : action.body(side, shoulder, 0, 0, lamp.leading());
                    var link = new WatchlightReload(action, side);
                    var carry = LanternStroke.onWrist(-side, lamp, fire.trailing(), link.assist());
                    if (i == 0 || i == 144) {
                        helper.assertTrue(fire.center().x * side > 0 && carry.equals(lamp), "return to separate grips");
                        helper.assertTrue(carry.leading().distance(carry.center()) < 2.25f, "lamp in palm");
                    }
                    if (link.assist() == 1) {
                        helper.assertTrue(carry.leading().equals(fire.trailing()), "same hand");
                        helper.assertTrue(carry.center().distance(fire.trailing()) > 3, "bail clears loader");
                    }
                    if (!camera)
                        helper.assertTrue(Math.abs(other.distance(carry.leading()) - WeaponGrip.REACH) < .001, "arm length");
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "workshop")
    public static void focusedBarrelPointsWhereTheHeadLooks(GameTestHelper helper) {
        var raised = WatchlightStroke.at(0, 0, 0, 1, WatchlightItem.FOCUS_TICKS, 0, 0,
                100, 100, new WatchlightCylinder(6, 0), 0, false);
        for (int side : new int[]{-1, 1}) {
            for (float yaw : new float[]{-1.3f, -.25f, 0, .25f, 1.3f}) {
                for (float pitch : new float[]{-1.55f, -.9f, 0, .9f, 1.55f}) {
                    var shoulder = new Vector3f(5 * side, 0, 0);
                    var grip = raised.body(side, shoulder, yaw, pitch);
                    var bore = grip.attitude().transformPositiveX(new Vector3f());
                    // ModelPart's head points down -Z. Convert to the grip basis after the rotation.
                    var look = new Vector3f(0, 0, -1).rotateX(pitch).rotateY(yaw).mul(-1, -1, 1);
                    helper.assertTrue(bore.distance(look) < .001, "muzzle follows yaw and pitch");
                    helper.assertTrue(Math.abs(grip.leading().distance(shoulder) - WeaponGrip.REACH) < .001,
                            "wrist stays on grip");
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "workshop")
    public static void greatswordKeepsBothWristsOnTheHaft(GameTestHelper helper) {
        for (int side : new int[]{-1, 1}) {
            for (boolean slim : new boolean[]{false, true}) {
                for (float yaw : new float[]{-1.3f, 0, 1.3f}) {
                    for (float pitch : new float[]{-.9f, 0, .9f}) {
                        var shoulder = new Vector3f(5 * side, 0, 0).rotateY(yaw * .27f);
                        for (int i = 0; i <= 96; i++) {
                            var stroke = TideStroke.at(i * .25f, i * .2f, .8f, Math.min(i / 24f, 1),
                                    i / 96f, Math.max(0, i * .25f - 6), false);
                            var body = stroke.body(side, shoulder, yaw, pitch, true);
                            verifyGrip(helper, body);
                            verifyGrip(helper, stroke.camera(side, true));
                            verifyArm(helper, shoulder, body.leading(), side, slim);
                            verifyArm(helper, new Vector3f(shoulder).negate(), body.trailing(), -side, slim);
                        }
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "workshop")
    public static void thrustExtendsThePointAndLeavesTheSecondHandFree(GameTestHelper helper) {
        for (int side : new int[]{-1, 1}) {
            var shoulder = new Vector3f(side * 5, 0, 0);
            for (int i = 0; i <= 40; ++i) {
                var stroke = RapierStroke.at(0, 0, 0, 1, i / 40f, i * .25f, false);
                var camera = stroke.camera(side);
                var body = stroke.body(side, shoulder, -.65f, .31f);
                helper.assertTrue(camera.trailing() == null && body.trailing() == null, "one hand");
                verifyArm(helper, shoulder, body.leading(), side, true);
                verifyArm(helper, shoulder, body.leading(), side, false);
                if (i == 14) {
                    var tip = camera.attitude().transform(new Vector3f(26.25f + stroke.travel(), 0, 0))
                            .add(camera.center());
                    helper.assertTrue(Math.abs(tip.x) < .6f && Math.abs(tip.y) < .6f && tip.z < -40, "on target");
                    helper.assertTrue(stroke.spread() == 12 && stroke.travel() > 0, "guard opens");
                }
                if (i == 40) helper.assertTrue(stroke.spread() == 0 && stroke.travel() == 0, "return");
            }
        }
        helper.succeed();
    }

    private static void verifyGrip(GameTestHelper helper, WeaponGrip grip) {
        var along = grip.attitude().transform(new Vector3f(WeaponGrip.SPACING, 0, 0));
        var between = new Vector3f(grip.leading()).sub(grip.trailing());
        helper.assertTrue(along.distance(between) < .001, "wrists follow the blade");
        helper.assertTrue(grip.center().distance(new Vector3f(grip.leading()).lerp(grip.trailing(), .5f)) < .001,
                "hands straddle the handle");
    }

    private static void verifyArm(GameTestHelper helper, Vector3f shoulder, Vector3f wrist, int side, boolean slim) {
        var rot = WeaponGrip.modelAngles(shoulder, wrist, side, slim);
        var offset = (slim ? .5f : 1) * side;
        float reach = WeaponGrip.REACH;
        var point = new Vector3f(-offset, (float) Math.sqrt(reach * reach - offset * offset), 0);
        point.rotate(new Quaternionf().rotationZYX(rot.z, rot.y, rot.x)).mul(-1, -1, 1).add(shoulder);
        helper.assertTrue(point.distance(wrist) < .008f, "wrist lies inside an unscaled arm");
    }
}
