package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.entity.BellWarden;
import com.mealuet.create_originium_industry.entity.RuinSentinel.Pose;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;

/** The lamp sits on a gimbal. The hammer hangs in a separate yoke on the long right gauntlet. */
final class BellWardenModel extends HierarchicalModel<BellWarden> {
    private final ModelPart root, body, visor, right, left, hammer, tabard;

    BellWardenModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        visor = body.getChild("visor");
        right = body.getChild("arm-1");
        left = body.getChild("arm1");
        hammer = right.getChild("hammer");
        tabard = body.getChild("tabard");
    }

    static LayerDefinition mesh() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -14, -3, 10, 14, 6)
                .texOffs(34, 0).addBox(-6, -14, -4, 12, 4, 8)
                .texOffs(76, 0).addBox(-5.5f, -3, -3.5f, 11, 3, 7)
                .texOffs(0, 22).addBox(-3, -11, -4.5f, 6, 6, 2),
                PartPose.offset(0, 13, 0));
        body.addOrReplaceChild("tabard", CubeListBuilder.create()
                .texOffs(18, 22).addBox(-3, 0, -1, 6, 8, 1),
                PartPose.offset(0, -.5f, -3));
        body.addOrReplaceChild("visor", CubeListBuilder.create()
                .texOffs(34, 22).addBox(-4, -8, -4, 8, 8, 8)
                .texOffs(68, 22).addBox(-5, -9, -5, 10, 2, 10)
                .texOffs(110, 22).addBox(-1, -12, -1, 2, 3, 2)
                .texOffs(92, 66).addBox(-1, -7, -5, 2, 7, 1),
                PartPose.offset(0, -14, -.5f));
        for (int side : new int[]{-1, 1}) {
            root.addOrReplaceChild("leg" + side, CubeListBuilder.create().mirror(side < 0)
                    .texOffs(0, 41).addBox(-2, 0, -2, 4, 10, 4)
                    .texOffs(18, 41).addBox(-2.5f, 6, -4, 5, 5, 7), PartPose.offset(side * 2.6f, 13, 0));
            var arm = body.addOrReplaceChild("arm" + side, CubeListBuilder.create().mirror(side < 0)
                    .texOffs(44, 41).addBox(-2, -2, -2, 4, 14, 4)
                    .texOffs(62, 41).addBox(-3, -3, -3.5f, 6, 6, 7)
                    .texOffs(90, 41).addBox(-2.5f, 8, -3, 5, 6, 6),
                    PartPose.offset(side * 7.25f, -12, 0));
            body.addOrReplaceChild("coat" + side, CubeListBuilder.create().mirror(side < 0)
                    .texOffs(0, 66).addBox(-3, 0, 0, 6, 15, 1),
                    PartPose.offset(side * 3, -8, 3));
            if (side > 0) continue;
            arm.addOrReplaceChild("hammer", CubeListBuilder.create()
                    .texOffs(16, 66).addBox(-1, -1, -16, 2, 2, 21)
                    .texOffs(64, 66).addBox(-3, -3, -18, 6, 7, 6)
                    .texOffs(0, 92).addBox(-4, 3, -19, 8, 3, 8)
                    .texOffs(34, 92).addBox(-2, -5, -17, 4, 2, 4)
                    .texOffs(54, 92).addBox(-1.5f, -1.5f, 4, 3, 3, 3), PartPose.offset(0, 11, 0));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override public ModelPart root() { return root; }

    private static float ease(float t) {
        return t * t * (3 - 2 * t);
    }

    @Override
    public void setupAnim(BellWarden warden, float walk, float speed, float age, float yaw, float pitch) {
        float part = age - warden.tickCount;
        float raise = 0, swing = 0, slump = 0;
        if (warden.action() == Pose.WINDUP) {
            float t = warden.progress(part, BellWarden.WINDUP);
            // The head comes down in the last fifth of the wind-up, at the server impact tick.
            float fall = ease(Math.max(0, 5 * t - 4));
            raise = ease(Math.min(1, t * 1.65f)) * (1 - fall);
            swing = fall;
        } else if (warden.action() == Pose.STRIKE) {
            swing = 1;
        } else if (warden.action() == Pose.RECOVER) {
            swing = 1 - ease(warden.progress(part, 17));
        } else if (warden.action() == Pose.STUNNED) {
            float t = warden.progress(part, BellWarden.STUN);
            slump = ease(Math.min(1, 7 * t)) * ease(Math.min(1, (1 - t) * 6));
        }
        float stride = Mth.cos(walk * .62f) * speed * (1 - Math.max(raise, swing));
        float idle = Mth.sin(age * .092f);
        body.xRot = .04f - .18f * raise + .42f * swing + .31f * slump;
        body.yRot = -.09f * stride - .23f * raise + .17f * swing;
        body.y = 13 + .17f * idle + swing * 1.55f + slump;
        visor.xRot = pitch * Mth.DEG_TO_RAD * .6f - .52f * body.xRot + slump * .54f;
        visor.yRot = yaw * Mth.DEG_TO_RAD * .66f;
        visor.zRot = slump * -.24f;
        root.getChild("leg-1").xRot = stride * 1.12f - .22f * swing;
        root.getChild("leg1").xRot = -stride * 1.12f + .22f * swing;
        right.xRot = -.24f - stride * .31f - 2.12f * raise - .54f * swing - .12f * slump;
        right.zRot = .09f + .28f * raise - .24f * swing;
        left.xRot = -.07f + stride * .88f - .93f * raise + .69f * swing - .24f * slump;
        left.zRot = -.14f - .35f * raise - .12f * swing;
        hammer.xRot = .37f + .45f * raise + .17f * swing + .18f * slump;
        hammer.yRot = -.05f - .13f * swing;
        tabard.xRot = -.18f - Math.abs(stride) * .56f - .45f * body.xRot;
        body.getChild("coat-1").xRot = .14f + .13f * idle + .55f * Math.max(0, stride) - body.xRot;
        body.getChild("coat1").xRot = .14f - .13f * idle + .55f * Math.max(0, -stride) - body.xRot;
    }
}
