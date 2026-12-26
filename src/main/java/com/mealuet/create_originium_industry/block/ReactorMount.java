package com.mealuet.create_originium_industry.block;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** One heat budget per tank. This transient attachment is reacquired after a reload or a split. */
public final class ReactorMount {
    private BlockPos owner;

    boolean claim(ServerLevel world, FluidTankBlockEntity tank, BlockPos position) {
        if (position.equals(owner)) return true;
        if (owner != null && world.hasChunkAt(owner)
                && world.getBlockEntity(owner) instanceof PowerCoreBlockEntity other
                && ReactorTank.find(world, owner, other.outward()) == tank) return false;
        owner = position.immutable();
        return true;
    }
}
