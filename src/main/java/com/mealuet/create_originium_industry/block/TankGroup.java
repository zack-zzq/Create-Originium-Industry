package com.mealuet.create_originium_industry.block;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;

/** Locate an ordinary Create tank without loading chunks or following a stale multiblock link. */
final class TankGroup {
    private TankGroup() {}

    @Nullable
    static FluidTankBlockEntity controllerAt(Level world, BlockPos support) {
        if (!world.hasChunkAt(support) || !AllBlocks.FLUID_TANK.has(world.getBlockState(support))
                || !(world.getBlockEntity(support) instanceof FluidTankBlockEntity part) || part.isRemoved()) return null;
        BlockPos origin = part.getController();
        if (!world.hasChunkAt(origin) || !AllBlocks.FLUID_TANK.has(world.getBlockState(origin))) return null;
        FluidTankBlockEntity tank = part.getControllerBE();
        if (tank == null || tank.isRemoved() || !tank.isController()) return null;
        // The tank's fluid update visits the whole footprint. Waiting here
        // also keeps capability calls from pulling in an unloaded neighbour.
        int edge = tank.getWidth() - 1;
        if (edge > 0 && (!world.hasChunkAt(origin.east(edge)) || !world.hasChunkAt(origin.south(edge))
                || !world.hasChunkAt(origin.offset(edge, 0, edge)))) return null;
        // During a split a part can still point to the previous, smaller controller.
        int x = support.getX() - origin.getX();
        int y = support.getY() - origin.getY();
        int z = support.getZ() - origin.getZ();
        return x >= 0 && x < tank.getWidth() && z >= 0 && z < tank.getWidth() && y >= 0 && y < tank.getHeight()
                ? tank : null;
    }
}
