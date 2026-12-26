package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.index.COIAttachments;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** The Create controller owns the fluid. Never assume the tank touching the core is the controller. */
record ReactorTank(FluidTankBlockEntity controller, double cooling, boolean hasCooler, boolean available) {
    FluidTank inventory() {
        return controller.getTankInventory();
    }

    static ReactorTank inspect(ServerLevel world, BlockPos core, Direction out) {
        FluidTankBlockEntity tank = find(world, core, out);
        if (tank == null || tank.getTotalTankSize() < 2 || tank.boiler.isActive()) return null;
        int width = tank.getWidth();
        BlockPos floor = tank.getBlockPos().below();
        var cursor = new BlockPos.MutableBlockPos();
        double total = 0;
        boolean hasCooler = false;
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < width; z++) {
                cursor.setWithOffset(floor, x, 0, z);
                if (!world.hasChunkAt(cursor)) return null;
                if (world.getBlockEntity(cursor) instanceof CoolingChamberBlockEntity cooler) {
                    hasCooler = true;
                    total += cooler.coolingFactor();
                }
            }
        }
        return new ReactorTank(tank, total, hasCooler, tank.getData(COIAttachments.REACTOR_MOUNT).claim(world, tank, core));
    }

    static FluidTankBlockEntity find(Level world, BlockPos core, Direction out) {
        BlockPos support = core.relative(out.getOpposite());
        if (!world.hasChunkAt(support) || !AllBlocks.FLUID_TANK.has(world.getBlockState(support))
                || !(world.getBlockEntity(support) instanceof FluidTankBlockEntity part)) return null;
        BlockPos origin = part.getController();
        if (!world.hasChunkAt(origin) || !AllBlocks.FLUID_TANK.has(world.getBlockState(origin))) return null;
        FluidTankBlockEntity tank = part.getControllerBE();
        if (tank == null || !tank.isController()) return null;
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
