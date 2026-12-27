package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.core.oridust.CrystalCoverage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

import static com.mealuet.create_originium_industry.client.InfectionModel.part;
import static com.mealuet.create_originium_industry.client.InfectionModel.plate;
import static com.mealuet.create_originium_industry.client.InfectionModel.spike;

/** Grow each cluster outward from its own joint, including on the free first-person hand. */
final class PlayerCrystalLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final EnumMap<PlayerSkin.Model, PlayerCrystalLayer> SKINS = new EnumMap<>(PlayerSkin.Model.class);
    private final List<Cluster> clusters = new ArrayList<>();

    static void register(EntityRenderersEvent.AddLayers event) {
        SKINS.clear();
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                var layer = new PlayerCrystalLayer(renderer, skin == PlayerSkin.Model.SLIM);
                SKINS.put(skin, layer);
                renderer.addLayer(layer);
            }
        }
    }

    private PlayerCrystalLayer(PlayerRenderer parent, boolean slim) {
        super(parent);
        var model = getParentModel();
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        // Slim arms have a three-pixel section. Keep the outer edge flush with both sleeve styles.
        int w = slim ? 3 : 4;
        int edge = w - 1;
        var wrist = part(root, "wrist", plate(-edge - .5f, 6, -2.55f, w, 2, 2)
                .texOffs(32, 16).addBox(-edge - .6f, 6.55f, -2.65f, 2, 1, 1)
                .texOffs(32, 0).addBox(-edge - .55f, 5, -1, 2, 3, 3));
        spike(wrist, "chip", -edge, 6.5f, -.8f, 22, -31, false);
        part(root, "fleck", plate(.1f, 7, -2.45f, edge, 2, 2)
                .texOffs(32, 16).addBox(.65f, 6.5f, -2.55f, 1, 1, 1));

        var arm = part(root, "forearm", plate(.15f, 3.5f, -2.65f, edge, 4, 5)
                .texOffs(32, 0).addBox(edge - 1.25f, 4.25f, -2, 2, 3, 4));
        spike(arm, "blade", edge, 5, .6f, -14, 40, false);
        spike(arm, "spur", edge, 5.75f, -.6f, 23, 77, false);
        var shin = part(root, "shin", plate(-2.65f, 6, -2.65f, 3, 4, 4)
                .texOffs(32, 16).addBox(-1.65f, 7, -2.8f, 2, 1, 1));
        spike(shin, "spur", -2, 7, .3f, -22, -32, false);

        var shoulder = part(root, "shoulder", plate(-edge - .75f, -2.75f, -2.55f, w, 5, 5)
                .texOffs(32, 0).addBox(-edge - .5f, 2, -2.4f, edge, 3, 4));
        spike(shoulder, "blade", -edge, -1.5f, .8f, -23, -41, true);
        spike(shoulder, "spur", -edge, .35f, -.75f, 36, -58, false);
        var ribs = part(root, "ribs", plate(-3.8f, .45f, -2.68f, 4, 3, 6)
                .texOffs(32, 0).addBox(-1.85f, 2, -2.5f, 3, 3, 2)
                .texOffs(32, 16).addBox(-2.35f, 1.25f, -2.8f, 2, 1, 1));
        spike(ribs, "scapula", -2.2f, 2, 2, -49, -23, false);

        var temple = part(root, "temple", plate(2.3f, -7.75f, -2.65f, 3, 4, 6)
                .texOffs(32, 0).addBox(2.45f, -8.65f, -1.45f, 2, 3, 5)
                .texOffs(32, 0).addBox(2.1f, -6.95f, -4.6f, 3, 2, 3));
        spike(temple, "crown", 3.8f, -7.25f, 1.1f, -28, 27, true);
        spike(temple, "side", 4, -6, -.7f, 18, 49, false);
        var hip = part(root, "hip", plate(-.55f, .55f, -2.6f, 3, 4, 5)
                .texOffs(32, 0).addBox(.65f, 4, -2.45f, 2, 3, 4));
        spike(hip, "spur", 2, 2.5f, 1, -38, 73, false);
        var flank = part(root, "flank", plate(1.4f, 6.7f, -2.6f, 3, 5, 5)
                .texOffs(32, 0).addBox(-.6f, 5.1f, -2.42f, 3, 4, 3));
        spike(flank, "back", 2, 8, 2, -51, 22, true);
        spike(flank, "rib", 2, 8.25f, -2, 53, 22, false);

        var baked = LayerDefinition.create(mesh, 64, 32).bakeRoot();
        clusters.add(new Cluster(1, model.rightArm, baked.getChild("wrist"), -1, 7, -1));
        clusters.add(new Cluster(1, model.leftArm, baked.getChild("fleck"), 1, 8, -1));
        clusters.add(new Cluster(2, model.leftArm, baked.getChild("forearm"), 1, 6, 0));
        clusters.add(new Cluster(2, model.rightLeg, baked.getChild("shin"), -1, 8, -1));
        clusters.add(new Cluster(3, model.rightArm, baked.getChild("shoulder"), -1, 0, 0));
        clusters.add(new Cluster(3, model.body, baked.getChild("ribs"), -2, 2, 0));
        clusters.add(new Cluster(4, model.head, baked.getChild("temple"), 3, -6, 0));
        clusters.add(new Cluster(4, model.leftLeg, baked.getChild("hip"), 1, 2, 0));
        clusters.add(new Cluster(4, model.body, baked.getChild("flank"), 2, 9, -1));
    }

    private record Cluster(int stage, ModelPart bone, ModelPart growth, float x, float y, float z) {
        void render(PoseStack pose, MultiBufferSource buffers, int light, int overlay, float amount, boolean hand) {
            float size = Mth.clamp(amount - stage + 1, 0, 1);
            if (size <= 0 || (!hand && !bone.visible)) return;
            pose.pushPose();
            if (!hand) bone.translateAndRotate(pose);
            float offset = (1 - size) / 16;
            pose.translate(x * offset, y * offset, z * offset);
            pose.scale(size, size, size);
            growth.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(InfectionLayer.TEXTURE)), light, overlay);
            pose.popPose();
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float swing, float amount, float partialTick, float age, float yaw, float pitch) {
        if (player.isInvisible() || player.isSpectator()) return;
        float stage = CrystalCoverage.of(player).at(player.tickCount, partialTick);
        if (stage <= 0) return;
        int overlay = LivingEntityRenderer.getOverlayCoords(player, 0);
        for (var cluster : clusters) cluster.render(pose, buffers, light, overlay, stage, false);
    }

    static void arm(RenderArmEvent event) {
        var player = event.getPlayer();
        if (player.isInvisible() || player.isSpectator()) return;
        var layer = SKINS.get(player.getSkin().model());
        if (layer == null) return;
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true);
        float stage = CrystalCoverage.of(player).at(player.tickCount, partialTick);
        if (stage <= 0) return;

        boolean right = event.getArm() == HumanoidArm.RIGHT;
        var bone = right ? layer.getParentModel().rightArm : layer.getParentModel().leftArm;
        var pose = event.getPoseStack();
        pose.pushPose();
        // RenderArmEvent precedes PlayerRenderer.renderHand. Mirror the neutral hand pivot and bob.
        pose.translate((right ? -5 : 5) / 16f, 2 / 16f, 0);
        pose.mulPose(Axis.ZP.rotation(right ? .1f : -.1f));
        for (var cluster : layer.clusters) {
            if (cluster.bone == bone) cluster.render(pose, event.getMultiBufferSource(), event.getPackedLight(),
                    OverlayTexture.NO_OVERLAY, stage, true);
        }
        pose.popPose();
    }
}
