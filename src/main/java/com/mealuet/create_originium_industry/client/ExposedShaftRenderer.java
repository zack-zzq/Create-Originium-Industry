package com.mealuet.create_originium_industry.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/**
 * Render the shaft with the whole block's bounds. Culling its instance independently
 * can hide a visible end when looking obliquely into the recessed bearing.
 */
public final class ExposedShaftRenderer<T extends KineticBlockEntity> extends SafeBlockEntityRenderer<T> {
    public ExposedShaftRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    protected void renderSafe(T be, float partialTicks, PoseStack pose, MultiBufferSource buffers,
                              int light, int overlay) {
        var shaft = KineticBlockEntityRenderer.shaft(KineticBlockEntityRenderer.getRotationAxisOf(be));
        KineticBlockEntityRenderer.renderRotatingKineticBlock(be, shaft, pose,
                buffers.getBuffer(RenderType.solid()), light);
    }
}
