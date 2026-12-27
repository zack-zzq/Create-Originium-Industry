package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIEntityTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.CreeperRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.SkeletonRenderer;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.client.renderer.entity.StrayRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Spider;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import java.util.ArrayList;
import java.util.List;

/** Attach each crystal formation to an animated part of its host. */
final class InfectionLayer<T extends Monster, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CreateOriginiumIndustry.MODID, "textures/entity/originium_infection.png");
    private final List<Joint> joints = new ArrayList<>();

    private record Joint(ModelPart bone, ModelPart growth, boolean head) {}

    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(COIEntityTypes.INFECTED_ZOMBIE.get(),
                ctx -> attach(ctx, new ZombieRenderer(ctx), InfectionModel.ZOMBIE));
        event.registerEntityRenderer(COIEntityTypes.INFECTED_SKELETON.get(),
                ctx -> attach(ctx, new SkeletonRenderer<Skeleton>(ctx), InfectionModel.SKELETON));
        event.registerEntityRenderer(COIEntityTypes.INFECTED_STRAY.get(),
                ctx -> attach(ctx, new StrayRenderer(ctx), InfectionModel.STRAY));
        event.registerEntityRenderer(COIEntityTypes.INFECTED_CREEPER.get(),
                ctx -> attach(ctx, new CreeperRenderer(ctx), InfectionModel.CREEPER));
        event.registerEntityRenderer(COIEntityTypes.INFECTED_SPIDER.get(),
                ctx -> attach(ctx, new SpiderRenderer<Spider>(ctx), InfectionModel.SPIDER));
    }

    private static <T extends Monster, M extends EntityModel<T>> LivingEntityRenderer<T, M> attach(
            EntityRendererProvider.Context ctx, LivingEntityRenderer<T, M> host, InfectionModel model) {
        host.addLayer(new InfectionLayer<>(host, ctx.bakeLayer(model.layer)));
        return host;
    }

    private InfectionLayer(LivingEntityRenderer<T, M> host, ModelPart root) {
        super(host);
        if (host.getModel() instanceof HumanoidModel<?> humanoid) {
            bind(root, "head", humanoid.head);
            bind(root, "body", humanoid.body);
            bind(root, "left_arm", humanoid.leftArm);
            bind(root, "right_arm", humanoid.rightArm);
            bind(root, "right_leg", humanoid.rightLeg);
        } else if (host.getModel() instanceof HierarchicalModel<?> quadruped) {
            for (String name : List.of("head", "body", "body1", "left_front_leg", "right_front_leg")) {
                if (root.hasChild(name)) bind(root, name, quadruped.root().getChild(name));
            }
        }
    }

    private void bind(ModelPart root, String name, ModelPart bone) {
        if (root.hasChild(name)) joints.add(new Joint(bone, root.getChild(name), name.equals("head")));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T mob, float walk,
                       float distance, float partialTick, float age, float yaw, float pitch) {
        if (mob.isInvisible()) return;
        var vertices = buffers.getBuffer(RenderType.entityCutout(TEXTURE));
        int overlay = LivingEntityRenderer.getOverlayCoords(mob, 0);
        int glow = LightTexture.pack(Math.max(5, LightTexture.block(light)), LightTexture.sky(light));
        for (var joint : joints) {
            if (!joint.bone.visible) continue;
            pose.pushPose();
            if (getParentModel().young && getParentModel() instanceof HumanoidModel<?>) {
                // Match the separate head and body transforms used by baby zombies.
                float size = joint.head ? .75f : .5f;
                pose.scale(size, size, size);
                pose.translate(0, joint.head ? 1f : 1.5f, 0);
            }
            joint.bone.translateAndRotate(pose);
            joint.growth.render(pose, vertices, glow, overlay);
            pose.popPose();
        }
    }
}
