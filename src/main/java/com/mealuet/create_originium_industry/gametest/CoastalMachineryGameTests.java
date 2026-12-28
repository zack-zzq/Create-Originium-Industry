package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.AegirPressureSwitchBlock;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.worldgen.CoastalRuinPiece;
import com.mealuet.create_originium_industry.worldgen.MaritimeLandmark.Site;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.ControlledContraptionEntity;
import com.simibubi.create.content.contraptions.bearing.ClockworkBearingBlockEntity;
import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.contraptions.pulley.PulleyBlockEntity;
import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class CoastalMachineryGameTests {
    private CoastalMachineryGameTests() {}

    private static int count(GameTestHelper h, Site site, Block block) {
        var manager = h.getLevel().getServer().getStructureManager();
        int n = 0;
        for (int i=0; i<3; i++) for (int j=0; j<3; j++)
            n += manager.get(site.district(i,j)).orElseThrow()
                    .filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), block).size();
        return n;
    }

    @GameTest(template = "empty", batch = "coast_data")
    public static void noGearLostToSceneryOrSpawnClearance(GameTestHelper h) {
        for (Site site : Site.values()) {
            int bearings = switch (site) {
                case TURBINES -> 2;
                case OBSERVATORY, DOCK, CITADEL -> 1;
                default -> 0;
            };
            int hoists = site == Site.VIADUCT || site == Site.HARBOR ? 1 : 0;
            int clocks = site == Site.CATHEDRAL ? 1 : 0;
            int gates = site == Site.CIRCUIT ? 1 : 0;
            h.assertValueEqual(count(h, site, AllBlocks.CLOCKWORK_BEARING.get()), clocks, site + " timepieces");
            h.assertValueEqual(count(h, site, AllBlocks.STICKY_MECHANICAL_PISTON.get()), gates, site + " gates");
            h.assertValueEqual(count(h, site, AllBlocks.WATER_WHEEL.get()), bearings + clocks + 1, site + " drives");
            h.assertValueEqual(count(h, site, AllBlocks.SPEEDOMETER.get()), bearings + clocks + 1, site + " dials");
            h.assertValueEqual(count(h, site, AllBlocks.COGWHEEL.get()), 2, site + " pinions");
            h.assertValueEqual(count(h, site, AllBlocks.LARGE_COGWHEEL.get()), 1, site + " bull gear");
            h.assertValueEqual(count(h, site, AllBlocks.MECHANICAL_BEARING.get()), bearings, site + " rotors");
            h.assertValueEqual(count(h, site, COIBlocks.AEGIR_PRESSURE_SWITCH.get()), bearings, site + " switches");
            h.assertValueEqual(count(h, site, AllBlocks.CLUTCH.get()), bearings, site + " clutches");
            h.assertValueEqual(count(h, site, AllBlocks.HAND_CRANK.get()), hoists + gates, site + " cranks");
            h.assertValueEqual(count(h, site, AllBlocks.ROPE_PULLEY.get()), hoists, site + " hoists");
            h.assertValueEqual(count(h, site, COIBlocks.DUST_METER.get()), site.submerged() ? 0 : 1,
                    site + " dust meter");
        }
        h.succeed();
    }

    private static void place(GameTestHelper h, Site site, int x, int z, BlockPos center, Rotation turn, BoundingBox clip) {
        var level = h.getLevel();
        var piece = new CoastalRuinPiece(level.getServer().getStructureManager(), site.district(x,z), center, turn);
        piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(),
                level.random, clip, new ChunkPos(center), center);
    }

    private static void press(GameTestHelper h, BlockPos p, boolean on) {
        var level = h.getLevel();
        var state = level.getBlockState(p);
        h.assertTrue(state.is(COIBlocks.AEGIR_PRESSURE_SWITCH.get()), "control survives immersion");
        h.assertTrue(state.getFluidState().is(FluidTags.WATER), "flooded housing");
        state.useWithoutItem(level, h.makeMockPlayer(GameType.SURVIVAL),
                new BlockHitResult(Vec3.atCenterOf(p), Direction.UP, p, false));
        var changed = level.getBlockState(p);
        h.assertValueEqual(changed.getValue(AegirPressureSwitchBlock.POWERED), on, "toggle");
        h.assertValueEqual(level.getBestNeighborSignal(p.below()), on ? 15 : 0, "signal to clutch");
    }

    private static void running(GameTestHelper h, BlockPos pos) {
        var bearing = (MechanicalBearingBlockEntity) h.getLevel().getBlockEntity(pos);
        h.assertTrue(bearing != null && bearing.isRunning() && Math.abs(bearing.getSpeed()) == 8,
                "the current turns the bearing");
        h.assertValueEqual(bearing.getMovedContraption().getContraption().getBlocks().size(), 65,
                "only hub and paddles rotate");
    }

    @GameTest(template = "test_geode", batch = "coastal_machines", timeoutTicks = 230)
    public static void submergedRotorBrakesAndReassembles(GameTestHelper h) {
        var level = h.getLevel();
        var deck = h.absolutePos(new BlockPos(17, 2, 17));
        // Water on every side. Use the actual rotated central district and no creative motors.
        for (BlockPos p : BlockPos.betweenClosed(deck.offset(-10,1,-10), deck.offset(10,22,10))) {
            BlockPos d = p.subtract(deck);
            boolean edge = Math.abs(d.getX()) == 10 || Math.abs(d.getZ()) == 10 || d.getY() == 1;
            level.setBlock(p, (edge ? Blocks.GLASS : Blocks.WATER).defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        place(h, Site.TURBINES, 1, 1, deck, Rotation.CLOCKWISE_90,
                BoundingBox.fromCorners(deck.offset(-5,3,-8),deck.offset(4,21,8)));
        BlockPos bearing = deck.offset(1,12,0);
        BlockPos control = deck.above(13);
        h.runAtTickTime(45, () -> {
            running(h, bearing);
            press(h, control, true);
        });
        h.runAtTickTime(145, () -> {
            var stopped = (MechanicalBearingBlockEntity) level.getBlockEntity(bearing);
            h.assertTrue(stopped != null && !stopped.isRunning() && stopped.getSpeed() == 0, "brake");
            press(h, control, false);
        });
        h.runAtTickTime(195, () -> {
            running(h, bearing);
            h.succeed();
        });
    }

    @GameTest(template = "test_geode", batch = "coastal_machines", timeoutTicks = 750)
    public static void theHarborCraneLowersRealCargoAndReturnsItEmpty(GameTestHelper h) {
        crane(h, Rotation.NONE);
    }

    @GameTest(template = "test_geode", batch = "coastal_machines", timeoutTicks = 750)
    public static void harborCraneEast(GameTestHelper h) {
        crane(h, Rotation.CLOCKWISE_90);
    }

    @GameTest(template = "test_geode", batch = "coastal_machines", timeoutTicks = 750)
    public static void harborCraneSouth(GameTestHelper h) {
        crane(h, Rotation.CLOCKWISE_180);
    }

    @GameTest(template = "test_geode", batch = "coastal_machines", timeoutTicks = 750)
    public static void harborCraneWest(GameTestHelper h) {
        crane(h, Rotation.COUNTERCLOCKWISE_90);
    }

    @GameTest(template = "test_geode", batch = "coastal_machines", timeoutTicks = 120)
    public static void roseClockHasSeparateHourAndMinuteHands(GameTestHelper h) {
        var level = h.getLevel();
        var dial = h.absolutePos(new BlockPos(17, 16, 17));
        var clip = BoundingBox.fromCorners(dial.offset(-7,-7,-3), dial.offset(7,7,6));
        place(h, Site.CATHEDRAL, 1, 0, dial.offset(0,-21,-11), Rotation.NONE, clip);
        place(h, Site.CATHEDRAL, 1, 1, dial.offset(0,-21,20), Rotation.NONE, clip);
        h.runAtTickTime(75, () -> {
            var clock = (ClockworkBearingBlockEntity) level.getBlockEntity(dial);
            h.assertTrue(clock != null && clock.isRunning(), "clockwork bearing has power");
            var hands = level.getEntitiesOfClass(ControlledContraptionEntity.class, AABB.of(clip));
            h.assertValueEqual(hands.size(), 2, "two independent hands");
            for (var hand : hands)
                h.assertValueEqual(hand.getContraption().getBlocks().size(), 8, "hub, arm and counterweight");
            h.succeed();
        });
    }

    @GameTest(template = "test_geode", batch = "coastal_machines", timeoutTicks = 300)
    public static void theSluiceSlidesIntoItsPocketAndBack(GameTestHelper h) {
        var level = h.getLevel();
        var origin = h.absolutePos(new BlockPos(17, 3, 17));
        var clip = BoundingBox.fromCorners(origin.offset(-3,0,-4), origin.offset(3,6,11));
        place(h, Site.CIRCUIT, 1, 0, origin, Rotation.CLOCKWISE_90, clip);
        var crank = origin.offset(1,2,6);
        h.onEachTick(() -> {
            long tick = h.getTick();
            if (tick%4 == 0 && (tick >= 20 && tick < 110 || tick >= 145 && tick < 235))
                ((HandCrankBlockEntity) level.getBlockEntity(crank)).turn(tick >= 145);
        });
        h.runAtTickTime(130, () -> {
            for (int z=-1; z<=1; z++) for (int y=1; y<=4; y++) {
                var p = origin.offset(0,y,z);
                h.assertTrue(level.getBlockState(p).getCollisionShape(level,p).isEmpty(), "diver clearance");
                h.assertTrue(AllBlocks.LINEAR_CHASSIS.has(level.getBlockState(p.south(4))), "panel in pocket");
            }
        });
        h.runAtTickTime(255, () -> {
            for (int z=-1; z<=1; z++) for (int y=1; y<=4; y++)
                h.assertTrue(AllBlocks.LINEAR_CHASSIS.has(level.getBlockState(origin.offset(0,y,z))), "panel returned");
            h.succeed();
        });
    }

    private static void crane(GameTestHelper h, Rotation turn) {
        var level = h.getLevel();
        Direction line = turn.rotate(Direction.EAST);
        Direction back = turn.rotate(Direction.SOUTH);
        var center = h.absolutePos(new BlockPos(17, 3, 17));
        var deck = center.relative(line, -10).relative(back, -15);
        // The drive crosses a district boundary. Place the far half before the hand crank.
        var clip = BoundingBox.fromCorners(center.relative(line, -9).relative(back, -1),
                center.relative(line, 10).relative(back).above(23));
        place(h, Site.HARBOR, 1, 0, deck.relative(line, 31), turn, clip);
        place(h, Site.HARBOR, 0, 0, deck, turn, clip);
        var winch = center.relative(line, -6).above(2);
        var top = center.relative(line, 8).above(19);
        var sill = top.below(18);
        var load = (BarrelBlockEntity) level.getBlockEntity(top);
        h.assertTrue(load != null && CoastalRuinPiece.CACHE.equals(load.getLootTable()), "cargo starts sealed");
        h.onEachTick(() -> {
            long tick = h.getTick();
            if (tick%4 == 0 && (tick >= 24 && tick < 340 || tick >= 380 && tick < 700)) {
                ((HandCrankBlockEntity) level.getBlockEntity(winch)).turn(tick >= 380);
            }
        });
        h.runAtTickTime(105, () -> {
            var hoist = (PulleyBlockEntity) level.getBlockEntity(top.above());
            h.assertTrue(hoist != null && hoist.offset > 1 && hoist.getAttachedContraption() != null,
                    "barrel travel " + turn + (hoist == null ? " absent" : " rpm=" + hoist.getSpeed() +
                            " offset=" + hoist.offset + " assembly=" + hoist.getLastAssemblyException()));
        });
        h.runAtTickTime(360, () -> {
            var crate = (BarrelBlockEntity) level.getBlockEntity(sill);
            h.assertTrue(crate != null && !crate.isEmpty(), "supplies intact after landing");
            crate.clearContent();
            h.assertFalse(level.getBlockState(top).is(Blocks.BARREL), "one barrel");
        });
        h.runAtTickTime(720, () -> {
            var crate = (BarrelBlockEntity) level.getBlockEntity(top);
            h.assertTrue(crate != null && crate.isEmpty() && crate.getLootTable() == null, "no duplicate loot");
            h.assertFalse(level.getBlockState(sill).is(Blocks.BARREL), "hoisted clear of landing");
            h.succeed();
        });
    }
}
