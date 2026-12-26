package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ArmorStandRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

/** Chest-slot filters are equipable items. Render the harness without granting armour attributes. */
final class CanisterLayer<T extends LivingEntity, M extends HumanoidModel<T>> extends RenderLayer<T, M> {
    private static final ModelResourceLocation FILTER = worn("originium_filter_canister");
    private static final ModelResourceLocation SEALED = worn("originium_sealed_canister");

    private final ItemRenderer items;
    private final ModelManager models;

    private CanisterLayer(RenderLayerParent<T, M> parent, EntityRendererProvider.Context context) {
        super(parent);
        items = context.getItemRenderer();
        models = context.getModelManager();
    }

    private static ModelResourceLocation worn(String id) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(
                CreateOriginiumIndustry.MODID, "item/worn/" + id));
    }

    static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(FILTER);
        event.register(SEALED);
    }

    static void addLayers(EntityRenderersEvent.AddLayers event) {
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new CanisterLayer<>(renderer, event.getContext()));
            }
        }
        if (event.getRenderer(EntityType.ARMOR_STAND) instanceof ArmorStandRenderer stand) {
            stand.addLayer(new CanisterLayer<>(stand, event.getContext()));
        }
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, T entity, float limbSwing,
                       float swingAmount, float partialTick, float age, float headYaw, float headPitch) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        ModelResourceLocation model;
        if (chest.is(COIItems.ORIGINIUM_FILTER_CANISTER.get())) {
            model = FILTER;
        } else if (chest.is(COIItems.ORIGINIUM_SEALED_CANISTER.get())) {
            model = SEALED;
        } else {
            return;
        }

        pose.pushPose();
        getParentModel().body.translateAndRotate(pose);
        // The body pivot is at the shoulders, six pixels above the centre of the torso.
        pose.translate(0, 6 / 16f, 0);
        pose.scale(-1, -1, 1);
        items.render(chest, ItemDisplayContext.NONE, false, pose, buffer, light, OverlayTexture.NO_OVERLAY,
                models.getModel(model));
        pose.popPose();
    }
}
