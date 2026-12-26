package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.block.ReactorShaftBlockEntity;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.perf.PerfProbe;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Arrays;
import java.util.HashSet;

/** Let the server tick the rigs and Create propagate speed to meshing cogwheels. */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class ReactorNetworkGameTests {
    private static final int ENGINES = PerfBaselineGameTests.PROFILE ? PerfProbe.STATED_MACHINE_COUNT : 4;
    private enum Phase { FORWARD, REVERSED, INTERRUPTED, RESTORED }

    private ReactorNetworkGameTests() {}

    // The empty 35³ geode template has room for four layers of 5 × 5 independent networks.
    private static BlockPos tank(int index) {
        return new BlockPos(2 + index % 5 * 6, 2 + index / 25 * 6, 2 + index / 5 % 5 * 6);
    }

    @GameTest(template = "test_geode", batch = "reactor_network", timeoutTicks = 450)
    public static void coolingAndReversalStayLocalToEachShaft(GameTestHelper helper) {
        var profile = PerfBaselineGameTests.PROFILE ? new LoadedCoreProfile(helper.getLevel()) : null;
        var gear = AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
        for (int i = 0; i < ENGINES; i++) {
            BlockPos base = tank(i);
            var core = ReactorRig.placeAt(helper, base, true);
            if (profile != null) core = profile.instrument(core, helper.getLevel());
            ReactorRig.charge(core, 1, 3000);
            BlockPos output = base.east(3).south();
            helper.setBlock(output, gear);
            helper.setBlock(output.east(), gear);
        }

        int reverseAt = profile != null ? 310 : 20;
        helper.runAfterDelay(reverseAt, () -> {
            if (profile != null) profile.report(helper);
            verify(helper, Phase.FORWARD);
            for (int i = 0; i < ENGINES; i += 2) {
                PowerCoreBlockEntity core = helper.getBlockEntity(tank(i).east());
                core.reverse();
            }
        });
        helper.runAfterDelay(reverseAt + 20, () -> {
            verify(helper, Phase.REVERSED);
            for (int i = 0; i < ENGINES; i += 10) helper.setBlock(tank(i).below(), Blocks.AIR);
        });
        helper.runAfterDelay(reverseAt + 40, () -> {
            verify(helper, Phase.INTERRUPTED);
            for (int i = 0; i < ENGINES; i += 10) {
                var pos = tank(i).below();
                helper.setBlock(pos, COIBlocks.COOLING_CHAMBER.getDefaultState());
                CoolingChamberBlockEntity cooler = helper.getBlockEntity(pos);
                helper.assertTrue(cooler.feed(Items.BLUE_ICE.getDefaultInstance(), false), "blue ice at " + pos);
            }
        });
        helper.runAfterDelay(reverseAt + 60, () -> {
            verify(helper, Phase.RESTORED);
            helper.succeed();
        });
    }

    private static void verify(GameTestHelper helper, Phase phase) {
        var networks = new HashSet<Long>();
        float rpm = COIConfig.reactorGeneratedRpm();
        float capacity = rpm * (float) COIConfig.reactorStressCapacity();
        for (int i = 0; i < ENGINES; i++) {
            BlockPos base = tank(i);
            BlockPos output = base.east(3);
            String label = phase + " rig " + i + " at " + helper.absolutePos(base);
            PowerCoreBlockEntity core = helper.getBlockEntity(base.east());
            ReactorShaftBlockEntity shaft = helper.getBlockEntity(output);
            KineticBlockEntity gear = helper.getBlockEntity(output.south());
            KineticBlockEntity meshed = helper.getBlockEntity(output.south().east());
            boolean stopped = phase == Phase.INTERRUPTED && i % 10 == 0;
            boolean reversed = phase != Phase.FORWARD && i % 2 == 0;
            float speed = stopped ? 0 : reversed ? -rpm : rpm;
            helper.assertTrue(core.isRunning() && core.isGenerating() != stopped, label + " burn and drive");
            helper.assertTrue((core.snapshot().stability() > 0) != stopped, label + " thermal balance");
            helper.assertTrue(shaft.getSpeed() == speed, label + " shaft");
            helper.assertTrue(gear.getSpeed() == speed, label + " coaxial gear");
            helper.assertTrue(meshed.getSpeed() == -speed, label + " meshed gear");
            if (stopped) continue;
            helper.assertTrue(shaft.hasNetwork() && networks.add(shaft.network), label + " independent network");
            helper.assertValueEqual(gear.network, shaft.network, label + " gear network");
            helper.assertValueEqual(meshed.network, shaft.network, label + " meshed network");
            helper.assertValueEqual(shaft.getOrCreateNetwork().calculateCapacity(), capacity, label + " capacity");
        }
    }

    /**
     * Other GameTest structures can keep ticking. Time only this assembly's own simulation steps.
     * Install the timer before adding fuel. The server still dispatches every block entity tick.
     */
    private static final class LoadedCoreProfile {
        private final long firstTick;
        private final long[] nanos = new long[201];
        private final int[] visits = new int[nanos.length];

        LoadedCoreProfile(ServerLevel world) {
            firstTick = world.getGameTime() + 100;
        }

        PowerCoreBlockEntity instrument(PowerCoreBlockEntity original, ServerLevel world) {
            var timed = new PowerCoreBlockEntity(original.getType(), original.getBlockPos(), original.getBlockState()) {
                @Override
                public void tickReactor(ServerLevel level) {
                    int i = (int) (level.getGameTime() - firstTick);
                    if (i < 0 || i >= nanos.length) {
                        super.tickReactor(level);
                        return;
                    }
                    long start = System.nanoTime();
                    super.tickReactor(level);
                    nanos[i] += System.nanoTime() - start;
                    visits[i]++;
                }
            };
            world.setBlockEntity(timed);
            return timed;
        }

        void report(GameTestHelper helper) {
            for (int i = 0; i < visits.length; i++) {
                helper.assertValueEqual(visits[i], ENGINES, "ticking cores at " + (firstTick + i));
            }
            Arrays.sort(nanos);
            CreateOriginiumIndustry.LOGGER.info("[COI perf] loaded_cores count={} ticks={} median={} p95={}",
                    ENGINES, nanos.length, PerfProbe.formatNanos(nanos[100]), PerfProbe.formatNanos(nanos[190]));
        }
    }
}
