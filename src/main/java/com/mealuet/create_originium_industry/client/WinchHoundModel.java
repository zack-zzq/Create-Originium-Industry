package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.entity.WinchHound;
import com.mealuet.create_originium_industry.entity.RuinSentinel.Pose;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;

/** Four linked hocks, two counter-wound drums and a jointed dock cable. */
final class WinchHoundModel extends HierarchicalModel<WinchHound> {
    private final ModelPart root, hull, skull, jaw, cable, hook;
    private final ModelPart[] drum = new ModelPart[2], ear = new ModelPart[2];
    private final ModelPart[] thigh = new ModelPart[4], shin = new ModelPart[4];

    WinchHoundModel(ModelPart root) {
        this.root = root;
        hull = root.getChild("hull");
        skull = hull.getChild("skull");
        jaw = skull.getChild("jaw");
        cable = hull.getChild("cable");
        hook = cable.getChild("hook");
        for (int i = 0; i < 2; ++i) {
            drum[i] = hull.getChild("drum" + i);
            ear[i] = skull.getChild("ear" + i);
        }
        for (int i = 0; i < 4; ++i) {
            thigh[i] = hull.getChild("thigh" + i);
            shin[i] = thigh[i].getChild("shin");
        }
    }

    static LayerDefinition mesh() {
        var mesh = new MeshDefinition();
        var hull = mesh.getRoot().addOrReplaceChild("hull", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3.5f, -3, -5, 7, 7, 13)
                .texOffs(42, 0).addBox(-4.5f, -4, -8, 9, 9, 7)
                .texOffs(76, 0).addBox(-4, -3.5f, 4, 8, 6, 5)
                .texOffs(104, 0).addBox(-2, -5, -5, 4, 3, 6), PartPose.offset(0, 12, 0));
        var head = hull.addOrReplaceChild("skull", CubeListBuilder.create()
                .texOffs(0, 22).addBox(-4, -4, -6, 8, 7, 7)
                .texOffs(32, 22).addBox(-2.5f, -.5f, -11, 5, 3, 6)
                .texOffs(56, 22).addBox(-1.5f, -1, -11.5f, 3, 2, 2)
                .texOffs(68, 22).addBox(-4.5f, -4.5f, -1.5f, 9, 9, 3), PartPose.offset(0, -1, -7));
        head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(94, 22).addBox(-2, 0, -8, 4, 2, 9)
                .texOffs(0, 38).addBox(-2.3f, -1, -7, 1, 2, 1)
                .texOffs(0, 38).addBox(1.3f, -1, -7, 1, 2, 1), PartPose.offset(0, 2, -3));
        for (int i = 0; i < 2; ++i) {
            int side = 2 * i - 1;
            head.addOrReplaceChild("ear" + i, CubeListBuilder.create().mirror(i == 0)
                    .texOffs(6, 38).addBox(-1.5f, -4, -1, 3, 5, 2)
                    .texOffs(18, 38).addBox(-.5f, -6, -.5f, 1, 3, 1),
                    PartPose.offsetAndRotation(2.6f * side, -3, -3, 0, -.16f * side, .16f * side));
            hull.addOrReplaceChild("drum" + i, CubeListBuilder.create().mirror(i == 0)
                    .texOffs(24, 38).addBox(-1.5f, -2.5f, -2.5f, 3, 5, 5)
                    .texOffs(42, 38).addBox(1.5f * side - 1, -3.5f, -3.5f, 2, 7, 7)
                    .texOffs(62, 38).addBox(2.5f * side - 1, -1.5f, -1.5f, 2, 3, 3),
                    PartPose.offset(4.8f * side, -1, -5));
        }
        for (int i = 0; i < 4; ++i) {
            boolean front = i < 2, mirror = i % 2 == 0;
            var thigh = hull.addOrReplaceChild("thigh" + i, CubeListBuilder.create().mirror(mirror)
                    .texOffs(0, 54).addBox(-2, -1, -2.5f, 4, 6, 5)
                    .texOffs(20, 54).addBox(-1.5f, 3.5f, -1.5f, 3, 3, 3),
                    PartPose.offset(mirror ? -3.3f : 3.3f, 1, front ? -5 : 6.5f));
            thigh.addOrReplaceChild("shin", CubeListBuilder.create().mirror(mirror)
                    .texOffs(34, 54).addBox(-1, 0, -1, 2, 5, 2)
                    .texOffs(44, 54).addBox(-1.5f, 3, -1.5f, 3, 2, 3)
                    .texOffs(58, 54).addBox(-2, 4.1f, -3.5f, 4, 2, 5), PartPose.offset(0, 5, 0));
        }
        var tail = hull.addOrReplaceChild("cable", CubeListBuilder.create()
                .texOffs(0, 68).addBox(-1, -1, 0, 2, 2, 8)
                .texOffs(22, 68).addBox(-1.5f, -1.5f, 5.5f, 3, 3, 2), PartPose.offset(0, -1, 8));
        tail.addOrReplaceChild("hook", CubeListBuilder.create()
                .texOffs(34, 68).addBox(-.5f, -.5f, 0, 1, 1, 6)
                .texOffs(50, 68).addBox(-1, -1, 5, 2, 2, 3)
                .texOffs(62, 68).addBox(-.5f, -2, 7, 1, 2, 1), PartPose.offset(0, 0, 7.5f));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override public ModelPart root() { return root; }

    @Override
    public void setupAnim(WinchHound mob, float walk, float speed, float age, float yaw, float pitch) {
        float part = age - mob.tickCount;
        float wind = mob.action() == Pose.WINDUP ? mob.progress(part, WinchHound.WINDUP) : 0;
        float leap = mob.action() == Pose.STRIKE ? mob.progress(part, WinchHound.LEAP) : 0;
        float spring = mob.action() == Pose.STRIKE ? Mth.sin(Math.min(1, leap * 4) * Mth.HALF_PI) : 0;
        float landing = mob.action() == Pose.RECOVER ? mob.progress(part, WinchHound.RECOVERY) : 0;
        float stun = mob.action() == Pose.STUNNED ? Mth.sin(mob.progress(part, WinchHound.STUN) * Mth.PI) : 0;
        float fold = wind + .69f * Mth.sin(Math.min(1, landing * 2) * Mth.PI) + stun;
        float step = speed * (1 - Math.max(spring, fold));
        float breath = Mth.sin(age * .16f);
        hull.y = 12 + 2.38f * fold + .11f * breath - .85f * step * Math.abs(Mth.cos(walk * .77f));
        hull.xRot = .13f * fold + (.7f * leap - .32f) * spring;
        skull.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -.83f, .83f);
        skull.xRot = pitch * .011f - hull.xRot * .64f - wind * .08f + stun * .6f + .035f * breath;
        skull.zRot = .34f * stun;
        jaw.xRot = .09f + .046f * breath + .21f * wind + .58f * spring;
        cable.xRot = .53f + .09f * breath - .56f * spring - 1.1f * stun;
        cable.yRot = Mth.sin(age * .19f) * (.19f + step * .35f);
        hook.xRot = -.96f - .21f * breath + spring * .7f;
        for (int i = 0; i < 2; ++i) {
            drum[i].xRot = (i == 0 ? -1 : 1) * (wind * wind * Mth.TWO_PI - spring * Mth.TWO_PI + step * .4f);
            ear[i].xRot = -.22f - wind * .89f - spring * .52f - .94f * stun + breath * .065f;
        }
        for (int i = 0; i < 4; ++i) {
            int direction = i < 2 ? 1 : -1;
            float stride = Mth.cos(walk * .77f) * (i == 0 || i == 3 ? 1 : -1) * step;
            float bend = direction * (.15f + .49f * fold);
            thigh[i].xRot = bend + .85f * stride - direction * spring * 1.19f;
            shin[i].xRot = -bend * 2 + Math.max(0, -stride) * .68f;
        }
    }
}
