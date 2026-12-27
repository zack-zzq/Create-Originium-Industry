package com.mealuet.create_originium_industry.core.oridust;

import com.mealuet.create_originium_industry.advancement.COIAdvancements;
import com.mealuet.create_originium_industry.block.ProcessSieveBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlock;
import com.simibubi.create.content.processing.basin.BasinOperatingBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Shared purification path for machine emission and (via {@link IDustPurifier})
 * ambient chunk absorption.
 * <p>
 * Nearby search is the emission block plus its six neighbours so a kinetic
 * filter can sit beside a mill or crushing wheel. Include the faces of an
 * adjacent Basin and of the Basin operated by a mixer or press two blocks up.
 */
public final class DustPurification {

    private DustPurification() {}

    /**
     * Apply {@code purifiers} in list order. Each active purifier captures
     * {@code round(remaining * factor)} of what is left (factor clamped to
     * {@code [0, 1]}). Remainder is what {@link IOridustProducer} should
     * deposit into the world.
     */
    public static PurificationResult reduceEmission(int incoming, List<IDustPurifier> purifiers) {
        int amount = Math.max(0, incoming);
        if (amount == 0 || purifiers == null || purifiers.isEmpty()) {
            return PurificationResult.unchanged(amount);
        }

        int remaining = amount;
        int capturedTotal = 0;
        int byproductTotal = 0;

        for (IDustPurifier purifier : purifiers) {
            if (purifier == null || !purifier.isPurifierActive() || remaining <= 0) {
                continue;
            }
            double factor = Math.max(0.0, Math.min(1.0, purifier.emissionCaptureFactor()));
            if (factor <= 0.0) {
                continue;
            }
            int captured = (int) Math.round(remaining * factor);
            captured = Math.min(remaining, Math.max(0, captured));
            if (captured <= 0) {
                continue;
            }
            remaining -= captured;
            capturedTotal += captured;
            int items = Math.max(0, purifier.acceptCapturedDust(captured));
            byproductTotal += items;
        }

        return new PurificationResult(amount, remaining, capturedTotal, byproductTotal);
    }

    /**
     * Reduce emission using the devices found by {@link #findNearby}.
     */
    public static PurificationResult reduceNearby(ServerLevel level, BlockPos pos, int incoming) {
        if (level == null || pos == null) {
            return PurificationResult.unchanged(Math.max(0, incoming));
        }
        PurificationResult result = reduceEmission(incoming, findNearby(level, pos));
        if (result.captured() > 0) {
            COIAdvancements.dustPurified(level, pos);
        }
        return result;
    }

    /**
     * Block entities implementing {@link IDustPurifier} at {@code pos} and
     * adjacent faces. Order is self, then {@link Direction} declaration order,
     * then neighbours of the operator's Basin. Visit each device only once.
     */
    public static List<IDustPurifier> findNearby(ServerLevel level, BlockPos pos) {
        List<IDustPurifier> list = new ArrayList<>(16);
        if (level == null || pos == null) {
            return list;
        }
        Set<BlockPos> seen = new HashSet<>();
        if (!level.hasChunkAt(pos)) return list;
        addIfPurifier(level, pos, null, list, seen);
        for (Direction direction : Direction.values()) {
            BlockPos neighbour = pos.relative(direction);
            if (!level.hasChunkAt(neighbour)) continue;
            addIfPurifier(level, neighbour, null, list, seen);
            if (BasinBlock.isBasin(level, neighbour)) addBasinFaces(level, neighbour, list, seen);
        }
        if (level.getBlockEntity(pos) instanceof BasinOperatingBlockEntity && BasinBlock.isBasin(level, pos.below(2))) {
            addBasinFaces(level, pos.below(2), list, seen);
        }
        return list;
    }

    private static void addBasinFaces(ServerLevel level, BlockPos basin, List<IDustPurifier> list, Set<BlockPos> seen) {
        for (Direction face : Direction.values()) {
            addIfPurifier(level, basin.relative(face), basin, list, seen);
        }
    }

    private static void addIfPurifier(ServerLevel level, BlockPos pos, @Nullable BlockPos basin,
                                      List<IDustPurifier> list, Set<BlockPos> seen) {
        if (seen.contains(pos) || !level.hasChunkAt(pos)) return;
        BlockEntity be = level.getBlockEntity(pos);
        // Direct neighbours can scrub the air. Extending the search through a Basin
        // must never spend a mesh mounted on the far side of a different machine.
        if (basin != null && be instanceof ProcessSieveBlockEntity sieve && !sieve.mountedOn(basin)) return;
        if (be instanceof IDustPurifier purifier) {
            seen.add(pos);
            list.add(purifier);
        }
    }
}
