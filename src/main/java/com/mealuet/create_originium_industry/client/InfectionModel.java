package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Shale plates and stepped mineral points in the local coordinates of each joint. */
enum InfectionModel {
    ZOMBIE("zombie"), SKELETON("skeleton"), STRAY("stray"), CREEPER("creeper"), SPIDER("spider");

    final ModelLayerLocation layer;

    InfectionModel(String host) {
        layer = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(
                CreateOriginiumIndustry.MODID, "originium_infected_" + host), "infection");
    }

    static void register(EntityRenderersEvent.RegisterLayerDefinitions event) {
        for (var model : values()) event.registerLayerDefinition(model.layer, model::build);
    }

    private LayerDefinition build() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        switch (this) {
            case ZOMBIE -> zombie(root);
            case SKELETON -> skeleton(root);
            case STRAY -> stray(root);
            case CREEPER -> creeper(root);
            case SPIDER -> spider(root);
        }
        return LayerDefinition.create(mesh, 64, 32);
    }

    private static void zombie(PartDefinition root) {
        var head = part(root, "head", plate(-4.6f, -8.4f, -4.5f, 3, 3, 6)
                .texOffs(32, 0).addBox(-4.5f, -6, -4.6f, 1, 4, 3));
        spike(head, "temple", -3, -7, -1, 15, -30, true);
        spike(head, "temple_tip", -1.75f, -7.7f, -2.5f, 27, -8, false);
        spike(head, "ear", -3, -6, 1, -15, -59, false);
        var shoulder = part(root, "left_arm", plate(-1.5f, -2.5f, -2.5f, 5, 4, 5)
                .texOffs(32, 0).addBox(1, 1, -2.25f, 2, 5, 5)
                .texOffs(32, 0).addBox(-.5f, 7.5f, -2.4f, 4, 3, 5)
                .texOffs(32, 16).addBox(.5f, 9.8f, -1.5f, 1, 1, 2));
        spike(shoulder, "pauldron", 2, -1, 0, -17, 37, true);
        spike(shoulder, "elbow", 2, 3, 0, 25, 90, false);
        part(root, "body", plate(0, .5f, -2.4f, 4, 3, 1)
                .texOffs(32, 16).addBox(-1, 2.25f, -2.5f, 2, 1, 1));
        part(root, "right_leg", plate(-2.4f, 6, -2.35f, 3, 3, 5));
    }

    private static void skeleton(PartDefinition root) {
        var head = part(root, "head", plate(2, -7, -4.5f, 3, 4, 5)
                .texOffs(32, 0).addBox(1, -8.35f, -4.45f, 3, 2, 4));
        spike(head, "brow", 3, -6, -2, 17, 71, false);
        spike(head, "skull", 3, -7, .25f, -35, 52, true);
        var ribs = part(root, "body", plate(-4.6f, .5f, -2.6f, 5, 5, 6)
                .texOffs(32, 0).addBox(-3, 5, -2.5f, 3, 3, 5));
        spike(ribs, "scapula", -3, 2, 2, -33, -61, true);
        spike(ribs, "rib", -3, 5, -2, 72, -30, false);
        var elbow = part(root, "right_arm", plate(-1.45f, 2, -1.5f, 3, 3, 3));
        spike(elbow, "spur", -1, 3, 0, -12, -83, false);
    }

    private static void stray(PartDefinition root) {
        var hood = part(root, "head", plate(-4.7f, -8.8f, -1.7f, 9, 3, 6)
                .texOffs(32, 0).addBox(-4.8f, -7.5f, -4.7f, 2, 4, 4));
        spike(hood, "crest", -3, -8, .5f, -32, -30, true);
        spike(hood, "crown", 0, -8, .4f, -12, 7, false);
        spike(hood, "crown_side", 3, -7.5f, .5f, -16, 47, true);
        var mantle = part(root, "body", plate(1, .05f, -2.8f, 4, 5, 6)
                .texOffs(32, 0).addBox(-2, 2, -2.85f, 4, 2, 1)
                .texOffs(32, 16).addBox(1, 2.5f, -3.02f, 2, 1, 1));
        spike(mantle, "clasp", 3, 3, 2, -66, 62, true);
        part(root, "left_arm", plate(-1.75f, 4, -1.75f, 4, 3, 4));
    }

    private static void creeper(PartDefinition root) {
        var head = part(root, "head", plate(-4.35f, -8.45f, -4.3f, 4, 2, 5)
                .texOffs(32, 0).addBox(-4.5f, -7, -3, 2, 4, 6));
        spike(head, "fuse", -3, -7.5f, -1, -11, -20, false);
        spike(head, "fuse_side", -3, -6, .5f, 0, -75, true);
        var back = part(root, "body", plate(.25f, 2, -2.4f, 4, 6, 5)
                .texOffs(32, 0).addBox(-3, 6, -2.5f, 5, 3, 2)
                .texOffs(32, 16).addBox(.5f, 5, -2.6f, 2, 2, 1));
        spike(back, "vent", 3, 4, -.5f, 17, 62, true);
        spike(back, "vent_low", 3, 7, 1, -46, 83, false);
        spike(back, "spine", -1, 6, 2, -68, -24, true);
        part(root, "right_front_leg", plate(-2.35f, .45f, -2.4f, 4, 3, 5));
    }

    private static void spider(PartDefinition root) {
        var head = part(root, "head", plate(-4.4f, -4.35f, -7, 4, 3, 6)
                .texOffs(32, 0).addBox(2, -3.6f, -7.5f, 3, 4, 5));
        spike(head, "palp", -3.4f, -2.75f, -6, 30, -54, false);
        spike(head, "fang", 3.5f, -.5f, -6, 34, 102, false);
        var abdomen = part(root, "body1", plate(-4, -4.6f, -5, 9, 4, 7)
                .texOffs(32, 0).addBox(-5.5f, -3.5f, -3, 11, 5, 5));
        spike(abdomen, "ridge", 1, -4, -3, -14, 16, true);
        spike(abdomen, "ridge_rear", -2, -3, 0, -46, -24, true);
        spike(abdomen, "flank", -4, -2, -2, 22, -50, false);
        spike(abdomen, "flank_rear", 4, -2, 0, -33, 65, false);
        part(root, "left_front_leg", plate(4, -1.5f, -1.5f, 4, 3, 3));
        part(root, "right_front_leg", plate(-9, -1.5f, -1.5f, 4, 3, 3));
    }

    private static PartDefinition part(PartDefinition root, String joint, CubeListBuilder cubes) {
        return root.addOrReplaceChild(joint, cubes, PartPose.ZERO);
    }

    private static CubeListBuilder plate(float x, float y, float z, int width, int height, int depth) {
        return CubeListBuilder.create().texOffs(0, 0).addBox(x, y, z, width, height, depth);
    }

    private static void spike(PartDefinition parent, String name, float x, float y, float z,
                              float pitch, float roll, boolean tall) {
        var crystal = CubeListBuilder.create();
        if (tall) {
            crystal.texOffs(0, 16).addBox(-1.5f, -3, -1.5f, 3, 4, 3)
                    .texOffs(12, 16).addBox(-1, -5, -1, 2, 2, 2)
                    .texOffs(20, 16).addBox(-.5f, -6, -.5f, 1, 1, 1);
        } else {
            crystal.texOffs(24, 16).addBox(-1, -2, -1, 2, 3, 2)
                    .texOffs(20, 16).addBox(-.5f, -3, -.5f, 1, 1, 1);
        }
        parent.addOrReplaceChild(name, crystal, PartPose.offsetAndRotation(x, y, z,
                pitch * Mth.DEG_TO_RAD, .24f, roll * Mth.DEG_TO_RAD));
    }
}
