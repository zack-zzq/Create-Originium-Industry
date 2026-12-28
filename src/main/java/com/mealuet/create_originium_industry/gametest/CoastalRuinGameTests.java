package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.AegirAirGrateBlock;
import com.mealuet.create_originium_industry.entity.RuinSentinel;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIStructures;
import com.mealuet.create_originium_industry.worldgen.CoastalRuin;
import com.mealuet.create_originium_industry.worldgen.CoastalRuinPiece;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class CoastalRuinGameTests {
    private CoastalRuinGameTests() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, path);
    }

    @GameTest(template = "empty", batch = "coast_data")
    public static void coastSetsTemplatesAndRotationsSurviveReload(GameTestHelper h) {
        var level = h.getLevel();
        var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        var sets = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        var context = StructurePieceSerializationContext.fromLevel(level);
        var templates = context.structureTemplateManager();
        var origin = new BlockPos(-103, 41, 35);
        for (var site : CoastalRuin.Site.values()) {
            var name = id(site.getSerializedName());
            var group = id(site.submerged() ? "aegir_ruins" : "iberian_ruins");
            var ruin = structures.get(name);
            h.assertTrue(ruin instanceof CoastalRuin, "registered structure " + name);
            var set = sets.get(group);
            h.assertValueEqual(set.structures().size(), 2, "two sites per region");
            var chunk = new ChunkPos(-7, 2);
            h.assertValueEqual(set.placement().getLocatePos(chunk), chunk.getMiddleBlockPosition(0),
                    "charts point to the middle of the target chunk");
            h.assertTrue(set.structures().stream().anyMatch(e -> e.structure().value() == ruin
                    && e.structure().is(TagKey.create(Registries.STRUCTURE, group))), "region and map " + name);
            var template = templates.get(site.template).orElseThrow();
            for (var r : Rotation.values()) {
                var piece = new CoastalRuinPiece(templates, site, origin, r);
                var copy = (CoastalRuinPiece) COIStructures.COASTAL_PIECE.get().load(context, piece.createTag(context));
                h.assertValueEqual(copy.getRotation(), r, "facing " + name);
                h.assertValueEqual(copy.getBoundingBox(), piece.getBoundingBox(), "piece bounds");
                h.assertValueEqual(copy.templatePosition(), piece.templatePosition(), "piece base");
                var bb = copy.getBoundingBox();
                h.assertValueEqual(bb.getCenter().atY(bb.minY() + 2), origin, "rotated deck center");
                h.assertValueEqual(bb.getYSpan(), template.getSize().getY(), "template height");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "coast_data")
    public static void salvageTablesLoadWithoutGrantingFinishedWeapons(GameTestHelper h) {
        var level = h.getLevel();
        var loot = level.getServer().reloadableRegistries();
        h.assertTrue(loot.getLootTable(CoastalRuinPiece.CHART) != LootTable.EMPTY, "chart table");
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        for (var id : List.of(CoastalRuinPiece.LOCKER, CoastalRuinPiece.CACHE)) {
            var table = loot.getLootTable(id);
            for (long seed = 1; seed <= 16; seed++) {
                var stacks = table.getRandomItems(params, seed);
                h.assertFalse(stacks.isEmpty(), "salvage " + id);
                for (var stack : stacks)
                    h.assertFalse(stack.getItemHolder().unwrapKey().orElseThrow().location().getNamespace()
                            .equals(CreateOriginiumIndustry.MODID), "salvage still needs workshop processing");
            }
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "coast_place")
    public static void tideCourtPlacesAcrossChunks(GameTestHelper h) {
        place(h, CoastalRuin.Site.TIDE_COURT, Rotation.CLOCKWISE_90);
    }

    @GameTest(template = "test_geode", batch = "coast_place")
    public static void conduitPlacesAcrossChunks(GameTestHelper h) {
        place(h, CoastalRuin.Site.AQUEDUCT, Rotation.COUNTERCLOCKWISE_90);
    }

    @GameTest(template = "test_geode", batch = "coast_place")
    public static void beaconPlacesAcrossChunks(GameTestHelper h) {
        place(h, CoastalRuin.Site.BEACON, Rotation.CLOCKWISE_180);
    }

    @GameTest(template = "test_geode", batch = "coast_place")
    public static void chapelPlacesAcrossChunks(GameTestHelper h) {
        place(h, CoastalRuin.Site.CHAPEL, Rotation.NONE);
    }

    /** Follow the actual treads. A stone corbel or a chapel pew is also a stair, but is not part of the route. */
    private static void checkTower(GameTestHelper h, BlockPos center, Rotation rotation) {
        var world = h.getLevel();
        var forward = rotation.rotate(Direction.NORTH);
        var left = forward.getCounterClockWise();
        var pos = center.relative(left, 2);
        int steps = 0;
        for (int corner = 0; corner < 5; corner++) {
            for (int i = 0; i < (corner == 0 ? 1 : 3); i++) {
                pos = pos.relative(forward).above();
                var stair = world.getBlockState(pos);
                h.assertTrue(stair.is(Blocks.DARK_OAK_STAIRS) && stair.getValue(StairBlock.HALF) == Half.BOTTOM
                        && stair.getValue(StairBlock.FACING) == forward, "missing tread at " + pos);
                h.assertTrue(world.isEmptyBlock(pos.above()) && world.isEmptyBlock(pos.above(2)),
                        "blocked stair at " + pos);
                steps++;
            }
            pos = pos.relative(forward);
            h.assertTrue(world.getBlockState(pos).is(Blocks.DARK_OAK_PLANKS)
                    && world.isEmptyBlock(pos.above()) && world.isEmptyBlock(pos.above(2)), "landing " + pos);
            forward = forward.getClockWise();
        }
        h.assertValueEqual(steps, 13, "tower stair height");
        h.assertTrue(world.getBlockState(center.above(15).relative(rotation.rotate(Direction.NORTH), 2))
                .is(Blocks.STONE_BUTTON), "surviving lamp switch");
    }

    /** A floor bell can only be rung along its facing axis. Leave a level walk from the center stair
     * to a clear hit on the lower half of the bell, even when the stone apron ends over open water. */
    private static void checkBellPath(GameTestHelper h, BlockPos deck, Rotation rotation, CoastalRuin.Site site) {
        boolean beacon = site == CoastalRuin.Site.BEACON;
        var front = rotation.rotate(Direction.NORTH);
        var side = beacon ? front.getClockWise() : front.getCounterClockWise();
        var start = deck.relative(front, beacon ? 6 : 10);
        var world = h.getLevel();
        for (int i = 0; i <= 8; i++) {
            var floor = start.relative(side, i);
            h.assertTrue(world.getBlockState(floor).isFaceSturdy(world, floor, Direction.UP),
                    "gap on path to bell at " + floor);
            h.assertTrue(world.getBlockState(floor.above()).getCollisionShape(world, floor.above()).isEmpty()
                    && world.getBlockState(floor.above(2)).getCollisionShape(world, floor.above(2)).isEmpty(),
                    "obstructed path at " + floor);
        }
        var standing = start.relative(side, 8);
        int distance = beacon ? 3 : 2;
        var bell = standing.above(2).relative(front.getOpposite(), distance);
        var state = world.getBlockState(bell);
        h.assertTrue(state.is(Blocks.BELL) && state.getValue(BellBlock.ATTACHMENT) == BellAttachType.FLOOR
                && state.getValue(BellBlock.FACING) == front, "bell faces the approach");
        for (int i = 1; i < distance; i++) {
            var obstacle = bell.relative(front, i);
            h.assertTrue(world.getBlockState(obstacle).getCollisionShape(world, obstacle).isEmpty(),
                    "bell face must be reachable at " + obstacle);
        }
    }

    private static void place(GameTestHelper h, CoastalRuin.Site site, Rotation rotation) {
        var level = h.getLevel();
        var center = h.absolutePos(new BlockPos(17, 6, 17));
        var piece = new CoastalRuinPiece(level.getServer().getStructureManager(), site, center, rotation);
        var bb = piece.getBoundingBox();
        var random = RandomSource.create(18602);
        for (int x = bb.minX() >> 4; x <= bb.maxX() >> 4; ++x) {
            for (int z = bb.minZ() >> 4; z <= bb.maxZ() >> 4; ++z) {
                var chunk = new ChunkPos(x, z);
                var box = new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(),
                        chunk.getMaxBlockX(), level.getMaxBuildHeight() - 1, chunk.getMaxBlockZ());
                piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(),
                        random, box, chunk, center);
            }
        }
        if (site == CoastalRuin.Site.BEACON) checkTower(h, center, rotation);
        if (!site.submerged()) checkBellPath(h, center, rotation, site);
        int barrels = 0, charts = 0, vents = 0, bells = 0, lights = 0;
        for (var pos : BlockPos.betweenClosed(bb.minX(), bb.minY(), bb.minZ(), bb.maxX(), bb.maxY(), bb.maxZ())) {
            var state = level.getBlockState(pos);
            if (state.is(Blocks.STRUCTURE_BLOCK)) h.fail("unconsumed template marker");
            if (state.is(Blocks.BARREL)) {
                var barrel = (BarrelBlockEntity) level.getBlockEntity(pos);
                var loot = barrel.getLootTable();
                if (CoastalRuinPiece.CHART.equals(loot)) ++charts;
                else h.assertValueEqual(loot, site.submerged() ? CoastalRuinPiece.LOCKER : CoastalRuinPiece.CACHE, "loot");
                ++barrels;
            }
            if (state.is(COIBlocks.AEGIR_AIR_GRATE.get())) {
                h.assertTrue(AegirAirGrateBlock.aboveGrate(level, pos.above(2)), "clear vent");
                ++vents;
            }
            if (state.is(Blocks.BELL)) ++bells;
            if (state.is(COIBlocks.IBERIAN_SIGNAL_LAMP.get())) ++lights;
        }
        h.assertValueEqual(barrels, 2, "no duplicate loot on chunk edges");
        h.assertValueEqual(charts, site.submerged() ? 0 : 1, "one chart case on shore");
        h.assertTrue(site.submerged() ? vents >= 2 : bells == 1 && lights > 1, "working fixtures");
        var guards = level.getEntitiesOfClass(RuinSentinel.class, AABB.of(bb));
        h.assertValueEqual(guards.size(), site.submerged() ? 2 : 1, "one guardian per spawn marker");
        for (var guard : guards) {
            h.assertTrue(guard.isPersistenceRequired() && guard.hasRestriction(), "local patrol");
            h.assertValueEqual(guard.getSpawnType(), MobSpawnType.STRUCTURE, "spawn reason");
            h.assertValueEqual(level.getFluidState(guard.blockPosition()).is(FluidTags.WATER), site.submerged(), "habitat");
            h.assertTrue(level.noCollision(guard), "free space for guard");
            guard.discard();
        }
        h.succeed();
    }
}
