package com.mealuet.create_originium_industry.mixin;

import com.mealuet.create_originium_industry.client.WeaponLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.PlayerItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerItemInHandLayer.class)
abstract class PlayerHeldItemMixin {
    @Inject(method = "renderArmWithItem", at = @At("HEAD"), cancellable = true)
    private void coi$held(LivingEntity wearer, ItemStack item, ItemDisplayContext view, HumanoidArm arm,
                          PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        var model = ((PlayerItemInHandLayer<?, ?>) (Object) this).getParentModel();
        if (model instanceof PlayerModel<?> skin && WeaponLayer.occupied(skin, wearer.getId(), arm)) ci.cancel();
    }
}
