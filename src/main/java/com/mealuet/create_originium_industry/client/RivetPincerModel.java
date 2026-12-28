package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.entity.RivetPincer;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;

/** A low salvage crab. One jaw shears, the other braces the load. */
final class RivetPincerModel extends HierarchicalModel<RivetPincer> {
    private final ModelPart root, shell, visor, left, right;
    private final ModelPart[] legs = new ModelPart[6];

    RivetPincerModel(ModelPart root) {
        this.root = root;
        shell = root.getChild("shell");
        visor = shell.getChild("visor");
        left = shell.getChild("arm-1");
        right = shell.getChild("arm1");
        for (int index = 0; index < legs.length; index++) legs[index] = shell.getChild("leg" + index);
    }

    static LayerDefinition mesh() {
        var mesh = new MeshDefinition();
        var hull = mesh.getRoot().addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7, -4, -6, 14, 7, 13)
                .texOffs(56, 0).addBox(-5, -6, -4, 10, 2, 10)
                .texOffs(0, 22).addBox(-5, 2.9f, -4, 10, 2, 9)
                .texOffs(98, 0).addBox(-3, -3, 6.8f, 6, 5, 3), PartPose.offset(0, 15, 0));
        var visor = hull.addOrReplaceChild("visor", CubeListBuilder.create()
                .texOffs(40, 22).addBox(-5, -2, -3, 10, 4, 4)
                .texOffs(70, 22).addBox(-6, -3.5f, -4, 12, 2, 5), PartPose.offset(0, -2, -5));
        for (int side : new int[]{-1, 1}) {
            boolean mirror = side < 0;
            hull.addOrReplaceChild("plate" + side, CubeListBuilder.create().mirror(mirror)
                    .texOffs(0, 36).addBox(-2, -2, -5, 4, 4, 11)
                    .texOffs(32, 36).addBox(-1.5f, -3, -2, 3, 1, 5),
                    PartPose.offsetAndRotation(side * 6, -3.2f, .1f, 0, -.07f * side, .36f * side));
            visor.addOrReplaceChild("fang" + side, CubeListBuilder.create().mirror(mirror)
                    .texOffs(50, 36).addBox(-1, 0, -2, 2, 3, 3),
                    PartPose.offsetAndRotation(side * 2.8f, 1.2f, -1, -.25f, 0, .27f * side));
            var shoulder = hull.addOrReplaceChild("arm" + side, CubeListBuilder.create().mirror(mirror)
                    .texOffs(64, 36).addBox(-2, -2, -7, 4, 4, 8)
                    .texOffs(90, 36).addBox(-2.5f, -2.5f, -6, 5, 5, 2),
                    PartPose.offsetAndRotation(side * 6.5f, .6f, -2, 0, -.54f * side, 0));
            var claw = shoulder.addOrReplaceChild("claw", CubeListBuilder.create().mirror(mirror)
                    .texOffs(0, 54).addBox(-3, -3, -5, 6, 6, 6)
                    .texOffs(26, 54).addBox(mirror ? -3 : 0, -2.5f, -10, 3, 5, 6)
                    .texOffs(46, 54).addBox(mirror ? -1.5f : -.5f, -1.5f, -12, 2, 3, 4)
                    .texOffs(60, 54).addBox(-2, -3.65f, -4, 4, 1, 4),
                    PartPose.offsetAndRotation(0, 0, -6, 0, side * .8f, 0));
            claw.addOrReplaceChild("thumb", CubeListBuilder.create().mirror(mirror)
                    .texOffs(80, 54).addBox(-1, -2, -6, 2, 4, 6)
                    .texOffs(98, 54).addBox(mirror ? -.85f : -.15f, -1.5f, -6.75f, 1, 3, 2),
                    PartPose.offset(-side * 1.9f, 0, -4));
            for (int i = 0; i < 3; i++) {
                int idx = (mirror ? 0 : 3) + i;
                var thigh = hull.addOrReplaceChild("leg" + idx, CubeListBuilder.create().mirror(mirror)
                        .texOffs(0, 68).addBox(mirror ? -7 : 0, -1.5f, -1.5f, 7, 3, 3)
                        .texOffs(22, 68).addBox(mirror ? -7.5f : 3.5f, -2, -2, 4, 4, 4),
                        PartPose.offset(side * 5, 1, -1 + 3 * i));
                thigh.addOrReplaceChild("tarsus", CubeListBuilder.create().mirror(mirror)
                        .texOffs(40, 68).addBox(-1, 0, -1, 2, 7, 2)
                        .texOffs(50, 68).addBox(-.5f, 6, -1, 1, 3, 2), PartPose.offset(side * 6, 0, 0));
            }
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override public ModelPart root() { return root; }

    @Override
    public void setupAnim(RivetPincer mob, float walk, float speed, float age, float yaw, float pitch) {
        float part = age - mob.tickCount;
        float open = switch (mob.action()) {
            case WINDUP -> (float) Mth.smoothstep(mob.progress(part, RivetPincer.WINDUP - 3));
            case STRIKE -> 1 - (float) Mth.smoothstep(mob.progress(part, 2));
            default -> 0;
        };
        float snap = switch (mob.action()) {
            case STRIKE -> (float) Mth.smoothstep(mob.progress(part, 2));
            case RECOVER -> 1 - (float) Mth.smoothstep(mob.progress(part, RivetPincer.RECOVERY - 3));
            default -> 0;
        };
        float pulse = Mth.sin(age * .18f);
        shell.y = 15 + .36f * pulse - 1.2f * open;
        shell.z = -1.9f * snap;
        shell.xRot = .07f * pulse + .14f * open - .09f * snap;
        visor.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -.3f, .3f) * (1 - open);
        visor.xRot = pitch * .006f - .12f * open;
        visor.y = -2 - open - snap * .35f;
        for (int side = -1; side <= 1; side += 2) {
            var arm = side < 0 ? left : right;
            arm.yRot = -side * (.54f + .46f * open - .11f * snap);
            arm.xRot = .06f + .31f * open - .12f * snap + side * .04f * pulse;
            var claw = arm.getChild("claw");
            claw.xScale = claw.yScale = claw.zScale = side < 0 ? 1.09f : .87f;
            claw.yRot = side * (.95f - .36f * open + .25f * snap);
            claw.zRot = side * (.18f + .44f * open - .44f * snap);
            claw.getChild("thumb").yRot = side * (.23f + .72f * open - .34f * snap);
        }
        for (int i = 0; i < legs.length; i++) {
            int sign = i < 3 ? -1 : 1;
            float phase = age * .22f + i * 2.7f + walk * .6f;
            legs[i].yRot = sign * ((1 - i % 3) * .58f + .22f * Mth.sin(phase));
            legs[i].zRot = sign * (-.15f + .18f * Mth.cos(phase) + .19f * open);
            legs[i].getChild("tarsus").zRot = sign * (.29f + .19f * Mth.cos(phase - .9f));
        }
    }
}
