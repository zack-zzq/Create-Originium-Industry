package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.entity.RuinSentinel.Pose;
import com.mealuet.create_originium_industry.entity.TideSkimmer;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;

/** A pair of hinged hydroplanes, a keel, two intake horns and a flexible rudder. */
final class TideSkimmerModel extends HierarchicalModel<TideSkimmer> {
    private final ModelPart root, hull, tail, rudder;

    TideSkimmerModel(ModelPart root) {
        this.root = root;
        hull = root.getChild("hull");
        tail = hull.getChild("tail");
        rudder = tail.getChild("rudder");
    }

    static LayerDefinition mesh() {
        var mesh = new MeshDefinition();
        var hull = mesh.getRoot().addOrReplaceChild("hull", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -3, -7, 10, 7, 14)
                .texOffs(50, 0).addBox(-3, -5, -5, 6, 2, 9)
                .texOffs(82, 0).addBox(-4, -2, -10, 8, 4, 4)
                .texOffs(108, 0).addBox(-2, -1.5f, -11, 4, 3, 2)
                .texOffs(84, 40).addBox(-.5f, -7, 1, 1, 4, 6), PartPose.offset(0, 18, 0));
        for (int side : new int[]{-1, 1}) {
            boolean flip = side < 0;
            hull.addOrReplaceChild("horn" + side, CubeListBuilder.create().mirror(flip)
                    .texOffs(66, 40).addBox(-1, -1, -6, 2, 2, 6),
                    PartPose.offsetAndRotation(side * 4, 1, -6.5f, -.14f, -.18f * side, 0));
            var wing = hull.addOrReplaceChild("wing" + side, CubeListBuilder.create().mirror(flip)
                    .texOffs(0, 23).addBox(flip ? -9 : 0, -1, -5, 9, 2, 11)
                    .texOffs(42, 23).addBox(flip ? -8 : 0, -1.5f, -6, 8, 3, 3)
                    .texOffs(98, 23).addBox(flip ? -6 : 2, -2, -2, 4, 1, 4)
                    .texOffs(100, 40).addBox(-1.5f, -1.5f, 3, 3, 3, 4),
                    PartPose.offsetAndRotation(4.5f * side, 0, 0, 0, -.21f * side, 0));
            wing.addOrReplaceChild("tip", CubeListBuilder.create().mirror(flip)
                    .texOffs(66, 23).addBox(flip ? -7 : 0, -.5f, -4, 7, 1, 8),
                    PartPose.offsetAndRotation(8.5f * side, 0, 0, 0, -.27f * side, 0));
        }
        var tail = hull.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-1.5f, -1.5f, 0, 3, 3, 8), PartPose.offset(0, -.5f, 6.5f));
        tail.addOrReplaceChild("rudder", CubeListBuilder.create()
                .texOffs(24, 40).addBox(-1, -1, 0, 2, 2, 8)
                .texOffs(46, 40).addBox(-2.5f, -.5f, 5, 5, 1, 4), PartPose.offset(0, 0, 7.5f));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override
    public void setupAnim(TideSkimmer ray, float walk, float speed, float age, float yaw, float pitch) {
        float partial = age - ray.tickCount;
        float fold = switch (ray.action()) {
            case WINDUP -> (float) Mth.smoothstep(ray.progress(partial, TideSkimmer.WINDUP));
            case STRIKE -> 1;
            case RECOVER -> 1 - ray.progress(partial, 9);
            default -> 0;
        };
        float beat = age * .22f;
        float flap = (.25f + .22f * speed) * (1 - fold);
        hull.y = 18 + Mth.cos(beat) * .45f + (ray.isInWater() ? 0 : 2);
        hull.xRot = pitch * Mth.DEG_TO_RAD * .9f + Mth.sin(beat) * .045f;
        hull.zRot = ray.isInWater() ? -.08f * Mth.sin(age * .11f) : .82f * Mth.sin(age * .48f);
        for (int side = -1; side <= 1; side += 2) {
            var wing = hull.getChild(side < 0 ? "wing-1" : "wing1");
            wing.zRot = side * (Mth.sin(beat) * flap - .08f - .4f * fold);
            wing.yRot = side * (-.21f - fold * .64f);
            var tip = wing.getChild("tip");
            tip.zRot = side * (Mth.sin(beat - 1.2f) * flap * 1.26f + .14f + fold * .45f);
            tip.yRot = side * (-.27f - fold * .34f);
        }
        tail.yRot = .20f * Mth.sin(beat - 1) * (1 - fold);
        tail.xRot = -.18f + .16f * Mth.sin(beat - .7f);
        rudder.yRot = .36f * Mth.sin(beat - 2) * (1 - fold);
        rudder.xRot = .15f * Mth.sin(beat - 1.5f);
        if (ray.action() == Pose.WINDUP) hull.zRot += .025f * Mth.sin(age * 2.3f);
    }
}
