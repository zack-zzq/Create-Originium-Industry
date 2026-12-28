package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.entity.BellMedusa;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;

/** A glass pressure bell on a breathing skirt with eight independently articulated filaments. */
final class BellMedusaModel extends HierarchicalModel<BellMedusa> {
    private final ModelPart root, bell, dome, iris;
    private final ModelPart[] arms = new ModelPart[8];

    BellMedusaModel(ModelPart root) {
        super(RenderType::entityTranslucent);
        this.root = root;
        bell = root.getChild("bell");
        dome = bell.getChild("dome");
        iris = bell.getChild("iris");
        for (int i = 0; i < arms.length; i++) arms[i] = bell.getChild("arm" + i);
    }

    static LayerDefinition mesh() {
        var mesh = new MeshDefinition();
        var body = mesh.getRoot().addOrReplaceChild("bell", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-8, -1, -8, 16, 2, 16)
                .texOffs(66, 18).addBox(-7, .75f, -7, 14, 3, 14)
                .texOffs(0, 38).addBox(-3, -4, -3, 6, 6, 6), PartPose.offset(0, 10, 0));
        var dome = body.addOrReplaceChild("dome", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6, -5, -6, 12, 5, 12)
                .texOffs(50, 0).addBox(-4, -7, -4, 8, 2, 8)
                .texOffs(84, 0).addBox(-2, -9, -2, 4, 2, 4), PartPose.offset(0, -.9f, 0));
        body.addOrReplaceChild("iris", CubeListBuilder.create()
                .texOffs(26, 38).addBox(-4, -1.5f, -2, 8, 3, 4), PartPose.offset(0, .1f, -6.5f));
        for (int i = 0; i < 8; i++) {
            float a = (i + .5f) * Mth.PI / 4;
            boolean longArm = i % 2 == 0;
            var arm = body.addOrReplaceChild("arm" + i, CubeListBuilder.create()
                    .texOffs(52, 38).addBox(-1, -.5f, -1, 2, 6, 2),
                    PartPose.offsetAndRotation(-Mth.sin(a)*5.6f, 2.7f, -Mth.cos(a)*5.6f, -.25f, a, 0));
            arm.addOrReplaceChild("lash", CubeListBuilder.create()
                    .texOffs(62, 38).addBox(-.5f, -.5f, -.5f, 1, 5, 1)
                    .texOffs(68, 38).addBox(-1, 3.5f, -1, 2, 3, 2),
                    PartPose.offset(0, longArm ? 5.25f : 4.5f, 0));
            if (longArm) dome.addOrReplaceChild("catch" + i, CubeListBuilder.create()
                    .texOffs(78, 38).addBox(-1,-2,-1.5f,2,4,3)
                    .texOffs(92, 38).addBox(-.5f,-3,-.5f,1,2,5),
                    PartPose.offsetAndRotation(-Mth.sin(a)*6, -2, -Mth.cos(a)*6, -.45f, a, 0));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override public ModelPart root() { return root; }

    @Override
    public void setupAnim(BellMedusa mob, float walk, float speed, float age, float yaw, float pitch) {
        float partial = age - mob.tickCount;
        float charge = switch (mob.action()) {
            case WINDUP -> (float) Mth.smoothstep(mob.progress(partial, BellMedusa.WINDUP));
            case STRIKE -> 1 - mob.progress(partial, 4);
            default -> 0;
        };
        float surge = switch (mob.action()) {
            case STRIKE -> (float) Mth.smoothstep(mob.progress(partial, 4));
            case RECOVER -> 1 - (float) Mth.smoothstep(mob.progress(partial, 16));
            default -> 0;
        };
        float beat = age * .18f + mob.getId() * .36f;
        float breath = Mth.sin(beat) * (1 - charge);
        bell.y = 11.25f + .84f * breath - 1.45f * charge + .6f * surge;
        bell.zRot = .045f * Mth.cos(beat * .7f) + charge * .026f * Mth.sin(age * 2.1f);
        bell.xRot = .12f * speed + .05f * Mth.cos(beat * .46f);
        dome.xScale = dome.zScale = 1 + breath * .055f + charge * .2f - .12f * surge;
        dome.yScale = 1 - breath * .09f + .21f * charge - .27f * surge;
        iris.z = -6.5f - .66f * charge;
        iris.y = .12f + Mth.clamp(pitch * .02f, -.36f, .36f);
        for (int i = 0; i < arms.length; i++) {
            var arm = arms[i];
            float phase = beat - i * .78f;
            arm.xRot = -.24f - .22f * Mth.sin(phase) + charge * .51f - 1.01f * surge;
            arm.zRot = .16f * Mth.cos(phase) + charge * .32f;
            var tip = arm.getChild("lash");
            tip.xRot = .25f * Mth.sin(phase - 1.5f) + .15f + .14f * charge;
            tip.zRot = -.23f * Mth.cos(phase - 1.3f);
            tip.yScale = i%2 == 0 ? 1 : .65f;
        }
    }
}
