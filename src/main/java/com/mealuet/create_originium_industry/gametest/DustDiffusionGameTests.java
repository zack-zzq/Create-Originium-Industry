package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.OriDustSavedData;
import com.mealuet.create_originium_industry.core.oridust.Oridust;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.oridust.internal.DustSyncTracker;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.Random;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class DustDiffusionGameTests {
    private DustDiffusionGameTests() {}

    @GameTest(template = "empty", batch = "diffusion")
    public static void largeAdditionsSaturateBeforeNarrowingToInt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos pos = new ChunkPos(920084, -809105);
        int limit = COIConfig.MAX_DUST_LEVEL.get();
        try {
            OriginiumDustManager.setDust(level, pos, 1, DustReason.DEBUG);
            OriginiumDustManager.addDust(level, pos, Integer.MAX_VALUE, DustReason.DEBUG);
            helper.assertValueEqual(OriginiumDustManager.getDust(level, pos), limit, "large emission");
            OriginiumDustManager.addDust(level, pos, Integer.MIN_VALUE, DustReason.DEBUG);
            helper.assertValueEqual(OriginiumDustManager.getDust(level, pos), 0, "large removal");
            var store = new OriDustSavedData();
            store.set(pos, 2);
            store.mergeLegacyAttachment(pos, Integer.MAX_VALUE);
            helper.assertValueEqual(store.get(pos), limit, "large legacy merge");
            helper.succeed();
        } finally {
            clear(level, pos);
        }
    }

    @GameTest(template = "empty", batch = "diffusion")
    public static void extremeRatesRespectSourceBudgetAndDestinationCap(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos source = new ChunkPos(-772310, 924117);
        var rate = COIConfig.DIFFUSION_RATE.get();
        var threshold = COIConfig.DIFFUSION_MIN_DIFFERENCE.get();
        var divisor = COIConfig.DIFFUSION_TRANSFER_DIVISOR.get();
        var decay = COIConfig.DUST_DECAY_RATE.get();
        try {
            COIConfig.DIFFUSION_RATE.set(10.0);
            COIConfig.DIFFUSION_MIN_DIFFERENCE.set(1);
            COIConfig.DIFFUSION_TRANSFER_DIVISOR.set(8);
            COIConfig.DUST_DECAY_RATE.set(0);
            OriginiumDustManager.setDust(level, source, 3, DustReason.DEBUG);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                OriginiumDustManager.applySimulated(level, offset(source, side), 0);
            }
            Oridust.runActiveSetCycle(level);
            helper.assertValueEqual(OriginiumDustManager.getDust(level, source), 3, "cannot split 3 dust four ways");
            for (Direction side : Direction.Plane.HORIZONTAL) {
                helper.assertValueEqual(OriginiumDustManager.getDust(level, offset(source, side)), 0,
                        "zero transfer must not create dust " + side);
            }
            COIConfig.DUST_DECAY_RATE.set(2);
            OriginiumDustManager.setDust(level, source, 9000, DustReason.DEBUG);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                OriginiumDustManager.applySimulated(level, offset(source, side), 10000);
            }
            Oridust.runActiveSetCycle(level);
            helper.assertValueEqual(OriginiumDustManager.getDust(level, source), 9998, "cap before decay");
            for (Direction side : Direction.Plane.HORIZONTAL) {
                helper.assertValueEqual(OriginiumDustManager.getDust(level, offset(source, side)), 8748,
                        "simultaneous pressure and decay " + side);
            }
            helper.succeed();
        } finally {
            COIConfig.DIFFUSION_RATE.set(rate);
            COIConfig.DIFFUSION_MIN_DIFFERENCE.set(threshold);
            COIConfig.DIFFUSION_TRANSFER_DIVISOR.set(divisor);
            COIConfig.DUST_DECAY_RATE.set(decay);
            clear(level, source);
            for (Direction side : Direction.Plane.HORIZONTAL) clear(level, offset(source, side));
        }
    }

    @GameTest(template = "empty", batch = "diffusion")
    public static void pressuresUseOldValuesAcrossSignedChunkBoundaries(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Cross x=0 far from the test structures. Include a clean, one-chunk border.
        var initial = new HashMap<ChunkPos, Integer>();
        var random = new Random(0xC01D057);
        try {
            for (int x = -4; x <= 4; x++) {
                for (int z = -3; z <= 3; z++) {
                    var pos = new ChunkPos(x, -810000 + z);
                    int dust = random.nextInt(10001);
                    initial.put(pos, dust);
                    OriginiumDustManager.setDust(level, pos, dust, DustReason.DEBUG);
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        initial.putIfAbsent(offset(pos, side), 0);
                    }
                }
            }
            Oridust.runActiveSetCycle(level);
            // Independent per-destination reference for the default rate, threshold, loss and decay.
            for (var entry : initial.entrySet()) {
                ChunkPos pos = entry.getKey();
                int before = entry.getValue();
                int expected = before;
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    int difference = initial.getOrDefault(offset(pos, side), before) - before;
                    int transfer = Math.abs(difference) / 128;
                    if (transfer > 0) {
                        expected += difference > 0 ? Math.max(1, (int) (transfer * 0.8)) : -transfer;
                    }
                }
                expected = Math.max(0, Math.min(10000, expected) - 1);
                helper.assertValueEqual(OriginiumDustManager.getDust(level, pos), expected, "pressure at " + pos);
            }
            helper.succeed();
        } finally {
            for (ChunkPos pos : initial.keySet()) clear(level, pos);
        }
    }

    @GameTest(template = "empty", batch = "diffusion")
    public static void spreadDoesNotKeepDistantChunksActive(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos source = new ChunkPos(-940001, -1);
        ChunkPos neighbor = offset(source, Direction.SOUTH);
        ChunkPos distant = offset(neighbor, Direction.SOUTH);
        try {
            OriginiumDustManager.setDust(level, source, 4096, DustReason.DEBUG);
            OriginiumDustManager.applySimulated(level, distant, 5000);
            helper.assertFalse(DustSyncTracker.isDustDirty(neighbor.toLong()), "unused neighbor");
            Oridust.runActiveSetCycle(level);
            helper.assertValueEqual(OriginiumDustManager.getDust(level, source), 4096 - 4 * 32 - 1, "four transfers");
            helper.assertValueEqual(OriginiumDustManager.getDust(level, neighbor), 24, "25 received before decay");
            helper.assertTrue(DustSyncTracker.isDustDirty(neighbor.toLong()), "new dust requires sync");
            helper.assertValueEqual(OriginiumDustManager.getDust(level, distant), 5000, "outside first ring");
            helper.assertFalse(OriginiumDustManager.isTracked(distant), "unwritten remote chunk is inactive");
            Oridust.unmarkWritten(source);
            Oridust.runActiveSetCycle(level);
            helper.assertFalse(OriginiumDustManager.isTracked(neighbor), "simulation did not renew the window");
            helper.assertValueEqual(OriginiumDustManager.getDust(level, neighbor), 24, "inactive values freeze");
            helper.assertTrue(level.getChunkSource().getChunkNow(neighbor.x, neighbor.z) == null, "never loaded");
            helper.succeed();
        } finally {
            clear(level, source);
            clear(level, distant);
            for (Direction side : Direction.Plane.HORIZONTAL) clear(level, offset(source, side));
        }
    }

    private static void clear(ServerLevel level, ChunkPos pos) {
        Oridust.unmarkWritten(pos);
        OriginiumDustManager.applySimulated(level, pos, 0);
    }

    private static ChunkPos offset(ChunkPos pos, Direction side) {
        return new ChunkPos(pos.x + side.getStepX(), pos.z + side.getStepZ());
    }
}
