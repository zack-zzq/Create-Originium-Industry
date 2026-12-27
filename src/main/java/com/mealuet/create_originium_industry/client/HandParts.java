package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** A held item's pivot is its centre in model space. Resolve partials against the current resource pack. */
record HandParts(ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
    static ModelResourceLocation model(String name) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(
                CreateOriginiumIndustry.MODID, "item/motion/" + name));
    }

    int lit(int minimum) {
        return LightTexture.pack(Math.max(minimum, LightTexture.block(light)), LightTexture.sky(light));
    }

    void draw(ModelResourceLocation part) {
        draw(part, light);
    }

    void draw(ModelResourceLocation part, int brightness) {
        draw(Minecraft.getInstance().getModelManager().getModel(part), brightness);
    }

    void draw(BakedModel part, int brightness) {
        if (part == null) return;
        Minecraft.getInstance().getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers,
                brightness, overlay, part);
    }
}
