package com.mealuet.create_originium_industry.core.oridust.internal;

import com.mealuet.create_originium_industry.compat.WorldSpace;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COITags;
import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Condenses airborne dust into deposits near players. No chunk tickets, block
 * entities, persistent growth counters or iteration over the SavedData map.
 */
public final class CrystalClusterGrowth {

    private static final int VERTICAL_RANGE = 8;

    private CrystalClusterGrowth() {}

    @SubscribeEvent
    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && !level.players().isEmpty()) {
            growNearPlayers(level, level.players(), level.getGameTime(), level.getRandom());
        }
    }

    /** One roll per distinct hot chunk in the 3×3 windows, even in a crowded factory. */
    public static int growNearPlayers(ServerLevel level, Iterable<? extends Player> players,
                                      long gameTime, RandomSource random) {
        if (!COIConfig.ENABLE_CRYSTAL_CLUSTERS.get()
                || gameTime % COIConfig.CLUSTER_GROWTH_INTERVAL.get() != 0) {
            return 0;
        }
        int cost = COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get();
        double chance = COIConfig.CLUSTER_GROWTH_CHANCE.get();
        if (cost <= 0 || chance <= 0 || !allowedDimension(level.dimension().location())) {
            return 0;
        }

        int configured = COIConfig.CLUSTER_MIN_DUST.get();
        int threshold = Math.max(cost, configured == 0 ? COIConfig.DUST_LEVEL_HIGH.get() : configured);
        LongOpenHashSet checked = new LongOpenHashSet();
        int grown = 0;
        for (Player player : players) {
            if (player.isSpectator() || !player.isAlive()) continue;
            BlockPos feet = BlockPos.containing(WorldSpace.toLogical(level, player.position()));
            ChunkPos center = new ChunkPos(feet);
            for (int x = center.x - 1; x <= center.x + 1; x++) {
                for (int z = center.z - 1; z <= center.z + 1; z++) {
                    if (!checked.add(ChunkPos.asLong(x, z))) continue;
                    ChunkPos chunk = new ChunkPos(x, z);
                    if (OriginiumDustManager.getDust(level, chunk) < threshold || random.nextDouble() >= chance) {
                        continue;
                    }
                    LevelChunk loaded = level.getChunkSource().getChunkNow(x, z);
                    if (loaded == null) continue;
                    BlockPos column = growthColumn(level.getSeed(), chunk, feet.getY(), random.nextInt(4));
                    if (placeInColumn(level, loaded, column)) {
                        OriginiumDustManager.addDust(level, chunk, -cost, DustReason.CRYSTALLIZATION);
                        grown++;
                    }
                }
            }
        }
        return grown;
    }

    private static boolean allowedDimension(ResourceLocation dimension) {
        for (String id : COIConfig.CLUSTER_DIMENSIONS.get()) {
            if (dimension.equals(ResourceLocation.tryParse(id))) return true;
        }
        return false;
    }

    /**
     * Four repeatable sites, one per quadrant. Keeps long-running factories
     * from carpeting a floor and leaves a margin for neighbour updates.
     */
    public static BlockPos growthColumn(long seed, ChunkPos chunk, int y, int site) {
        // Each site takes four different bits of the world/chunk hash.
        long hash = HashCommon.mix(seed ^ chunk.toLong()) >>> (4 * site);
        int x = 2 + 8 * (site & 1) + (int) (hash & 3);
        int z = 2 + 8 * (site >> 1) + (int) ((hash >>> 2) & 3);
        return chunk.getBlockAt(x, y, z);
    }

    /** Search nearest first so a cave floor takes priority over the top of its roof. */
    private static boolean placeInColumn(ServerLevel level, LevelChunk chunk, BlockPos column) {
        if (!level.getWorldBorder().isWithinBounds(column)) return false;
        BlockState cluster = COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.getDefaultState();
        for (BlockPos support : BlockPos.withinManhattan(column.below(), 0, VERTICAL_RANGE, 0)) {
            if (support.getY() < level.getMinBuildHeight() || support.getY() >= level.getMaxBuildHeight() - 1) {
                continue;
            }
            BlockState floor = chunk.getBlockState(support);
            if (!floor.is(COITags.Blocks.CRYSTAL_CLUSTER_SUBSTRATES) || floor.hasBlockEntity()) continue;
            BlockPos pos = support.above();
            if (!chunk.getBlockState(pos).isAir()
                    || !WorldSpace.toDustChunk(level, pos).equals(chunk.getPos())
                    || !cluster.canSurvive(level, pos)
                    || !level.getEntities(null, new AABB(pos)).isEmpty()) {
                continue;
            }
            return level.setBlock(pos, cluster, Block.UPDATE_ALL);
        }
        return false;
    }
}
