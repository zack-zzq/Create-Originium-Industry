package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.AegirAirGrateBlock;
import com.mealuet.create_originium_industry.entity.RuinSentinel;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIStructures;
import com.mealuet.create_originium_industry.worldgen.CoastalRuin;
import com.mealuet.create_originium_industry.worldgen.CoastalRuinPiece;
import com.mealuet.create_originium_industry.worldgen.MaritimeLandmark;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.inventory.LoomMenu;
import net.minecraft.world.item.BannerPatternItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShieldDecorationRecipe;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class CoastalRuinGameTests {
    private CoastalRuinGameTests() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, path);
    }

    @GameTest(template = "empty", batch = "coast_data")
    public static void allCoastalStructuresHaveLocalizedNames(GameTestHelper h) {
        var structures = h.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE);
        var coast = TagKey.create(Registries.STRUCTURE, id("coastal_ruins"));
        var sites = new HashSet<ResourceLocation>();
        for (var site : CoastalRuin.Site.values()) sites.add(id(site.getSerializedName()));
        for (var site : MaritimeLandmark.Site.values()) sites.add(id(site.getSerializedName()));
        for (var site : sites)
            h.assertTrue(structures.getHolderOrThrow(ResourceKey.create(Registries.STRUCTURE, site)).is(coast),
                    "coastal structure tag missing " + site);
        for (String lang : List.of("en_us", "zh_cn")) {
            var text = TestResources.readJson(TestResources.ASSETS + "lang/" + lang + ".json");
            for (var site : sites) {
                var key = site.toLanguageKey("structure");
                h.assertTrue(text.has(key) && !text.get(key).getAsString().isBlank(), lang + " " + key);
            }
        }
        h.succeed();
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

    @GameTest(template = "empty", batch = "coast_data")
    public static void landmarkDistrictsMeetAcrossAllRotationsAndReloads(GameTestHelper h) {
        var level = h.getLevel();
        var zone = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(id("maritime_landmarks"));
        var context = StructurePieceSerializationContext.fromLevel(level);
        var templates = context.structureTemplateManager();
        var origin = new BlockPos(-107, 33, 191);
        h.assertValueEqual(zone.structures().size(), MaritimeLandmark.Site.values().length, "one entry per site");
        for (var site : MaritimeLandmark.Site.values()) {
            var tag = TagKey.create(Registries.STRUCTURE, id(site.submerged() ? "aegir_landmarks" : "iberian_landmarks"));
            var key = id(site.getSerializedName());
            h.assertTrue(zone.structures().stream().anyMatch(e -> e.structure().is(tag)
                    && e.structure().value() instanceof MaritimeLandmark
                    && e.structure().unwrapKey().orElseThrow().location().equals(key)), "locatable " + key);
            for (var r : Rotation.values()) {
                var builder = new StructurePiecesBuilder();
                site.assemble(templates, origin, r, builder);
                var pieces = builder.build();
                h.assertValueEqual(pieces.pieces().size(), 9, "district count");
                var bounds = pieces.calculateBoundingBox();
                h.assertValueEqual(bounds.getXSpan(), 93, "width");
                h.assertValueEqual(bounds.getZSpan(), 93, "length");
                h.assertValueEqual(bounds.getCenter().atY(bounds.minY()+2), origin, "deck alignment");
                var centers = new HashSet<BlockPos>();
                int serial = 0;
                for (var piece : pieces.pieces()) {
                    var copy = (CoastalRuinPiece) COIStructures.COASTAL_PIECE.get().load(context, piece.createTag(context));
                    var bb = copy.getBoundingBox();
                    h.assertValueEqual(copy.getRotation(), r, "rotation");
                    h.assertValueEqual(bb, piece.getBoundingBox(), "saved bounds");
                    h.assertValueEqual(bb.getXSpan(), 31, "width");
                    h.assertValueEqual(bb.getZSpan(), 31, "length");
                    var center = bb.getCenter().atY(bb.minY()+2);
                    h.assertTrue(centers.add(center), "no overlap");
                    var expected = origin.relative(r.rotate(Direction.EAST), (serial / 3 - 1) * 31)
                            .relative(r.rotate(Direction.SOUTH), (serial % 3 - 1) * 31);
                    h.assertValueEqual(center, expected, "original tile order");
                    serial++;
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "coast_data")
    public static void largeSitesRetainOneArchiveAndSeveralEncounters(GameTestHelper h) {
        var level = h.getLevel();
        var manager = level.getServer().getStructureManager();
        var settings = new StructurePlaceSettings();
        var loot = level.getServer().reloadableRegistries();
        h.assertTrue(loot.getLootTable(CoastalRuinPiece.SURVEY) != LootTable.EMPTY, "deep sea chart table");
        for (var site : MaritimeLandmark.Site.values()) {
            Map<String, Integer> counts = new HashMap<>();
            int grates = 0, bells = 0;
            for (int x=0; x<3; x++) for (int z=0; z<3; z++) {
                var id = site.district(x, z);
                var template = manager.get(id).orElseThrow();
                var archive = CoastalRuinPiece.archive(id);
                h.assertValueEqual(archive.location(), id("chests/coast/"+site.getSerializedName()), "shared archive");
                for (var marker : template.filterBlocks(BlockPos.ZERO, settings, Blocks.STRUCTURE_BLOCK))
                    counts.merge(marker.nbt().getString("metadata"), 1, Integer::sum);
                grates += template.filterBlocks(BlockPos.ZERO, settings, COIBlocks.AEGIR_AIR_GRATE.get()).size();
                bells += template.filterBlocks(BlockPos.ZERO, settings, Blocks.BELL).size();
            }
            h.assertValueEqual(counts.getOrDefault("archive", 0), 1, "unique scroll");
            h.assertValueEqual(counts.getOrDefault(site.submerged() ? "skimmer" : "warden", 0), 2, "traditional patrol");
            h.assertValueEqual(counts.getOrDefault(site.submerged() ? "pincer" : "hound", 0), 1, "melee sentry");
            h.assertValueEqual(counts.getOrDefault(site.submerged() ? "medusa" : "lantern", 0), 1, "area control");
            h.assertTrue(counts.getOrDefault(site.submerged() ? "locker" : "cache", 0) >= 1, "supplies");
            h.assertTrue(site.submerged() ? grates >= 3 : bells >= 1 && counts.getOrDefault("survey", 0) == 1,
                    "breathable route or shore survey");
        }
        h.succeed();
    }

    private static ResourceLocation insignia(CoastalRuin.Site site) {
        return id(switch (site) {
            case TIDE_COURT -> "aegir_tide_dial";
            case AQUEDUCT -> "aegir_split_arch";
            case BEACON -> "iberian_last_light";
            case CHAPEL -> "iberian_salt_rose";
        });
    }

    private static Map<ResourceLocation, ResourceLocation> archives() {
        Map<ResourceLocation, ResourceLocation> archives = new HashMap<>();
        for (var site : CoastalRuin.Site.values()) archives.put(site.template, insignia(site));
        for (var site : MaritimeLandmark.Site.values()) {
            archives.put(site.district(1, 1), id(switch (site) {
                case CIRCUIT -> "aegir_oculus";
                case CATHEDRAL -> "iberian_vespers";
                case VIADUCT -> "iberian_high_span";
                case DOCK -> "aegir_sounding_whale";
                case HARBOR -> "iberian_last_sail";
                case TURBINES -> "aegir_impeller";
                case CITADEL -> "iberian_corona";
                case OBSERVATORY -> "aegir_pole_star";
            }));
        }
        return archives;
    }

    @GameTest(template = "empty", batch = "coast_data")
    public static void eachRuinAddsOneReusablePatternToTheUsualSalvage(GameTestHelper h) {
        var level = h.getLevel();
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        for (var site : archives().entrySet()) {
            var key = CoastalRuinPiece.archive(site.getKey());
            var table = level.getServer().reloadableRegistries().getLootTable(key);
            var item = BuiltInRegistries.ITEM.get(site.getValue().withSuffix("_banner_pattern"));
            h.assertTrue(item instanceof BannerPatternItem && item.getDefaultMaxStackSize() == 1, "pattern " + site);
            for (long seed = 1; seed <= 16; seed++) {
                var stacks = table.getRandomItems(params, seed);
                h.assertValueEqual(stacks.stream().filter(stack -> stack.is(item)).mapToInt(ItemStack::getCount).sum(),
                        1, "one scroll " + key);
                h.assertTrue(stacks.stream().anyMatch(stack -> !(stack.getItem() instanceof BannerPatternItem)),
                        "regular salvage " + key);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "coast_data")
    public static void loomKeepsTheScrollAndShieldInheritsTheDyedLayer(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        var recipe = new ShieldDecorationRecipe(CraftingBookCategory.MISC);
        for (var crest : archives().values()) {
            var scroll = BuiltInRegistries.ITEM.get(crest.withSuffix("_banner_pattern"));
            var menu = new LoomMenu(0, player.getInventory());
            menu.getBannerSlot().set(new ItemStack(Items.RED_BANNER));
            menu.getDyeSlot().set(new ItemStack(Items.YELLOW_DYE));
            h.assertFalse(menu.getSelectablePatterns().stream().anyMatch(p -> p.value().assetId().equals(crest)),
                    "requires a recovered scroll");
            menu.getPatternSlot().set(new ItemStack(scroll));
            for (var dye : DyeColor.values()) {
                menu.getBannerSlot().set(new ItemStack(Items.RED_BANNER));
                menu.getDyeSlot().set(new ItemStack(DyeItem.byColor(dye)));
                h.assertValueEqual(menu.getSelectablePatterns().size(), 1, "only the requested crest");
                var flag = menu.getResultSlot().remove(1);
                menu.getResultSlot().onTake(player, flag);
                h.assertTrue(menu.getPatternSlot().getItem().is(scroll), "reuse " + crest);
                h.assertTrue(menu.getDyeSlot().getItem().isEmpty(), "consume dye");
                var layers = flag.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY);
                h.assertValueEqual(layers.layers().size(), 1, "dyed layer");
                var layer = layers.layers().getFirst();
                h.assertValueEqual(layer.pattern().value().assetId(), crest, "loom asset");
                h.assertValueEqual(layer.color(), dye, "loom colour");
                var input = CraftingInput.of(2, 1, List.of(new ItemStack(Items.SHIELD), flag));
                h.assertTrue(recipe.matches(input, h.getLevel()), "survival recipe for " + crest);
                var shield = recipe.assemble(input, h.getLevel().registryAccess());
                h.assertValueEqual(shield.get(DataComponents.BANNER_PATTERNS), layers, "shield layers");
                h.assertValueEqual(shield.get(DataComponents.BASE_COLOR), DyeColor.RED, "shield background");
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "coast_data")
    public static void insigniaSpritesAndDyeNamesAreAvailableInBothLanguages(GameTestHelper h) {
        var patterns = h.getLevel().registryAccess().registryOrThrow(Registries.BANNER_PATTERN);
        for (var id : archives().values()) {
            var crest = patterns.get(id);
            h.assertValueEqual(crest.assetId(), id, "namespaced insignia");
            String item = id.getPath() + "_banner_pattern";
            for (String atlas : List.of("banner", "shield"))
                h.assertValueEqual(TestResources.pngSize(TestResources.ASSETS + "textures/entity/" + atlas + "/"
                        + id.getPath() + ".png"), new TestResources.PngSize(64, 64), "atlas layout");
            h.assertValueEqual(TestResources.pngSize(TestResources.ASSETS + "textures/item/" + item + ".png"),
                    new TestResources.PngSize(16, 16), "scroll icon");
            String model = TestResources.ASSETS + "models/item/" + item + ".json";
            h.assertValueEqual(TestResources.readJson(model).getAsJsonObject("textures").get("layer0").getAsString(),
                    id("item/" + item).toString(), "scroll texture");
            for (String lang : List.of("en_us", "zh_cn")) {
                var text = TestResources.readJson(TestResources.ASSETS + "lang/" + lang + ".json");
                var title = "item." + CreateOriginiumIndustry.MODID + "." + item;
                h.assertTrue(text.has(title) && text.has(title + ".desc"), "scroll name");
                for (var dye : DyeColor.values())
                    h.assertTrue(text.has(crest.translationKey() + "." + dye.getName()), "layer name " + dye);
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

    @GameTest(template = "test_geode", batch = "coast_place")
    public static void chapelWallMountsCanGenerateBeforeTheWall(GameTestHelper h) {
        place(h, CoastalRuin.Site.CHAPEL, Rotation.CLOCKWISE_90, -10, 5);
    }

    @GameTest(template = "test_geode", batch = "coast_place")
    public static void beaconWallMountsCanGenerateBeforeTheWall(GameTestHelper h) {
        place(h, CoastalRuin.Site.BEACON, Rotation.COUNTERCLOCKWISE_90, -6, -5, -2);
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

    private static void place(GameTestHelper h, CoastalRuin.Site site, Rotation rotation, int... cuts) {
        var level = h.getLevel();
        var center = h.absolutePos(new BlockPos(17, 6, 17));
        var piece = new CoastalRuinPiece(level.getServer().getStructureManager(), site, center, rotation);
        var bb = piece.getBoundingBox();
        var random = RandomSource.create(18602);
        if (cuts.length == 0) {
            for (int x = bb.minX() >> 4; x <= bb.maxX() >> 4; ++x) {
                for (int z = bb.minZ() >> 4; z <= bb.maxZ() >> 4; ++z) {
                    var chunk = new ChunkPos(x, z);
                    var box = new BoundingBox(chunk.getMinBlockX(), level.getMinBuildHeight(), chunk.getMinBlockZ(),
                            chunk.getMaxBlockX(), level.getMaxBuildHeight() - 1, chunk.getMaxBlockZ());
                    piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(),
                            random, box, chunk, center);
                }
            }
        } else {
            // Clip immediately behind each row of wall mounts. Placing the front slice first reproduces
            // a missing neighboring chunk regardless of the random world coordinates chosen by GameTest.
            var back = rotation.rotate(Direction.SOUTH);
            var side = rotation.rotate(Direction.EAST);
            int start = -17;
            for (int i = 0; i <= cuts.length; i++) {
                int end = i < cuts.length ? cuts[i] : 17;
                var a = center.relative(back, start).relative(side, -17).atY(level.getMinBuildHeight());
                var b = center.relative(back, end).relative(side, 17).atY(level.getMaxBuildHeight() - 1);
                piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(),
                        random, BoundingBox.fromCorners(a, b), new ChunkPos(a), center);
                start = end + 1;
            }
        }
        if (site == CoastalRuin.Site.BEACON) checkTower(h, center, rotation);
        if (!site.submerged()) checkBellPath(h, center, rotation, site);
        int barrels = 0, charts = 0, archives = 0, banners = 0, switches = 0, vents = 0, bells = 0, lights = 0;
        for (var pos : BlockPos.betweenClosed(bb.minX(), bb.minY(), bb.minZ(), bb.maxX(), bb.maxY(), bb.maxZ())) {
            var state = level.getBlockState(pos);
            if (state.is(Blocks.STRUCTURE_BLOCK)) h.fail("unconsumed template marker");
            if (state.is(Blocks.BARREL)) {
                var barrel = (BarrelBlockEntity) level.getBlockEntity(pos);
                var loot = barrel.getLootTable();
                if (CoastalRuinPiece.CHART.equals(loot)) ++charts;
                else if (CoastalRuinPiece.archive(site.template).equals(loot)) ++archives;
                else h.assertTrue(site.submerged() && CoastalRuinPiece.LOCKER.equals(loot), "ordinary locker");
                ++barrels;
            }
            if (state.is(COIBlocks.AEGIR_AIR_GRATE.get())) {
                h.assertTrue(AegirAirGrateBlock.aboveGrate(level, pos.above(2)), "clear vent");
                ++vents;
            }
            if (state.is(Blocks.RED_WALL_BANNER) || state.is(Blocks.STONE_BUTTON)) {
                h.assertValueEqual(state.getValue(HorizontalDirectionalBlock.FACING),
                        rotation.rotate(Direction.NORTH), "wall mount faces the sea");
                h.assertTrue(state.canSurvive(level, pos), "wall mounting");
            }
            if (state.is(Blocks.RED_WALL_BANNER)) {
                var banner = (BannerBlockEntity) level.getBlockEntity(pos);
                var layers = banner.getPatterns().layers();
                h.assertValueEqual(layers.size(), 1, "one woven layer");
                h.assertValueEqual(layers.getFirst().pattern().value().assetId(), insignia(site), "local crest");
                h.assertValueEqual(layers.getFirst().color(),
                        site == CoastalRuin.Site.CHAPEL ? DyeColor.WHITE : DyeColor.YELLOW, "crest color");
                ++banners;
            }
            if (state.is(Blocks.STONE_BUTTON)) {
                var support = pos.relative(rotation.rotate(Direction.SOUTH));
                h.assertTrue(level.getBlockState(support).is(COIBlocks.IBERIAN_SIGNAL_LAMP.get()), "lamp switch");
                ++switches;
            }
            if (state.is(Blocks.BELL)) ++bells;
            if (state.is(COIBlocks.IBERIAN_SIGNAL_LAMP.get())) ++lights;
        }
        h.assertValueEqual(archives, 1, "one scroll per site");
        h.assertValueEqual(banners, site.submerged() ? 0 : 2, "shore pennants");
        h.assertValueEqual(switches, site.submerged() ? 0 : 2, "lamp switches");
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
