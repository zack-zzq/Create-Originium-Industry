package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.entity.WatchlightBolt;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

final class WatchlightBoltRenderer extends EntityRenderer<WatchlightBolt> {
    static final ModelResourceLocation BOLT = HandParts.model("watchlight_bolt");
    private final ItemStack shard = COIItems.ORIGINIUM_SHARD.asStack();

    WatchlightBoltRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(WatchlightBolt bolt, float yaw, float t, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        var at = bolt.getPosition(t);
        // The authoritative ray starts at the eye. Let the visible shot clear the barrel first.
        if (bolt.tickCount <= 2 && bolt.getOwner() != null && at.distanceToSqr(bolt.getOwner().getEyePosition(t)) < 1.9) return;
        if (entityRenderDispatcher.distanceToSqr(at.x, at.y, at.z) < .36) return;
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        pose.mulPose(Axis.XP.rotationDegrees(90 - bolt.getViewXRot(t)));
        pose.mulPose(Axis.YP.rotationDegrees((bolt.tickCount + t) * 46));
        new HandParts(shard, pose, buffers, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY).draw(BOLT);
        pose.popPose();
        super.render(bolt, yaw, t, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(WatchlightBolt bolt) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
