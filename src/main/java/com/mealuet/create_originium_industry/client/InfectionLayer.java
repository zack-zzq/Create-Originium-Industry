package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.core.oridust.internal.MobCrystallization;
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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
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

    private final boolean permanent;

    private record Joint(ModelPart bone, ModelPart growth, String name, List<ModelPart> points) {
        // Shrink each plate into the host, then extend the spikes from their own roots.
        void grow(PoseStack pose, float progress, boolean spider) {
            float plate = smooth(progress / .55f);
            float centerY = switch (name) {
                case "head" -> spider ? 0 : -4;
                case "body", "right_leg" -> 6;
                case "left_arm", "right_arm" -> 4;
                default -> 0;
            };
            float centerZ = spider && name.equals("head") ? -4 : 0;
            float scale = .69f + .31f * plate;
            pose.translate(0, centerY * (1 - scale) / 16, centerZ * (1 - scale) / 16);
            pose.scale(scale, scale, scale);
            for (int i = 0; i < points.size(); i++) {
                ModelPart point = points.get(i);
                float delay = .15f + .09f * (i % 4);
                float size = smooth((progress - delay) / (1 - delay));
                point.visible = size > 0;
                point.xScale = point.zScale = .4f + .6f * size;
                point.yScale = size;
            }
        }

        private static float smooth(float t) {
            t = Mth.clamp(t, 0, 1);
            return t * t * (3 - 2 * t);
        }
    }

    static void hosts(EntityRenderersEvent.AddLayers event) {
        var ctx = event.getContext();
        if (event.getRenderer(EntityType.ZOMBIE) instanceof ZombieRenderer zombie)
            attach(ctx, zombie, InfectionModel.ZOMBIE, false);
        if (event.getRenderer(EntityType.SKELETON) instanceof SkeletonRenderer<?> skeleton)
            attach(ctx, skeleton, InfectionModel.SKELETON, false);
        if (event.getRenderer(EntityType.STRAY) instanceof StrayRenderer stray)
            attach(ctx, stray, InfectionModel.STRAY, false);
        if (event.getRenderer(EntityType.CREEPER) instanceof CreeperRenderer creeper)
            attach(ctx, creeper, InfectionModel.CREEPER, false);
        if (event.getRenderer(EntityType.SPIDER) instanceof SpiderRenderer<?> spider)
            attach(ctx, spider, InfectionModel.SPIDER, false);
    }

    static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(COIEntityTypes.INFECTED_ZOMBIE.get(),
                ctx -> attach(ctx, new ZombieRenderer(ctx), InfectionModel.ZOMBIE, true));
        event.registerEntityRenderer(COIEntityTypes.INFECTED_SKELETON.get(),
                ctx -> attach(ctx, new SkeletonRenderer<Skeleton>(ctx), InfectionModel.SKELETON, true));
        event.registerEntityRenderer(COIEntityTypes.INFECTED_STRAY.get(),
                ctx -> attach(ctx, new StrayRenderer(ctx), InfectionModel.STRAY, true));
        event.registerEntityRenderer(COIEntityTypes.INFECTED_CREEPER.get(),
                ctx -> attach(ctx, new CreeperRenderer(ctx), InfectionModel.CREEPER, true));
        event.registerEntityRenderer(COIEntityTypes.INFECTED_SPIDER.get(),
                ctx -> attach(ctx, new SpiderRenderer<Spider>(ctx), InfectionModel.SPIDER, true));
    }

    private static <T extends Monster, M extends EntityModel<T>> LivingEntityRenderer<T, M> attach(
            EntityRendererProvider.Context ctx, LivingEntityRenderer<T, M> host, InfectionModel model, boolean permanent) {
        host.addLayer(new InfectionLayer<>(host, ctx.bakeLayer(model.layer), permanent));
        return host;
    }

    private InfectionLayer(LivingEntityRenderer<T, M> host, ModelPart root, boolean permanent) {
        super(host);
        this.permanent = permanent;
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
        if (!root.hasChild(name)) return;
        ModelPart growth = root.getChild(name);
        joints.add(new Joint(bone, growth, name, growth.getAllParts().skip(1).toList()));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T mob, float walk,
                       float distance, float partialTick, float age, float yaw, float pitch) {
        if (mob.isInvisible()) return;
        float progress = permanent ? 1 : MobCrystallization.fraction(mob, partialTick);
        if (progress <= 0) return;
        var vertices = buffers.getBuffer(RenderType.entityCutout(TEXTURE));
        int overlay = LivingEntityRenderer.getOverlayCoords(mob, 0);
        int glow = LightTexture.pack(Math.max(5, LightTexture.block(light)), LightTexture.sky(light));
        for (var joint : joints) {
            if (!joint.bone.visible) continue;
            pose.pushPose();
            if (getParentModel().young && getParentModel() instanceof HumanoidModel<?>) {
                // Match the separate head and body transforms used by baby zombies.
                float size = joint.name.equals("head") ? .75f : .5f;
                pose.scale(size, size, size);
                pose.translate(0, joint.name.equals("head") ? 1f : 1.5f, 0);
            }
            joint.bone.translateAndRotate(pose);
            if (!permanent) joint.grow(pose, progress, mob instanceof Spider);
            joint.growth.render(pose, vertices, glow, overlay);
            pose.popPose();
        }
    }
}
