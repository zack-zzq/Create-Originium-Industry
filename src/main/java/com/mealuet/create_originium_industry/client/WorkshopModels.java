package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/** Moving parts use the same baked cuboids, UVs and atlas as the inventory model. */
final class WorkshopModels {
    private final ModelBlockRenderer renderer;

    WorkshopModels(BlockEntityRendererProvider.Context context) {
        renderer = context.getBlockRenderDispatcher().getModelRenderer();
    }

    static ModelResourceLocation part(String name) {
        return ModelResourceLocation.standalone(ResourceLocation.fromNamespaceAndPath(
                CreateOriginiumIndustry.MODID, "block/" + name));
    }

    void draw(ModelResourceLocation part, BlockState state, PoseStack pose, MultiBufferSource buffers,
              int light, int overlay) {
        var model = Minecraft.getInstance().getModelManager().getModel(part);
        renderer.renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), state,
                model, 1, 1, 1, light, overlay, ModelData.EMPTY, null);
    }
}
