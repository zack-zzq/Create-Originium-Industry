package com.mealuet.create_originium_industry.block;

import com.google.common.collect.MapMaker;
import com.mealuet.create_originium_industry.core.reactor.ReactorShell;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client view of the server's mount claims. Rendering threads consult only
 * immutable bounds and the controller id of the current tank part. Weak world
 * keys keep different dimensions, previews and replay worlds independent.
 */
public final class ReactorJackets {
    private static final Map<Level, Map<BlockPos, ReactorShell>> SHELLS =
            new MapMaker().weakKeys().makeMap();

    private ReactorJackets() {}

    @Nullable
    public static ReactorShell lookup(FluidTankBlockEntity part) {
        Level world = part.getLevel();
        if (world == null) return null;
        var shells = SHELLS.get(world);
        if (shells == null) return null;
        var shell = shells.get(part.getController());
        return shell != null && shell.contains(part.getBlockPos()) ? shell : null;
    }

    /** Called on the client thread. A late removal from a previous owner cannot clear its successor. */
    static void replace(Level level, @Nullable ReactorShell before, @Nullable ReactorShell after) {
        if (!level.isClientSide || before == after) return;
        var shells = SHELLS.computeIfAbsent(level, ignored -> new ConcurrentHashMap<>());
        if (before != null && shells.remove(before.origin(), before)) redraw(level, before);
        if (after != null) {
            var replaced = shells.put(after.origin(), after);
            if (replaced != null && !replaced.equals(after)) redraw(level, replaced);
            redraw(level, after);
        }
    }

    // Mark one position in every affected render section, even across chunk boundaries.
    private static void redraw(Level level, ReactorShell shell) {
        var min = shell.origin();
        var max = min.offset(shell.width() - 1, shell.height() - 1, shell.width() - 1);
        var first = SectionPos.of(min);
        var last = SectionPos.of(max);
        SectionPos.betweenClosedStream(first.x(), first.y(), first.z(), last.x(), last.y(), last.z()).forEach(section -> {
            var pos = new BlockPos(Math.max(min.getX(), section.minBlockX()), Math.max(min.getY(), section.minBlockY()),
                    Math.max(min.getZ(), section.minBlockZ()));
            if (!level.hasChunkAt(pos)) return;
            var state = level.getBlockState(pos);
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        });
    }
}
