package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.entity.BellWarden;
import com.mealuet.create_originium_industry.entity.RuinSentinel;
import com.mealuet.create_originium_industry.entity.TideSkimmer;
import com.mealuet.create_originium_industry.entity.BellMedusa;
import com.mealuet.create_originium_industry.entity.RivetPincer;
import com.mealuet.create_originium_industry.entity.FogLantern;
import com.mealuet.create_originium_industry.entity.WinchHound;
import com.mealuet.create_originium_industry.index.COIEntityTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Use the animated mesh for both passes, so the lamps always travel with the joints. */
final class RuinSentinelRenderer<T extends RuinSentinel> extends MobRenderer<T, HierarchicalModel<T>> {
    private static final ModelLayerLocation SKIMMER = new ModelLayerLocation(id("aegir_tide_skimmer"), "main");
    private static final ModelLayerLocation WARDEN = new ModelLayerLocation(id("iberian_bell_warden"), "main");
    private static final ModelLayerLocation MEDUSA = new ModelLayerLocation(id("aegir_bell_medusa"), "main");
    private static final ModelLayerLocation PINCER = new ModelLayerLocation(id("aegir_rivet_pincer"), "main");
    private static final ModelLayerLocation LANTERN = new ModelLayerLocation(id("iberian_fog_lantern"), "main");
    private static final ModelLayerLocation HOUND = new ModelLayerLocation(id("iberian_winch_hound"), "main");
    private final ResourceLocation skin;

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, path);
    }

    static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(SKIMMER, TideSkimmerModel::mesh);
        event.registerLayerDefinition(WARDEN, BellWardenModel::mesh);
        event.registerLayerDefinition(MEDUSA, BellMedusaModel::mesh);
        event.registerLayerDefinition(PINCER, RivetPincerModel::mesh);
        event.registerLayerDefinition(LANTERN, FogLanternModel::mesh);
        event.registerLayerDefinition(HOUND, WinchHoundModel::mesh);
    }

    static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(COIEntityTypes.TIDE_SKIMMER.get(), ctx -> new RuinSentinelRenderer<TideSkimmer>(
                ctx, new TideSkimmerModel(ctx.bakeLayer(SKIMMER)), SKIMMER, .58f));
        event.registerEntityRenderer(COIEntityTypes.BELL_WARDEN.get(), ctx -> new RuinSentinelRenderer<BellWarden>(
                ctx, new BellWardenModel(ctx.bakeLayer(WARDEN)), WARDEN, .54f));
        event.registerEntityRenderer(COIEntityTypes.BELL_MEDUSA.get(), ctx -> new RuinSentinelRenderer<BellMedusa>(
                ctx, new BellMedusaModel(ctx.bakeLayer(MEDUSA)), MEDUSA, 0.52f));
        event.registerEntityRenderer(COIEntityTypes.RIVET_PINCER.get(), ctx -> new RuinSentinelRenderer<RivetPincer>(
                ctx, new RivetPincerModel(ctx.bakeLayer(PINCER)), PINCER, 0.7f));
        event.registerEntityRenderer(COIEntityTypes.FOG_LANTERN.get(), ctx -> new RuinSentinelRenderer<FogLantern>(
                ctx, new FogLanternModel(ctx.bakeLayer(LANTERN)), LANTERN, 0.45f));
        event.registerEntityRenderer(COIEntityTypes.WINCH_HOUND.get(), ctx -> new RuinSentinelRenderer<WinchHound>(
                ctx, new WinchHoundModel(ctx.bakeLayer(HOUND)), HOUND, 0.49f));
    }

    private RuinSentinelRenderer(EntityRendererProvider.Context context, HierarchicalModel<T> model,
                                 ModelLayerLocation layer, float radius) {
        super(context, model, radius);
        String base = "textures/entity/" + layer.getModel().getPath();
        skin = id(base + ".png");
        RenderType glow = RenderType.eyes(id(base + "_lights.png"));
        addLayer(new RenderLayer<>(this) {
            @Override
            public void render(PoseStack stack, MultiBufferSource buffers, int light, T mob, float walk,
                               float speed, float partial, float age, float yaw, float pitch) {
                if (mob.isInvisible() || !mob.isAlive() || mob.action() == RuinSentinel.Pose.STUNNED) return;
                int v = switch (mob.action()) {
                    case WINDUP -> (int) (190 + 65 * Mth.sin(age * 1.45f));
                    case STRIKE -> 255;
                    case RECOVER -> 55;
                    default -> (int) (110 + 26 * Mth.sin(age * .09f));
                };
                getParentModel().renderToBuffer(stack, buffers.getBuffer(glow), LightTexture.FULL_BRIGHT,
                        OverlayTexture.NO_OVERLAY, FastColor.ARGB32.color(255, v, v, v));
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return skin;
    }
}
