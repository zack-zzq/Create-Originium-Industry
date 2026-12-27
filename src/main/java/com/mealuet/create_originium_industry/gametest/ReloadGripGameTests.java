package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.item.WatchlightCylinder;
import com.mealuet.create_originium_industry.item.animation.WatchlightReload;
import com.mealuet.create_originium_industry.item.animation.WatchlightStroke;
import com.mealuet.create_originium_industry.item.animation.WeaponGrip;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3f;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class ReloadGripGameTests {
    private ReloadGripGameTests() {}

    @GameTest(template = "empty", batch = "workshop")
    public static void freeHandRacksAndClosesTheCylinder(GameTestHelper helper) {
        for (int side : new int[]{-1, 1}) {
            for (float yaw : new float[]{-1.24f, 0, 1.24f}) {
                for (float pitch : new float[]{-1, 0, 1}) {
                    var shoulder = new Vector3f(side * 5, 0, 0);
                    for (int i = 0; i <= 144; i++) {
                        var stroke = action(i * .25f, 1);
                        var reload = new WatchlightReload(stroke, side);
                        var body = stroke.body(side, shoulder, yaw, pitch);
                        var camera = stroke.camera(side);
                        if (reload.assist() == 0) {
                            helper.assertTrue(body.trailing() == null && camera.trailing() == null, "return the free hand");
                            continue;
                        }
                        helper.assertTrue(Math.abs(shoulder.distance(body.leading()) - WeaponGrip.REACH) < .001,
                                "firing arm stays on the grip");
                        helper.assertTrue(Math.abs(body.trailing().distance(new Vector3f(shoulder).negate())
                                - WeaponGrip.REACH) < .001, "support arm stays full length");
                        if (reload.assist() < 1) continue;
                        for (var grip : new WeaponGrip[]{body, camera}) {
                            var contact = grip.attitude().transform(reload.palm()).add(grip.leading());
                            helper.assertTrue(contact.distance(grip.trailing()) < .001, "support wrist meets hardware");
                        }
                        if (i >= 64 && i <= 96) {
                            helper.assertTrue(reload.loader().distance(reload.feed()) == 0, "the hand carries every round");
                        }
                    }
                }
            }
        }
        var seated = new WatchlightReload(action(24, 1), 1);
        helper.assertTrue(seated.feed().length() == 0, "all cartridges against spindle before withdrawal");
        var withdrawn = new WatchlightReload(action(27, 1), 1);
        helper.assertTrue(withdrawn.feed().length() == 0 && withdrawn.loader().length() > 2, "only collar leaves");
        helper.assertTrue(action(21, 0).camera(1).trailing() == null, "cancellation releases the wrist");
        helper.succeed();
    }

    private static WatchlightStroke action(float load, float latch) {
        return WatchlightStroke.at(0, 0, 0, 1, 0, load, latch, 100, 100, new WatchlightCylinder(2, 2), 6, false);
    }
}
