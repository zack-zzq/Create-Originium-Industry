package com.mealuet.create_originium_industry.core.oridust.internal;

import com.mealuet.create_originium_industry.block.BuddingOriginiumBlock;
import com.mealuet.create_originium_industry.block.CrystalBedBlock;
import com.mealuet.create_originium_industry.compat.WorldSpace;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COITags;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.ControlledContraptionEntity;
import com.simibubi.create.content.contraptions.bearing.BearingContraption;
import it.unimi.dsi.fastutil.HashCommon;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import javax.annotation.Nullable;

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

    /**
     * One roll per distinct hot chunk in the 3×3 windows, even in a crowded factory.
     * Returns the number of changed sites, including turf and immature buds.
     */
    public static int growNearPlayers(ServerLevel level, Iterable<? extends Player> players,
                                      long gameTime, RandomSource random) {
        if (gameTime % COIConfig.CLUSTER_GROWTH_INTERVAL.get() != 0 || !enabledIn(level)) {
            return 0;
        }
        double chance = COIConfig.CLUSTER_GROWTH_CHANCE.get();
        int threshold = minimumDust();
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
                    if (advanceColumn(level, loaded, column)) grown++;
                }
            }
        }
        return grown;
    }

    public static int minimumDust() {
        int configured = COIConfig.CLUSTER_MIN_DUST.get();
        int threshold = configured == 0 ? COIConfig.DUST_LEVEL_HIGH.get() : configured;
        return Math.max(COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get(), threshold);
    }

    public static boolean enabledIn(ServerLevel level) {
        if (!COIConfig.ENABLE_CRYSTAL_CLUSTERS.get() || COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get() <= 0
                || COIConfig.CLUSTER_GROWTH_CHANCE.get() <= 0) return false;
        ResourceLocation dimension = level.dimension().location();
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

    /** A supplied bed grows every interval. If it runs dry, fall back to the existing dust roll. */
    public static boolean growOnBed(ServerLevel level, BlockPos bed, RandomSource random) {
        if (!level.hasChunkAt(bed) || !level.getWorldBorder().isWithinBounds(bed)
                || level.isOutsideBuildHeight(bed.above()) || !COIBlocks.CRYSTAL_BED.has(level.getBlockState(bed))
                || !enabledIn(level)) return false;
        ChunkPos chunk = WorldSpace.toDustChunk(level, bed);
        var tank = CrystalBedBlock.catalystTank(level, bed);
        if (tank != null && tank.getFluidAmount() >= COIConfig.CRYSTAL_BED_CATALYST_MB.get())
            return advanceSite(level, chunk, bed, COIBlocks.CRYSTAL_BED.getDefaultState(), tank);
        return random.nextDouble() < COIConfig.CLUSTER_GROWTH_CHANCE.get()
                && OriginiumDustManager.getDust(level, chunk) >= minimumDust()
                && advanceSite(level, chunk, bed, COIBlocks.CRYSTAL_BED.getDefaultState(), null);
    }

    /** Search nearest first so a cave floor takes priority over the top of its roof. */
    private static boolean advanceColumn(ServerLevel level, LevelChunk chunk, BlockPos column) {
        if (!level.getWorldBorder().isWithinBounds(column)) return false;
        for (BlockPos support : BlockPos.withinManhattan(column.below(), 0, VERTICAL_RANGE, 0)) {
            if (support.getY() < level.getMinBuildHeight() || support.getY() >= level.getMaxBuildHeight() - 1) {
                continue;
            }
            BlockState floor = chunk.getBlockState(support);
            // Placed beds have their own clock, even if a pack tags them as natural substrates.
            if (COIBlocks.CRYSTAL_BED.has(floor) || floor.hasBlockEntity()
                    || !floor.is(COITags.Blocks.CRYSTAL_CLUSTER_SUBSTRATES)) continue;
            if (advanceSite(level, chunk.getPos(), support, floor, null)) return true;
        }
        return false;
    }

    private static boolean advanceSite(ServerLevel level, ChunkPos chunk, BlockPos support, BlockState floor,
                                       @Nullable FluidTank catalyst) {
        BlockPos pos = support.above();
        BlockState current = level.getBlockState(pos);
        if (!current.getFluidState().isEmpty() || current.hasBlockEntity()) return false;

        boolean bed = COIBlocks.CRYSTAL_BED.has(floor);
        boolean staged = bed || COIBlocks.CONTAMINATED_GRASS.has(floor);
        if (!staged && !current.isAir()) return false;
        BlockState next = staged ? BuddingOriginiumBlock.nextStage(current, Direction.UP)
                : COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.getDefaultState();
        if (next == null || !next.canSurvive(level, pos) || !WorldSpace.toDustChunk(level, pos).equals(chunk)
                || !level.getEntities((Entity) null, new AABB(pos),
                        e -> !e.isSpectator() && !(bed && isRotaryHarvester(e))).isEmpty()) return false;

        if (floor.is(Blocks.GRASS_BLOCK)) {
            return WorldSpace.toDustChunk(level, support).equals(chunk)
                    && level.setBlock(support, COIBlocks.CONTAMINATED_GRASS.getDefaultState(), Block.UPDATE_ALL);
        }
        if (catalyst != null && COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.has(next)) {
            // Reserve the entire dose before notifying neighbours. Two beds may share the last dose.
            int cost = COIConfig.CRYSTAL_BED_CATALYST_MB.get();
            var dose = catalyst.drain(cost, FluidAction.EXECUTE);
            if (dose.getAmount() == cost && level.setBlock(pos, next, Block.UPDATE_ALL)) return true;
            catalyst.fill(dose, FluidAction.EXECUTE);
            return false;
        }
        if (!level.setBlock(pos, next, Block.UPDATE_ALL)) return false;
        if (COIBlocks.ORIGINIUM_CRYSTAL_CLUSTER.has(next)) {
            OriginiumDustManager.addDust(level, chunk, -COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get(),
                    DustReason.CRYSTALLIZATION);
        }
        return true;
    }

    // A rotating bearing's bounding box covers the entire swept disk, even between passes.
    private static boolean isRotaryHarvester(Entity entity) {
        if (!(entity instanceof ControlledContraptionEntity rotor)
                || !(rotor.getContraption() instanceof BearingContraption farm)) return false;
        for (var actor : farm.getActors()) {
            if (AllBlocks.MECHANICAL_HARVESTER.has(actor.getLeft().state())) return true;
        }
        return false;
    }
}
