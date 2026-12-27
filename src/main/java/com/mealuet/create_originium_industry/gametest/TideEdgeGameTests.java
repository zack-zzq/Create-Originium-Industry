package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.item.animation.TideStroke;
import com.mealuet.create_originium_industry.item.animation.WeaponGrip;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3f;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class TideEdgeGameTests {
    private TideEdgeGameTests() {}

    @GameTest(template = "empty", batch = "workshop")
    public static void greatswordCutsWithTheEdgeThroughContact(GameTestHelper helper) {
        for (int side : new int[]{-1, 1}) {
            for (float yaw : new float[]{-1.24f, -.87f, 0, .87f, 1.24f}) {
                for (float pitch : new float[]{-.95f, 0, .95f}) {
                    for (boolean camera : new boolean[]{false, true}) {
                        for (boolean reduced : new boolean[]{false, true}) {
                            for (int i = 0; i <= 20; i++) {
                                float t = 3.2f + i * .1f;
                                var at = pose(side, yaw, pitch, camera, reduced, t);
                                var before = pose(side, yaw, pitch, camera, reduced, t - .02f);
                                var after = pose(side, yaw, pitch, camera, reduced, t + .02f);
                                // In the local blade frame -Y is the sharpened bevel, ±Z are the flats.
                                var travel = middle(after).sub(middle(before));
                                at.attitude().transformInverse(travel);
                                helper.assertTrue(travel.y < -.1f && Math.abs(travel.z) < -.08f * travel.y,
                                        "edge leads the swing through contact");
                            }
                        }
                    }
                }
            }
        }
        helper.succeed();
    }

    private static WeaponGrip pose(int side, float yaw, float pitch, boolean camera, boolean reduced, float t) {
        var stroke = TideStroke.at(t, 0, 0, 1, t / 20, t, reduced);
        return camera ? stroke.camera(side, true)
                : stroke.body(side, new Vector3f(5 * side, 0, 0), yaw, pitch, true);
    }

    private static Vector3f middle(WeaponGrip grip) {
        return grip.attitude().transform(new Vector3f(23, 0, 0)).add(grip.center());
    }
}
