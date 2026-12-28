package com.mealuet.create_originium_industry.worldgen;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;

import javax.annotation.Nullable;

/**
 * Vanilla tries up to four Aegir landmarks on the same candidate chunk. Share the expensive
 * terrain columns for that one search. Structure starts, templates and biome rules still go
 * through the normal structure manager, including chunks generated with older packs.
 */
final class CoastalSoundings {
    private static final ThreadLocal<CoastalSoundings> SEARCH = new ThreadLocal<>();
    private final ChunkGenerator generator;
    private final RandomState noise;
    private final Long2IntOpenHashMap heights = new Long2IntOpenHashMap();
    private final Long2IntOpenHashMap flooded = new Long2IntOpenHashMap();

    private CoastalSoundings(ServerLevel level) {
        generator = level.getChunkSource().getGenerator();
        noise = level.getChunkSource().randomState();
    }

    @Nullable
    static BlockPos locate(ServerLevel level, TagKey<Structure> destination, BlockPos origin, int radius, boolean skip) {
        var parent = SEARCH.get();
        SEARCH.set(new CoastalSoundings(level));
        try {
            return level.findNearestMapStructure(destination, origin, radius, skip);
        } finally {
            if (parent == null) SEARCH.remove();
            else SEARCH.set(parent);
        }
    }

    private boolean matches(GenerationContext ctx) {
        return generator == ctx.chunkGenerator() && noise == ctx.randomState();
    }

    static int floor(GenerationContext ctx, int x, int z) {
        var search = SEARCH.get();
        if (search == null || !search.matches(ctx)) return sample(ctx, x, z);
        return search.heights.computeIfAbsent(ChunkPos.asLong(x, z), key -> sample(ctx, x, z));
    }

    private static int sample(GenerationContext ctx, int x, int z) {
        return ctx.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                ctx.heightAccessor(), ctx.randomState());
    }

    static boolean water(GenerationContext ctx, int x, int z, int sea) {
        var search = SEARCH.get();
        if (search == null || !search.matches(ctx)) return flooded(ctx, x, z, sea);
        return search.flooded.computeIfAbsent(ChunkPos.asLong(x, z), key -> flooded(ctx, x, z, sea) ? 1 : 0) == 1;
    }

    private static boolean flooded(GenerationContext ctx, int x, int z, int sea) {
        return ctx.chunkGenerator().getBaseColumn(x, z, ctx.heightAccessor(), ctx.randomState())
                .getBlock(sea - 1).getFluidState().is(FluidTags.WATER);
    }
}
