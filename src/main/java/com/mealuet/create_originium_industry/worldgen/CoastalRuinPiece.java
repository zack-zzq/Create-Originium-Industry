package com.mealuet.create_originium_industry.worldgen;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.entity.RuinSentinel;
import com.mealuet.create_originium_industry.index.COIEntityTypes;
import com.mealuet.create_originium_industry.index.COIStructures;
import com.simibubi.create.AllBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.event.EventHooks;

import java.util.List;

/** All sites share a deck two blocks above the bottom of the template. */
public final class CoastalRuinPiece extends TemplateStructurePiece {
    private static final BlockIgnoreProcessor SKIP_MARKERS_AND_MOUNTS = new BlockIgnoreProcessor(
            List.of(Blocks.STRUCTURE_BLOCK, Blocks.RED_WALL_BANNER, Blocks.STONE_BUTTON));

    public static final ResourceKey<LootTable> LOCKER = loot("aegir_service_locker");
    public static final ResourceKey<LootTable> CHART = loot("iberian_chart_case");
    public static final ResourceKey<LootTable> SURVEY = loot("iberian_deep_sea_survey");
    public static final ResourceKey<LootTable> CACHE = loot("iberian_watch_cache");

    public static ResourceKey<LootTable> archive(ResourceLocation template) {
        // All nine districts use the same site archive, including after loading a saved piece.
        String path = template.getPath();
        int end = path.lastIndexOf('/');
        if (path.startsWith("coast/") && end > "coast/".length())
            template = template.withPath(path.substring(0, end));
        return ResourceKey.create(Registries.LOOT_TABLE, template.withPrefix("chests/"));
    }

    private static ResourceKey<LootTable> loot(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "chests/" + name));
    }

    public CoastalRuinPiece(StructureTemplateManager manager, CoastalRuin.Site site, BlockPos center, Rotation rotation) {
        this(manager, site.template, center, rotation);
    }

    public CoastalRuinPiece(StructureTemplateManager manager, ResourceLocation id, BlockPos center, Rotation rotation) {
        super(COIStructures.COASTAL_PIECE.get(), 0, manager, id, id.toString(),
                settings(rotation), origin(manager, id, center, rotation));
    }

    public CoastalRuinPiece(StructureTemplateManager manager, CompoundTag tag) {
        super(COIStructures.COASTAL_PIECE.get(), tag, manager, id -> settings(Rotation.valueOf(tag.getString("Facing"))));
    }

    private static BlockPos origin(StructureTemplateManager manager, ResourceLocation template,
                                   BlockPos center, Rotation rotation) {
        var size = manager.getOrCreate(template).getSize();
        BlockPos offset = new BlockPos(size.getX() / 2, 2, size.getZ() / 2);
        return center.subtract(StructureTemplate.transform(offset, Mirror.NONE, rotation, BlockPos.ZERO));
    }

    private static StructurePlaceSettings settings(Rotation rotation) {
        return new StructurePlaceSettings().setRotation(rotation).setIgnoreEntities(true)
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING)
                .addProcessor(SKIP_MARKERS_AND_MOUNTS);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        super.addAdditionalSaveData(context, tag);
        tag.putString("Facing", getRotation().name());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos reference) {
        // Neighboring chunks can share this piece. Never put a mutable clipping box on the shared settings.
        var settings = placeSettings.copy().setBoundingBox(box);
        if (!template.placeInWorld(level, templatePosition, reference, settings, random, Block.UPDATE_CLIENTS)) return;
        for (var marker : template.filterBlocks(templatePosition, settings, Blocks.STRUCTURE_BLOCK)) {
            if (marker.nbt() != null && "DATA".equals(marker.nbt().getString("mode")))
                handleDataMarker(marker.nbt().getString("metadata"), marker.pos(), level, random, box);
        }
        placeWallMounts(level, settings, Blocks.RED_WALL_BANNER);
        placeWallMounts(level, settings, Blocks.STONE_BUTTON);
    }

    /**
     * A wall mount can be in the chunk that generates before its backing. The template edge pass
     * would remove it against temporary air. Keep normal connections for stairs and fences, then
     * place only these fixtures with their known facing, clipped to the current chunk.
     */
    private void placeWallMounts(WorldGenLevel level, StructurePlaceSettings settings, Block block) {
        for (var fixture : template.filterBlocks(templatePosition, settings, block)) {
            var pos = fixture.pos();
            level.setBlock(pos, fixture.state(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            if (fixture.nbt() != null && level.getBlockEntity(pos) instanceof BannerBlockEntity banner) {
                banner.loadWithComponents(fixture.nbt().copy(), level.registryAccess());
                banner.setChanged();
            }
        }
    }

    private void shoreUp(ServerLevelAccessor level, BlockPos pos, BlockState foundation, int limit) {
        var cursor = pos.mutable();
        for (int depth = 0; depth < limit && cursor.getY() >= level.getMinBuildHeight(); depth++) {
            var ground = level.getBlockState(cursor);
            if (!ground.canBeReplaced() && !isReplaceableByStructures(ground)
                    && !ground.is(Blocks.KELP) && !ground.is(Blocks.KELP_PLANT)) break;
            level.setBlock(cursor, foundation, Block.UPDATE_CLIENTS);
            cursor.move(Direction.DOWN);
        }
    }

    @Override
    protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level,
                                    RandomSource random, BoundingBox box) {
        if (!box.isInside(pos)) return;
        switch (name) {
            case "foot", "pier" -> {
                BlockState above = level.getBlockState(pos.above());
                shoreUp(level, pos, above.getBlock() instanceof StairBlock
                        ? Blocks.STONE_BRICKS.defaultBlockState() : above, name.equals("pier") ? 56 : 10);
            }
            case "step_2", "step_3", "step_4", "step_5", "step_6" -> {
                int descent = Integer.parseInt(name.substring("step_".length())) - 2;
                BlockPos tread = pos.below(descent);
                if (tread.getY() < level.getSeaLevel() - 1 || !box.isInside(tread)) return;
                var floor = level.getBlockState(tread);
                if (!floor.canBeReplaced() && !isReplaceableByStructures(floor)) return;
                var step = Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                        .setValue(StairBlock.FACING, getRotation().rotate(Direction.SOUTH))
                        .setValue(StairBlock.WATERLOGGED, floor.getFluidState().is(FluidTags.WATER));
                level.setBlock(tread, step, Block.UPDATE_CLIENTS);
                shoreUp(level, tread.below(), Blocks.STONE_BRICKS.defaultBlockState(), 10);
            }
            case "hoist_gear" -> {
                // A rope pulley lowers on positive RPM on either axis. A hand crank changes
                // sign when its facing is reversed. Calibrate once, using ordinary blocks.
                Direction input = getRotation().rotate(Direction.WEST);
                boolean invert = input.getAxisDirection() == Direction.AxisDirection.NEGATIVE;
                if (invert && box.isInside(pos.above()))
                    level.setBlock(pos.above(), Blocks.REDSTONE_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
                var gear = AllBlocks.GEARSHIFT.getDefaultState().setValue(BlockStateProperties.AXIS, input.getAxis())
                        .setValue(BlockStateProperties.POWERED, invert);
                level.setBlock(pos, gear, Block.UPDATE_CLIENTS);
            }
            case "locker", "cache", "cargo", "chart", "survey", "archive" -> {
                level.setBlock(pos, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP),
                        Block.UPDATE_CLIENTS);
                RandomizableContainer.setBlockEntityLootTable(level, random, pos, switch (name) {
                    case "archive" -> archive(makeTemplateLocation());
                    case "locker" -> LOCKER;
                    case "chart" -> CHART;
                    case "survey" -> SURVEY;
                    default -> CACHE;
                });
            }
            case "skimmer" -> station(level, pos, Blocks.WATER, COIEntityTypes.TIDE_SKIMMER.get());
            case "pincer" -> station(level, pos, Blocks.WATER, COIEntityTypes.RIVET_PINCER.get());
            case "medusa" -> station(level, pos, Blocks.WATER, COIEntityTypes.BELL_MEDUSA.get());
            case "warden" -> station(level, pos, Blocks.AIR, COIEntityTypes.BELL_WARDEN.get());
            case "lantern" -> station(level, pos, Blocks.AIR, COIEntityTypes.FOG_LANTERN.get());
            case "hound" -> station(level, pos, Blocks.AIR, COIEntityTypes.WINCH_HOUND.get());
        }
    }

    private void station(ServerLevelAccessor level, BlockPos pos, Block fill, EntityType<? extends RuinSentinel> type) {
        level.setBlock(pos, fill.defaultBlockState(), Block.UPDATE_CLIENTS);
        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        var mob = type.create(level.getLevel());
        if (mob == null) return;
        float yaw = getRotation().rotate(Direction.NORTH).toYRot();
        mob.moveTo(pos, yaw, 0);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
        EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
        if (mob.isSpawnCancelled()) return;
        mob.guard(pos);
        level.addFreshEntityWithPassengers(mob);
    }
}
