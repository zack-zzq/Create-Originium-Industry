package com.mealuet.create_originium_industry.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Hand-only models. The item renderer has already applied the right or left grip from the JSON. */
abstract class HeldItemExtension implements IClientItemExtensions {
    private BlockEntityWithoutLevelRenderer renderer;

    @Override
    public final BlockEntityWithoutLevelRenderer getCustomRenderer() {
        // The renderer dispatchers are only available after extension registration.
        if (renderer == null) renderer = new Renderer(Minecraft.getInstance());
        return renderer;
    }

    abstract void draw(HandParts parts, ItemDisplayContext context, float partialTick);

    private final class Renderer extends BlockEntityWithoutLevelRenderer {
        private Renderer(Minecraft mc) {
            super(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                                 MultiBufferSource buffers, int light, int overlay) {
            pose.pushPose();
            pose.translate(.5, .5, .5);
            draw(new HandParts(stack, pose, buffers, light, overlay), context,
                    Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(true));
            pose.popPose();
        }
    }
}
