package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.entity.FogLantern;
import com.mealuet.create_originium_industry.entity.RuinSentinel.Pose;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;

/** The lamp hangs from a pivot in the hand, independent of the sleeve's swing. */
final class FogLanternModel extends HierarchicalModel<FogLantern> {
    private final ModelPart root, mantle, hood, arm, lamp, chain, staff, skirt, left, right;

    FogLanternModel(ModelPart root) {
        this.root = root;
        mantle = root.getChild("mantle");
        hood = mantle.getChild("hood");
        staff = mantle.getChild("staff");
        arm = mantle.getChild("sleeve");
        chain = arm.getChild("chain");
        lamp = chain.getChild("lamp");
        skirt = mantle.getChild("train");
        left = root.getChild("leg-1");
        right = root.getChild("leg1");
    }

    static LayerDefinition mesh() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var torso = root.addOrReplaceChild("mantle", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -11, -2.5f, 8, 11, 5)
                .texOffs(28, 0).addBox(-4.5f, -4, -3, 9, 2, 6)
                .texOffs(60, 0).addBox(-6, -12, -4, 12, 4, 8)
                .texOffs(102, 0).addBox(-1.5f, -10, -4.6f, 3, 4, 1),
                PartPose.offset(0, 11, 0));
        var hood = torso.addOrReplaceChild("hood", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-4, -8, -4, 8, 8, 8)
                .texOffs(34, 18).addBox(-4.5f, -9, -5, 9, 3, 10)
                .texOffs(74, 18).addBox(-3, -10, -3, 6, 2, 7)
                .texOffs(102, 18).addBox(-1, -6, -5.2f, 2, 5, 3), PartPose.offset(0, -11.5f, 0));
        for (int side : new int[]{-1, 1}) {
            hood.addOrReplaceChild("flap" + side, CubeListBuilder.create().mirror(side < 0)
                    .texOffs(0, 36).addBox(-1, 0, -3, 2, 8, 8)
                    .texOffs(22, 36).addBox(-1.5f, .5f, -2, 3, 3, 2),
                    PartPose.offsetAndRotation(3.7f * side, -6.5f, -1, 0, .08f * side, -.12f * side));
            root.addOrReplaceChild("leg" + side, CubeListBuilder.create().mirror(side < 0)
                    .texOffs(34, 36).addBox(-1.5f, 0, -2, 3, 11, 4)
                    .texOffs(50, 36).addBox(-2, 9, -3, 4, 4, 5),
                    PartPose.offset(1.8f * side, 11, 0));
            torso.addOrReplaceChild("cape" + side, CubeListBuilder.create().mirror(side < 0)
                    .texOffs(70, 36).addBox(-1, -1, -3, 2, 11, 7),
                    PartPose.offsetAndRotation(4.2f * side, -2, 0, .05f, 0, -.12f * side));
        }
        torso.addOrReplaceChild("train", CubeListBuilder.create()
                .texOffs(0, 56).addBox(-5, 0, 0, 10, 18, 2)
                .texOffs(26, 56).addBox(-2, 1, 1.6f, 4, 19, 1), PartPose.offset(0, -9, 2.5f));
        torso.addOrReplaceChild("staff", CubeListBuilder.create()
                .texOffs(38, 56).addBox(-2, 0, -2, 4, 10, 4)
                .texOffs(56, 56).addBox(-2.5f, 7, -2.5f, 5, 3, 5)
                .texOffs(78, 56).addBox(-1.5f, 9, -1.5f, 3, 3, 3), PartPose.offset(5.6f, -10, 0));
        var arm = torso.addOrReplaceChild("sleeve", CubeListBuilder.create().mirror()
                .texOffs(38, 56).addBox(-2, 0, -2, 4, 10, 4)
                .texOffs(56, 56).addBox(-2.5f, 7, -2.5f, 5, 3, 5)
                .texOffs(78, 56).addBox(-1.5f, 9, -1.5f, 3, 3, 3), PartPose.offset(-5.6f, -10, 0));
        var chain = arm.addOrReplaceChild("chain", CubeListBuilder.create()
                .texOffs(92, 56).addBox(-.5f, 0, -.5f, 1, 3, 1), PartPose.offset(0, 10.75f, 0));
        var lamp = chain.addOrReplaceChild("lamp", CubeListBuilder.create()
                .texOffs(0, 78).addBox(-2, 0, -2, 4, 2, 4)
                .texOffs(18, 78).addBox(-3.5f, 2, -3.5f, 7, 2, 7)
                .texOffs(48, 78).addBox(-2.5f, 4, -2.5f, 5, 6, 5)
                .texOffs(70, 78).addBox(-3, 10, -3, 6, 2, 6)
                .texOffs(96, 78).addBox(-1, 12, -1, 2, 2, 2), PartPose.offset(0, 2.5f, 0));
        for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1})
            lamp.addOrReplaceChild("rib" + x + z, CubeListBuilder.create()
                    .texOffs(106, 78).addBox(-.5f, 0, -.5f, 1, 6, 1), PartPose.offset(2.6f*x, 4, 2.6f*z));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override public ModelPart root() { return root; }

    @Override
    public void setupAnim(FogLantern mob, float walk, float speed, float age, float yaw, float pitch) {
        float part = age - mob.tickCount;
        float raised = switch (mob.action()) {
            case WINDUP -> (float) Mth.smoothstep(mob.progress(part, 26));
            case STRIKE -> 1;
            case RECOVER -> 1 - (float) Mth.smoothstep(mob.progress(part, 21));
            default -> 0;
        };
        float flare = mob.action() == Pose.STRIKE ? Mth.sin(mob.progress(part, FogLantern.STRIKE) * Mth.PI) : 0;
        float drop = mob.action() == Pose.STUNNED ? Mth.sin(mob.progress(part, FogLantern.STUN) * Mth.PI) : 0;
        float breathe = Mth.sin(age * .135f);
        float step = Mth.cos(walk * .66f) * speed;
        mantle.xRot = -.04f + .035f * breathe + .14f * raised - .2f * flare + .49f * drop;
        mantle.yRot = .18f * raised + step * .08f;
        hood.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -.58f, .58f) - mantle.yRot;
        hood.xRot = pitch * .009f - .12f * raised + .31f * drop;
        arm.zRot = .1f + .14f * raised;
        arm.yRot = -.35f + .29f * raised;
        arm.xRot = -.87f - 1.43f * raised + .25f * flare + .035f * breathe - step * .17f + .32f * drop;
        chain.xRot = -arm.xRot - mantle.xRot + .08f * Mth.sin(age * .17f) + .24f * step + flare * .32f;
        chain.zRot = -arm.zRot + .09f * Mth.cos(age * .13f);
        lamp.yRot = .23f * Mth.sin(age * .1f) + raised * .68f;
        lamp.xScale = lamp.yScale = lamp.zScale = 1 + flare * .12f;
        staff.xRot = -.24f + step * .48f - .82f * raised + .32f * drop;
        staff.zRot = -.1f - .37f * raised;
        skirt.xRot = .18f + .054f * breathe + speed * .46f + .15f * flare;
        left.xRot = step * .78f;
        right.xRot = -left.xRot;
    }
}
