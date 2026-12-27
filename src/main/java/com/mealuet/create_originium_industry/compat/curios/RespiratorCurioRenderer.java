package com.mealuet.create_originium_industry.compat.curios;

import com.mealuet.create_originium_industry.index.COIItems;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

/** Reuse the helmet-slot model and the wearer's actual head pose, including crouching. */
public final class RespiratorCurioRenderer implements ICurioRenderer {
    public static void register() {
        CuriosRendererRegistry.register(COIItems.ORIGINIUM_RESPIRATOR.get(), RespiratorCurioRenderer::new);
    }

    @Override
    public <T extends LivingEntity, M extends EntityModel<T>> void render(
            ItemStack stack, SlotContext slot, PoseStack pose, RenderLayerParent<T, M> parent,
            MultiBufferSource buffers, int light, float limbSwing, float swingAmount, float partialTick,
            float age, float headYaw, float headPitch) {
        if (!(parent.getModel() instanceof HeadedModel model)) return;
        var wearer = slot.entity();
        ItemStack helmet = wearer.getItemBySlot(EquipmentSlot.HEAD);
        if (COIItems.ORIGINIUM_RESPIRATOR.isIn(helmet)) return;
        pose.pushPose();
        model.getHead().translateAndRotate(pose);
        CustomHeadLayer.translateToHead(pose, false);
        if (!helmet.isEmpty()) pose.scale(1.12f, 1.04f, 1.12f);
        Minecraft.getInstance().getItemRenderer().renderStatic(wearer, stack, ItemDisplayContext.HEAD, false,
                pose, buffers, wearer.level(), light, OverlayTexture.NO_OVERLAY, wearer.getId());
        pose.popPose();
    }
}
