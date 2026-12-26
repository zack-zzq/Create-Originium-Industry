package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.CoolingChamberBlock;
import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.block.DustFilterBlockEntity;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.compat.WorldSpace;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.Oridust;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.perf.PerfLoad;
import com.mealuet.create_originium_industry.core.perf.PerfProbe;
import com.mealuet.create_originium_industry.index.COIBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.lang.management.ManagementFactory;
import java.util.Arrays;

/**
 * Issue #24: repeatable timing for the stated 100-machine dust + reactor load.
 * <p>
 * Asserts a generous CI guard (50 ms) so shared runners do not flake on the
 * 2 ms design target. Median nanos are logged for {@code docs/PERF.md}.
 */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class PerfBaselineGameTests {

    private static final boolean PROFILE = Boolean.parseBoolean(System.getenv("COI_PERF_PROFILE"));
    private static final int WARMUP = PROFILE ? 60 : 3;
    private static final int TRIALS = PROFILE ? 101 : 5;

    private PerfBaselineGameTests() {}

    @GameTest(template = "empty", batch = "perf")
    public static void statedLoadMatchesDesignBudget(GameTestHelper helper) {
        helper.assertValueEqual(PerfProbe.STATED_MACHINE_COUNT, 100, "100 machines");
        helper.assertValueEqual(PerfProbe.TARGET_NANOS, 2_000_000L, "2 ms target");
        helper.assertValueEqual(COIConfig.DIFFUSION_INTERVAL.get(), 20, "dust every 20 ticks");
        helper.assertValueEqual(COIConfig.FILTER_ABSORPTION_INTERVAL.get(), 20, "filter every 20 ticks");
        helper.assertValueEqual(COIConfig.dustSyncInterval(), 20, "sync every 20 ticks");
        helper.assertValueEqual(COIConfig.INIT_CHUNK_RADIUS.get(), 8, "active-set radius 8");
        helper.assertValueEqual(PerfLoad.GRID * PerfLoad.GRID, PerfProbe.STATED_MACHINE_COUNT, "10×10 grid");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "perf")
    public static void dustCycleMovesCheckerboardAndStaysUnderGuard(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos center = factoryCenter(helper);
        PerfProbe.resetForTests();
        try {
            PerfLoad.seedMachineDust(level, center);
            ChunkPos high = PerfLoad.machineChunks(center).get(0);
            ChunkPos low = PerfLoad.machineChunks(center).get(1);
            int highBefore = OriginiumDustManager.getDust(level, high);
            int lowBefore = OriginiumDustManager.getDust(level, low);
            ChunkPos nextRow = PerfLoad.machineChunks(center).get(PerfLoad.GRID);
            helper.assertValueEqual(OriginiumDustManager.getDust(level, nextRow), lowBefore, "alternating rows");

            warmupDust(level, center);
            var samples = new Samples();
            int active = 0;
            for (int i = 0; i < TRIALS; i++) {
                PerfLoad.seedMachineDust(level, center);
                PerfProbe.resetForTests();
                samples.start();
                active = Oridust.runActiveSetCycle(level);
                samples.stop(i);
            }
            long median = samples.medianNanos();
            log("dust_cycle", "active=" + active + " " + samples.summary());

            helper.assertTrue(active >= PerfProbe.STATED_MACHINE_COUNT, "active set includes the 100 machine chunks");
            helper.assertTrue(highBefore > lowBefore, "checkerboard seeded");
            helper.assertTrue(
                    OriginiumDustManager.getDust(level, high) < highBefore
                            && OriginiumDustManager.getDust(level, low) > lowBefore,
                    "diffusion transferred on the stated load"
            );
            helper.assertTrue(median < PerfProbe.CI_GUARD_NANOS, "dust cycle under 50 ms CI guard");
            helper.succeed();
        } finally {
            PerfLoad.clearMachineDust(level, center);
        }
    }

    @GameTest(template = "empty", batch = "perf")
    public static void hundredReactorTicksStayUnderGuard(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        PowerCoreBlockEntity core = placeRunningCore(helper);
        PerfProbe.resetForTests();
        warmupReactors(core, level);
        var samples = new Samples();
        for (int i = 0; i < TRIALS; i++) {
            core.configureForGameTest(8, 4000, 0, 0, 0.0);
            PerfProbe.resetForTests();
            samples.start();
            for (int n = 0; n < PerfProbe.STATED_MACHINE_COUNT; n++) {
                core.tickReactor(level);
            }
            samples.stop(i);
        }
        long median = samples.medianNanos();
        log("reactor_x100", samples.summary()
                + " probe=" + PerfProbe.formatNanos(PerfProbe.lastReactorTickNanos())
                + " count=" + PerfProbe.lastReactorTickCount());
        helper.assertTrue(core.isRunning(), "core still running after 100 ticks");
        helper.assertTrue(median < PerfProbe.CI_GUARD_NANOS, "100 reactor ticks under 50 ms CI guard");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "perf")
    public static void hundredFilterWritesStayUnderGuard(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos center = factoryCenter(helper);
        DustFilterBlockEntity filter = placeSpinningFilter(helper, new BlockPos(1, 1, 1));
        BlockPos filterAbs = helper.absolutePos(new BlockPos(1, 1, 1));
        PerfProbe.resetForTests();
        try {
            warmupFilters(level, center, filter, filterAbs);
            var samples = new Samples();
            for (int i = 0; i < TRIALS; i++) {
                PerfLoad.seedMachineDust(level, center);
                OriginiumDustManager.setDust(level, WorldSpace.toDustChunk(level, filterAbs), 2000, DustReason.DEBUG);
                PerfProbe.resetForTests();
                samples.start();
                absorbHundredChunks(level, center);
                filter.absorbAmbient(level, filterAbs, COIConfig.FILTER_ABSORPTION_RATE.get());
                samples.stop(i);
            }
            long median = samples.medianNanos();
            log("filter_x100", samples.summary());
            helper.assertTrue(median < PerfProbe.CI_GUARD_NANOS, "100 filter writes under 50 ms CI guard");
            helper.succeed();
        } finally {
            PerfLoad.clearMachineDust(level, center);
        }
    }

    @GameTest(template = "empty", batch = "perf")
    public static void alignedStatedLoadExtraStaysUnderGuard(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ChunkPos center = factoryCenter(helper);
        PowerCoreBlockEntity core = placeRunningCore(helper);
        DustFilterBlockEntity filter = placeSpinningFilter(helper, new BlockPos(1, 1, 2));
        BlockPos filterAbs = helper.absolutePos(new BlockPos(1, 1, 2));
        PerfProbe.resetForTests();
        try {
            for (int w = 0; w < WARMUP; w++) {
                prepareAligned(level, center, core, filterAbs);
                alignedOnce(level, center, core, filter, filterAbs);
            }
            var samples = new Samples();
            int active = 0;
            for (int i = 0; i < TRIALS; i++) {
                prepareAligned(level, center, core, filterAbs);
                samples.start();
                active = alignedOnce(level, center, core, filter, filterAbs);
                samples.stop(i);
            }
            long median = samples.medianNanos();
            boolean underTarget = median < PerfProbe.TARGET_NANOS;
            log("aligned_extra", "active=" + active
                    + " " + samples.summary()
                    + " target=" + PerfProbe.formatNanos(PerfProbe.TARGET_NANOS)
                    + " under_2ms=" + underTarget
                    + " dust=" + PerfProbe.formatNanos(PerfProbe.lastDustCycleNanos())
                    + " reactor=" + PerfProbe.formatNanos(PerfProbe.lastReactorTickNanos())
                    + " filter=" + PerfProbe.formatNanos(PerfProbe.lastFilterTickNanos())
                    + " sync=" + PerfProbe.formatNanos(PerfProbe.lastSyncNanos()));
            helper.assertTrue(active >= PerfProbe.STATED_MACHINE_COUNT, "aligned load has 100 machine chunks");
            helper.assertTrue(median < PerfProbe.CI_GUARD_NANOS, "aligned extra under 50 ms CI guard");
            helper.succeed();
        } finally {
            PerfLoad.clearMachineDust(level, center);
        }
    }

    private static void prepareAligned(ServerLevel level, ChunkPos center, PowerCoreBlockEntity core, BlockPos filterAbs) {
        core.configureForGameTest(8, 4000, 0, 0, 0.0);
        PerfLoad.seedMachineDust(level, center);
        OriginiumDustManager.setDust(level, WorldSpace.toDustChunk(level, filterAbs), 2000, DustReason.DEBUG);
        PerfProbe.resetForTests();
    }

    private static int alignedOnce(
            ServerLevel level,
            ChunkPos center,
            PowerCoreBlockEntity core,
            DustFilterBlockEntity filter,
            BlockPos filterAbs
    ) {
        int active = Oridust.runActiveSetCycle(level);
        for (int n = 0; n < PerfProbe.STATED_MACHINE_COUNT; n++) {
            core.tickReactor(level);
        }
        absorbHundredChunks(level, center);
        filter.absorbAmbient(level, filterAbs, COIConfig.FILTER_ABSORPTION_RATE.get());
        Oridust.flushClientSync(level);
        return active;
    }

    private static void absorbHundredChunks(ServerLevel level, ChunkPos center) {
        int rate = COIConfig.FILTER_ABSORPTION_RATE.get();
        for (ChunkPos pos : PerfLoad.machineChunks(center)) {
            OriginiumDustManager.addDust(level, pos, -rate, DustReason.FILTER);
        }
    }

    private static void warmupDust(ServerLevel level, ChunkPos center) {
        for (int i = 0; i < WARMUP; i++) {
            PerfLoad.seedMachineDust(level, center);
            Oridust.runActiveSetCycle(level);
        }
    }

    private static void warmupReactors(PowerCoreBlockEntity core, ServerLevel level) {
        core.configureForGameTest(8, 4000, 0, 0, 0.0);
        for (int i = 0; i < WARMUP * PerfProbe.STATED_MACHINE_COUNT; i++) {
            core.tickReactor(level);
        }
    }

    private static void warmupFilters(
            ServerLevel level,
            ChunkPos center,
            DustFilterBlockEntity filter,
            BlockPos filterAbs
    ) {
        for (int i = 0; i < WARMUP; i++) {
            PerfLoad.seedMachineDust(level, center);
            absorbHundredChunks(level, center);
            filter.absorbAmbient(level, filterAbs, COIConfig.FILTER_ABSORPTION_RATE.get());
        }
    }

    private static ChunkPos factoryCenter(GameTestHelper helper) {
        return WorldSpace.toDustChunk(helper.getLevel(), helper.absolutePos(new BlockPos(2, 1, 1)));
    }

    private static PowerCoreBlockEntity placeRunningCore(GameTestHelper helper) {
        BlockPos coreRel = new BlockPos(2, 1, 1);
        helper.setBlock(coreRel, COIBlocks.POWER_CORE.getDefaultState());
        helper.setBlock(new BlockPos(1, 1, 1), COIBlocks.CORE_HOUSING.getDefaultState());
        helper.setBlock(new BlockPos(2, 1, 2), COIBlocks.COOLING_CHAMBER.getDefaultState()
                .setValue(CoolingChamberBlock.FACING, Direction.SOUTH));
        CoolingChamberBlockEntity chamber = helper.getBlockEntity(new BlockPos(2, 1, 2));
        helper.assertTrue(chamber != null, "chamber BE");
        chamber.activateForGameTest();
        PowerCoreBlockEntity core = helper.getBlockEntity(coreRel);
        helper.assertTrue(core != null, "power core BE");
        core.configureForGameTest(8, 4000, 0, 0, 0.0);
        return core;
    }

    private static DustFilterBlockEntity placeSpinningFilter(GameTestHelper helper, BlockPos rel) {
        helper.setBlock(rel, COIBlocks.DUST_FILTER.getDefaultState());
        DustFilterBlockEntity filter = helper.getBlockEntity(rel);
        helper.assertTrue(filter != null, "filter BE");
        filter.activatePurifierForGameTest();
        return filter;
    }

    /** Optional local allocation profiling. Do not include reseeding or log formatting in a sample. */
    private static final class Samples {
        private final long[] times = new long[TRIALS];
        private final com.sun.management.ThreadMXBean counter = allocationCounter();
        private final long[] allocations = counter == null ? null : new long[TRIALS];
        private long startTime;
        private long startBytes;

        private static com.sun.management.ThreadMXBean allocationCounter() {
            if (!PROFILE) return null;
            var bean = ManagementFactory.getPlatformMXBean(com.sun.management.ThreadMXBean.class);
            return bean != null && bean.isThreadAllocatedMemorySupported() && bean.isThreadAllocatedMemoryEnabled()
                    ? bean : null;
        }

        void start() {
            if (counter != null) startBytes = counter.getCurrentThreadAllocatedBytes();
            startTime = System.nanoTime();
        }

        void stop(int i) {
            times[i] = System.nanoTime() - startTime;
            if (counter != null) allocations[i] = counter.getCurrentThreadAllocatedBytes() - startBytes;
        }

        long medianNanos() {
            return median(times);
        }

        String summary() {
            String bytes = allocations == null ? "" : " allocated_bytes=" + median(allocations);
            return "median=" + PerfProbe.formatNanos(medianNanos())
                    + " min=" + PerfProbe.formatNanos(Arrays.stream(times).min().orElseThrow()) + bytes;
        }

        private static long median(long[] samples) {
            long[] copy = samples.clone();
            Arrays.sort(copy);
            return copy[copy.length / 2];
        }
    }

    private static void log(String lane, String detail) {
        CreateOriginiumIndustry.LOGGER.info("[COI perf] {} {}", lane, detail);
    }
}
