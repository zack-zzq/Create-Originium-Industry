package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.block.DustMeterBlock;
import com.mealuet.create_originium_industry.block.DustMeterBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;

public final class DustMeterRenderer extends SafeBlockEntityRenderer<DustMeterBlockEntity> {
    private static final ModelResourceLocation NEEDLE = WorkshopModels.part("meter/needle");
    private static final float PIVOT = 6f / 16;
    private final WorkshopModels parts;

    public DustMeterRenderer(BlockEntityRendererProvider.Context context) {
        parts = new WorkshopModels(context);
    }

    static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(NEEDLE);
    }

    @Override
    protected void renderSafe(DustMeterBlockEntity meter, float partialTicks, PoseStack pose,
                              MultiBufferSource buffers, int light, int overlay) {
        var state = meter.getBlockState();
        var facing = state.getValue(DustMeterBlock.FACING);
        pose.pushPose();
        pose.translate(.5, PIVOT, .5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - facing.toYRot()));
        pose.mulPose(Axis.ZP.rotationDegrees(144 * meter.dialPosition(partialTicks) - 72));
        pose.translate(-.5, -PIVOT, -.5);
        parts.draw(NEEDLE, state, pose, buffers, light, overlay);
        pose.popPose();
    }
}
