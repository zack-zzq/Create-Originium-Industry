package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.worldgen.CoastalRuin.Site;
import com.mealuet.create_originium_industry.worldgen.CoastalRuinPiece;
import com.simibubi.create.content.contraptions.ControlledContraptionEntity;
import com.simibubi.create.content.contraptions.bearing.ClockworkBearingBlockEntity;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class CoastalOutpostGameTests {
    private CoastalOutpostGameTests() {}

    private static BlockPos place(GameTestHelper h, Site site, Rotation turn, BlockPos from, BlockPos to) {
        var level = h.getLevel();
        var center = h.absolutePos(new BlockPos(17, 6, 17));
        var piece = new CoastalRuinPiece(level.getServer().getStructureManager(), site, center, turn);
        var clip = BoundingBox.fromCorners(center.offset(from.rotate(turn)), center.offset(to.rotate(turn)));
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(),
                level.random, clip, new ChunkPos(center), center);
        return center;
    }

    private static void crankTwice(GameTestHelper h, BlockPos handle) {
        h.onEachTick(() -> {
            long tick = h.getTick();
            if (tick % 4 == 0 && (tick >= 16 && tick < 48 || tick >= 88 && tick < 120))
                ((HandCrankBlockEntity) h.getLevel().getBlockEntity(handle)).turn(tick >= 88);
        });
    }

    @GameTest(template = "test_geode", batch = "coastal_outposts", timeoutTicks = 180)
    public static void chartHouseTogglesTheBeaconOnEachStroke(GameTestHelper h) {
        var turn = Rotation.CLOCKWISE_90;
        var deck = place(h, Site.BEACON, turn, new BlockPos(5, 0, -2), new BlockPos(7, 4, 2));
        var lamp = deck.offset(new BlockPos(6, 2, 2).rotate(turn));
        var level = h.getLevel();
        crankTwice(h, lamp.east(3));
        h.runAtTickTime(37, () -> {
            var state = level.getBlockState(lamp);
            h.assertTrue(state.is(COIBlocks.IBERIAN_SIGNAL_LAMP.get()) && state.getValue(BlockStateProperties.LIT)
                    && state.getValue(BlockStateProperties.POWERED), "gauge lights the chart house");
        });
        h.runAtTickTime(70, () -> {
            var state = level.getBlockState(lamp);
            h.assertTrue(state.getValue(BlockStateProperties.LIT) && !state.getValue(BlockStateProperties.POWERED),
                    "the lamp remembers the signal");
        });
        h.runAtTickTime(142, () -> {
            h.assertFalse(level.getBlockState(lamp).getValue(BlockStateProperties.LIT), "second stroke extinguishes it");
            h.succeed();
        });
    }

    @GameTest(template = "test_geode", batch = "coastal_outposts", timeoutTicks = 160)
    public static void chapelBelfryCanBeRungAgain(GameTestHelper h) {
        var turn = Rotation.COUNTERCLOCKWISE_90;
        var deck = place(h, Site.CHAPEL, turn, new BlockPos(-9, 0, -8), new BlockPos(-7, 6, -5));
        var bell = deck.offset(new BlockPos(-8, 2, -8).rotate(turn));
        crankTwice(h, bell.east(3));
        for (int t : new int[]{35, 68, 108, 147}) {
            h.runAtTickTime(t, () -> {
                var state = h.getLevel().getBlockState(bell);
                h.assertTrue(state.is(Blocks.BELL), "surviving bell");
                h.assertValueEqual(state.getValue(BlockStateProperties.POWERED), t == 35 || t == 108,
                        "speedometer pulse at " + t);
                if (t == 147) h.succeed();
            });
        }
    }

    @GameTest(template = "test_geode", batch = "coastal_outposts", timeoutTicks = 200)
    public static void conduitImpellerLeavesTheCollarBehind(GameTestHelper h) {
        var deck = place(h, Site.AQUEDUCT, Rotation.CLOCKWISE_180, new BlockPos(-9, 0, -4), new BlockPos(-5, 10, 4));
        var axle = deck.offset(7, 5, 0);
        crankTwice(h, axle.east());
        for (int t : new int[]{36, 106}) h.runAtTickTime(t, () -> {
            var bearing = (MechanicalBearingBlockEntity) h.getLevel().getBlockEntity(axle);
            h.assertTrue(bearing != null && bearing.isRunning() && bearing.getSpeed() != 0, "turn the impeller");
            h.assertValueEqual(bearing.getMovedContraption().getContraption().getBlocks().size(), 17,
                    "only four paddles and the hub");
        });
        h.runAtTickTime(170, () -> {
            h.assertTrue(h.getLevel().getBlockState(axle.west()).is(COIBlocks.AEGIR_CURRENT_INLAY.get()), "hub returned");
            h.succeed();
        });
    }

    @GameTest(template = "test_geode", batch = "coastal_outposts", timeoutTicks = 130)
    public static void tideCourtHasIndependentClockHands(GameTestHelper h) {
        var deck = place(h, Site.TIDE_COURT, Rotation.NONE, new BlockPos(-3, 0, 5), new BlockPos(3, 9, 12));
        var axle = deck.offset(0, 5, 7);
        h.runAtTickTime(85, () -> {
            var clock = (ClockworkBearingBlockEntity) h.getLevel().getBlockEntity(axle);
            h.assertTrue(clock != null && clock.isRunning() && Math.abs(clock.getSpeed()) == 8, "water drive");
            var hands = h.getLevel().getEntitiesOfClass(ControlledContraptionEntity.class, new AABB(axle).inflate(4));
            h.assertValueEqual(hands.size(), 2, "both hands assembled");
            h.assertValueEqual(hands.stream().mapToInt(e -> e.getContraption().getBlocks().size()).sum(), 5,
                    "only the two hands");
            h.succeed();
        });
    }
}
