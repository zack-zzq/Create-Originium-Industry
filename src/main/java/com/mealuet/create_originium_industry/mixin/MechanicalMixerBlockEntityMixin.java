package com.mealuet.create_originium_industry.mixin;

import com.mealuet.create_originium_industry.core.oridust.DustProductionHelper;
import com.mealuet.create_originium_industry.core.purest.BasinProcessRequirements;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.processing.basin.BasinOperatingBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = MechanicalMixerBlockEntity.class, remap = false)
public abstract class MechanicalMixerBlockEntityMixin extends BasinOperatingBlockEntity {
    protected MechanicalMixerBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    // Early Create 6 caps long mixes at 512 ticks. This drains the shared header before
    // condensate can reach distant mixers. Newer releases have removed the upper bound.
    @ModifyArg(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;clamp(III)I"),
            index = 2, require = 0)
    private int coi$recoveryTimeLimit(int limit) {
        if (limit == 512 && level instanceof ServerLevel server
                && BasinProcessRequirements.isRecovery(DustProductionHelper.resolveRecipeId(server, currentRecipe))) {
            return Integer.MAX_VALUE;
        }
        return limit;
    }
}
