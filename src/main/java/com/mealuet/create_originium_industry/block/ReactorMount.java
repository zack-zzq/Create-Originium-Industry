package com.mealuet.create_originium_industry.block;

import com.mealuet.create_originium_industry.index.COIAttachments;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;

import javax.annotation.Nullable;
import java.util.List;

/** One heat budget per tank. This transient attachment is reacquired after a reload or a split. */
public final class ReactorMount {
    private BlockPos owner;

    /** Read a live claim without loading chunks, creating an attachment or competing for ownership. */
    @Nullable
    public static PowerCoreBlockEntity attachedCore(FluidTankBlockEntity part) {
        var world = part.getLevel();
        if (world == null || part.isRemoved() || !world.hasChunkAt(part.getController())) return null;
        var controller = part.getControllerBE();
        if (controller == null || controller.isRemoved() || !controller.isController() || controller.boiler.isActive()) {
            return null;
        }
        BlockPos pos;
        if (world.isClientSide) {
            var jacket = ReactorJackets.lookup(part);
            if (jacket == null) return null;
            pos = jacket.owner();
        } else {
            if (!controller.hasData(COIAttachments.REACTOR_MOUNT)) return null;
            pos = controller.getData(COIAttachments.REACTOR_MOUNT).owner;
        }
        if (pos == null || !world.hasChunkAt(pos)
                || !(world.getBlockEntity(pos) instanceof PowerCoreBlockEntity core) || core.isRemoved()) return null;
        var bounds = core.shell();
        if (bounds == null || !bounds.origin().equals(controller.getBlockPos())
                || bounds.width() != controller.getWidth() || bounds.height() != controller.getHeight()
                || !bounds.contains(part.getBlockPos())) return null;
        return core;
    }

    public static boolean appendGoggles(FluidTankBlockEntity tank, List<Component> tooltip) {
        var core = attachedCore(tank);
        return core != null && core.appendVesselGoggles(tooltip);
    }

    boolean claim(ServerLevel world, FluidTankBlockEntity tank, BlockPos position) {
        if (position.equals(owner)) return true;
        if (owner != null && world.hasChunkAt(owner)
                && world.getBlockEntity(owner) instanceof PowerCoreBlockEntity other
                && ReactorTank.find(world, owner, other.outward()) == tank) return false;
        owner = position.immutable();
        return true;
    }
}
