package com.mealuet.create_originium_industry.mixin;

import com.mealuet.create_originium_industry.client.WeaponLayer;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
abstract class PlayerGripMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void coi$grip(LivingEntity entity, float walk, float amount, float age, float yaw, float pitch,
                          CallbackInfo ci) {
        if (entity instanceof AbstractClientPlayer player)
            WeaponLayer.prepare((PlayerModel<?>) (Object) this, player, age);
    }
}
