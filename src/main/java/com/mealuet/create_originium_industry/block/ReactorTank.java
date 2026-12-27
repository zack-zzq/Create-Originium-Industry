package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.index.COIAttachments;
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
        return TankGroup.controllerAt(world, core.relative(out.getOpposite()));
    }
}
