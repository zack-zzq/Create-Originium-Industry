package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.block.CoolingChamberBlock;
import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.core.reactor.CoolingKind;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;

public final class CoolingChamberRenderer extends SafeBlockEntityRenderer<CoolingChamberBlockEntity> {
    private static final ModelResourceLocation HEAD = WorkshopModels.part("cooler/head");
    private static final ModelResourceLocation BODY = WorkshopModels.part("cooler/body");
    private final WorkshopModels parts;

    public CoolingChamberRenderer(BlockEntityRendererProvider.Context context) {
        parts = new WorkshopModels(context);
    }

    static void registerModels(ModelEvent.RegisterAdditional event) {
        event.register(HEAD);
        event.register(BODY);
    }

    @Override
    protected void renderSafe(CoolingChamberBlockEntity cooler, float partialTicks, PoseStack pose,
                              MultiBufferSource buffers, int light, int overlay) {
        var state = cooler.getBlockState();
        var tier = state.getValue(CoolingChamberBlock.COOLING);
        var pos = cooler.getBlockPos();
        float time = AnimationTickHolder.getRenderTime(cooler.getLevel()) + (pos.asLong() & 255);
        float speed = tier == CoolingKind.SUPER ? .16f : tier == CoolingKind.NORMAL ? .10f : .055f;
        float bob = Mth.sin(time * speed) * (tier == CoolingKind.IDLE ? .008f : .022f);
        var eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(Vec3.atCenterOf(pos));
        float yaw = cooler.isVirtual() ? .37f : (float) Math.atan2(-eye.x, -eye.z);
        float tilt = cooler.isVirtual() ? 0 : Mth.clamp((float) eye.y * .08f, -.14f, .14f);

        pose.pushPose();
        pose.translate(.5, bob, .5);
        pose.mulPose(Axis.YP.rotation(yaw));
        pose.translate(-.5, 0, -.5);
        parts.draw(BODY, state, pose, buffers, light, overlay);
        pose.translate(.5, .68, .5);
        pose.mulPose(Axis.YP.rotation(.15f * Mth.sin(time * .07f)));
        pose.mulPose(Axis.XP.rotation(tilt));
        pose.translate(-.5, -.68, -.5);
        parts.draw(HEAD, state, pose, buffers, light, overlay);
        pose.popPose();
    }
}
