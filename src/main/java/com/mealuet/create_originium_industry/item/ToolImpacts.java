package com.mealuet.create_originium_industry.item;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Only successful actions throw chips and sparks. Rendering and idle motion never produce dust. */
final class ToolImpacts {
    private ToolImpacts() {}

    static void drill(ServerLevel level, BlockState state, BlockPos pos, ItemStack stack) {
        boolean driven = ToolDrive.engaged(stack);
        var at = Vec3.atCenterOf(pos);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state).setPos(pos),
                at.x, at.y, at.z, driven ? 8 : 4, .22, .2, .22, .095);
        if (driven) level.sendParticles(ParticleTypes.WAX_ON, at.x, at.y, at.z, 4, .25, .15, .25, .045);
    }

    static void saw(ServerLevel level, LivingEntity victim, LivingEntity wielder, ItemStack stack) {
        boolean driven = ToolDrive.engaged(stack);
        var at = victim.getBoundingBox().getCenter();
        var toward = wielder.getEyePosition().subtract(at).normalize().scale(victim.getBbWidth() * .52);
        at = at.add(toward);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, driven ? 7 : 4, .18, .22, .18, .04);
        if (driven) level.sendParticles(ParticleTypes.WAX_ON, at.x, at.y, at.z, 5, .13, .25, .13, .05);
    }

    static void scan(ServerLevel level, Vec3 at) {
        level.sendParticles(ParticleTypes.WAX_ON, at.x, at.y, at.z, 5, .11, .12, .11, .012);
    }
}
