package com.mealuet.create_originium_industry.core.oridust.internal;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.OriDustSavedData;
import com.mealuet.create_originium_industry.core.perf.PerfProbe;
import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntMaps;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Handles periodic dust diffusion and natural decay for the <em>active set</em>.
 * <p>
 * SavedData can hold dust for unloaded / far-away logical chunks. Walking every
 * key every tick would be unbounded, so this engine only considers the active
 * set built by {@link DustCacheManager}:
 * <ul>
 *   <li>logical chunks within {@link COIConfig#INIT_CHUNK_RADIUS} of a player</li>
 *   <li>recently written keys plus their 4-neighbors</li>
 * </ul>
 * Diffusion only runs between neighbors that are both in that set.
 * <p>
 * Decay uses the same active set. Far pollution is left frozen until a player
 * comes near or the chunk is written again (machines, filters, death burst).
 *
 * <h3>Diffusion algorithm:</h3>
 * <ol>
 *   <li>For each active chunk with dust &gt; 0, calculate pressure difference
 *       with each active neighbor</li>
 *   <li>Transfer a fraction of the difference (controlled by {@code diffusionRate})</li>
 *   <li>Apply a diffusion decay factor: neighbor receives
 *       {@code 1 - diffusionLossFactor} of what the source loses</li>
 *   <li>After diffusion, apply natural decay to active chunks with dust &gt; 0</li>
 * </ol>
 */
public final class DustDiffusionEngine {
    private static final Direction[] SIDES = Direction.Plane.HORIZONTAL.stream().toArray(Direction[]::new);

    private DustDiffusionEngine() {}

    @SubscribeEvent
    public static void onWorldTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) return;
        if (serverLevel.dimension() != Level.OVERWORLD) return;
        if (!COIConfig.ENABLE_DUST_DIFFUSION.get()) return;
        if (serverLevel.getGameTime() % COIConfig.DIFFUSION_INTERVAL.get() != 0) return;

        runActiveSetCycle(serverLevel);
    }

    /**
     * One diffusion + decay pass over the current active set. Used by the
     * world tick, GameTests, and {@code /coi_debug perf}.
     *
     * @return active-set size after the snapshot
     */
    public static int runActiveSetCycle(ServerLevel level) {
        long start = System.nanoTime();
        OriDustSavedData data = OriDustSavedData.get(level);
        Long2IntMap snapshot = DustCacheManager.snapshotActive(level, data);
        if (!snapshot.isEmpty()) {
            Long2IntMap deltas = transfers(snapshot, COIConfig.isDedicated(level.getServer()));
            applyAndDecay(data, snapshot, deltas);
        }
        PerfProbe.recordDustCycle(snapshot.size(), System.nanoTime() - start);
        return snapshot.size();
    }

    /** All pressures are measured before the first transfer. Newly received dust cannot move again this cycle. */
    private static Long2IntMap transfers(Long2IntMap snapshot, boolean dedicated) {
        double rate = COIConfig.effectiveDiffusionRate(dedicated);
        double receiveFactor = 1.0 - COIConfig.DIFFUSION_LOSS_FACTOR.get();
        int minDifference = COIConfig.DIFFUSION_MIN_DIFFERENCE.get();
        int divisor = COIConfig.DIFFUSION_TRANSFER_DIVISOR.get();
        var deltas = new Long2IntOpenHashMap(DustCacheManager.recentWriteCount());
        var entries = Long2IntMaps.fastIterator(snapshot);
        while (entries.hasNext()) {
            var entry = entries.next();
            int dust = entry.getIntValue();
            int budget = dust / SIDES.length;
            if (budget == 0 || dust < minDifference) continue;

            long source = entry.getLongKey();
            int x = ChunkPos.getX(source);
            int z = ChunkPos.getZ(source);
            int sent = 0;
            for (Direction side : SIDES) {
                long neighbor = ChunkPos.asLong(x + side.getStepX(), z + side.getStepZ());
                int other = snapshot.get(neighbor);
                if (other < 0 || dust - other < minDifference) continue;

                int transfer = Math.min(budget, (int) ((dust - other) * rate / divisor));
                if (transfer <= 0) continue;
                sent += transfer;
                // Rounding may preserve one unit only when at least one actually left the source.
                deltas.addTo(neighbor, Math.max(1, (int) (transfer * receiveFactor)));
            }
            if (sent > 0) deltas.addTo(source, -sent);
        }
        if (COIConfig.ENABLE_DEBUG_LOGGING.get() && !deltas.isEmpty()) {
            CreateOriginiumIndustry.LOGGER.debug("[OriDust] Diffusion tick: {} chunks affected", deltas.size());
        }
        return deltas;
    }

    /** Clamp the post-transfer level before decay and publish only the final value. */
    private static void applyAndDecay(OriDustSavedData data, Long2IntMap snapshot, Long2IntMap deltas) {
        int decay = COIConfig.DUST_DECAY_RATE.get();
        if (decay == 0 && deltas.isEmpty()) return;
        int maxDust = COIConfig.MAX_DUST_LEVEL.get();
        var entries = Long2IntMaps.fastIterator(snapshot);
        while (entries.hasNext()) {
            var entry = entries.next();
            long key = entry.getLongKey();
            int before = entry.getIntValue();
            long afterTransfer = (long) before + deltas.get(key);
            // A reduced config limit does not itself rewrite an untouched saved value.
            if (afterTransfer > maxDust && deltas.containsKey(key)) afterTransfer = maxDust;
            long afterDecay = Math.max(0, afterTransfer - decay);
            if (before != afterDecay) {
                DustCacheManager.applySimulated(data, key, afterDecay);
            }
        }
    }
}
