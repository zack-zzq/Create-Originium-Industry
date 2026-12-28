package com.mealuet.create_originium_industry.worldgen;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIStructures;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

import java.util.Optional;

import static com.mealuet.create_originium_industry.worldgen.CoastalRuin.biome;
import static com.mealuet.create_originium_industry.worldgen.CoastalSoundings.floor;
import static com.mealuet.create_originium_industry.worldgen.CoastalSoundings.water;

/** Large monuments share a single placement grid. Each chunk paints only the districts it intersects. */
public final class MaritimeLandmark extends Structure {
    public enum Site implements StringRepresentable {
        CIRCUIT("aegir_sunken_circuit", 24),
        CATHEDRAL("iberian_afterglow_cathedral", 0),
        VIADUCT("iberian_tidal_viaduct", 0),
        DOCK("aegir_leviathan_dock", 24),
        HARBOR("iberian_grand_harbor", 0),
        TURBINES("aegir_turbine_hall", 25),
        CITADEL("iberian_solar_citadel", 0),
        OBSERVATORY("aegir_prism_observatory", 26);

        public static final int WIDTH = 31;
        private final String name;
        final int submergedHeight;

        Site(String name, int submergedHeight) {
            this.name = name;
            this.submergedHeight = submergedHeight;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public boolean submerged() {
            return submergedHeight > 0;
        }

        public ResourceLocation district(int x, int z) {
            return ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "coast/" + name + "/" + x + "_" + z);
        }

        boolean complete(StructureTemplateManager manager) {
            for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
                var template = manager.get(district(i, j));
                if (template.isEmpty()) return false;
                var size = template.get().getSize();
                if (size.getX() != WIDTH || size.getZ() != WIDTH) return false;
            }
            return true;
        }

        public void assemble(StructureTemplateManager manager, BlockPos center, Rotation facing,
                             StructurePiecesBuilder builder) {
            for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) {
                BlockPos tile = center.relative(facing.rotate(Direction.EAST), (i-1)*WIDTH)
                        .relative(facing.rotate(Direction.SOUTH), (j-1)*WIDTH);
                builder.addPiece(new CoastalRuinPiece(manager, district(i, j), tile, facing));
            }
        }
    }

    public static final MapCodec<MaritimeLandmark> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(settingsCodec(instance),
                    StringRepresentable.fromEnum(Site::values).fieldOf("site").forGetter(ruin -> ruin.site))
                    .apply(instance, MaritimeLandmark::new));
    private final Site site;

    public MaritimeLandmark(StructureSettings settings, Site site) {
        super(settings);
        this.site = site;
    }

    @Override public StructureType<?> type() { return COIStructures.MARITIME_LANDMARK.get(); }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int sea = ctx.chunkGenerator().getSeaLevel();
        int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
        if (!ctx.validBiome().test(biome(ctx, x, sea, z))) return Optional.empty();
        int bottom = floor(ctx, x, z);
        if (bottom > sea + 4 || bottom < sea - 46) return Optional.empty();
        Rotation rotation;
        int deck;
        if (site.submerged()) {
            // Allow a small cut into the seabed. The highest finial stays underwater at low depth.
            if (bottom > sea - site.submergedHeight + 2 || !water(ctx, x, z, sea))
                return Optional.empty();
            deck = Math.min(bottom, sea - site.submergedHeight - 2);
            if (!basin(ctx, x, z, deck, sea)) return Optional.empty();
            rotation = Rotation.getRandom(ctx.random());
        } else {
            if (bottom < sea - 19) return Optional.empty();
            var facing = shoreline(ctx, new BlockPos(x, sea, z));
            if (facing.isEmpty()) return Optional.empty();
            rotation = facing.get();
            deck = sea+2;
        }
        if (nearOutpost(ctx, "aegir_ruins", true) || nearOutpost(ctx, "iberian_ruins", false))
            return Optional.empty();
        var manager = ctx.structureTemplateManager();
        if (!site.complete(manager)) return Optional.empty();
        var center = new BlockPos(x, deck, z);
        return Optional.of(new GenerationStub(center, builder -> site.assemble(manager, center, rotation, builder)));
    }

    private static boolean basin(GenerationContext ctx, int x, int z, int deck, int sea) {
        // Leave the galleries open. The low plinth can follow a gentle slope on piles.
        for (int dx = -36; dx <= 36; dx += 36) for (int dz = -36; dz <= 36; dz += 36) {
            if (dx == 0 && dz == 0) continue;
            if (!biome(ctx, x+dx, sea, z+dz).is(BiomeTags.IS_OCEAN)) return false;
            int bed = floor(ctx, x+dx, z+dz);
            if (bed > deck + 5 || bed < deck - 13) return false;
        }
        return true;
    }

    private static Optional<Rotation> shoreline(GenerationContext ctx, BlockPos center) {
        int sea = center.getY();
        for (Rotation facing : Rotation.getShuffled(ctx.random())) {
            Direction front = facing.rotate(Direction.NORTH);
            var end = center.relative(front, -40);
            if (biome(ctx, end.getX(), sea, end.getZ()).is(BiomeTags.IS_OCEAN)) continue;
            int land = floor(ctx, end.getX(), end.getZ());
            if (land < sea-1 || land > sea+8) continue;
            var approach = center.relative(front, 42);
            if (!biome(ctx, approach.getX(), sea, approach.getZ()).is(BiomeTags.IS_OCEAN)
                    || !water(ctx, approach.getX(), approach.getZ(), sea)) continue;
            if (gentleSlope(ctx, center, front)) return Optional.of(facing);
        }
        return Optional.empty();
    }

    private static boolean gentleSlope(GenerationContext ctx, BlockPos center, Direction front) {
        for (int side : new int[]{-34, 34}) for (int d : new int[]{-32, 0, 32}) {
            var p = center.relative(front, d).relative(front.getClockWise(), side);
            if (floor(ctx, p.getX(), p.getZ()) > center.getY()+5) return false;
        }
        return true;
    }

    // Avoid collisions with the smaller ruins without querying starts, loading neighbouring chunks
    // or changing their existing seeds. Only possible starts in the right biome need clearance.
    private static boolean nearOutpost(GenerationContext ctx, String set, boolean seaSite) {
        var sets = ctx.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        var region = sets.get(ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, set));
        if (region == null || !(region.placement() instanceof RandomSpreadStructurePlacement placement))
            return false;
        int x = ctx.chunkPos().x, z = ctx.chunkPos().z;
        int n = placement.spacing();
        int y = ctx.chunkGenerator().getSeaLevel();
        for (int i = Math.floorDiv(x-4, n); i <= Math.floorDiv(x+4, n); i++) {
            for (int j = Math.floorDiv(z-4, n); j <= Math.floorDiv(z+4, n); j++) {
                var point = placement.getPotentialStructureChunk(ctx.seed(), i*n, j*n);
                if (Math.abs(point.x-x) > 4 || Math.abs(point.z-z) > 4) continue;
                int a = point.getMiddleBlockX(), b = point.getMiddleBlockZ();
                if (seaSite) {
                    if (biome(ctx, a, y, b).is(BiomeTags.IS_OCEAN)) return true;
                } else {
                    for (int t = 0; t < 5; t++) {
                        var shore = biome(ctx, a+(t == 0 ? 0 : t%2 == 0 ? 5 : -5), y,
                                b+(t == 0 ? 0 : t <= 2 ? -5 : 5));
                        if (shore.is(BiomeTags.IS_BEACH) || shore.is(net.minecraft.world.level.biome.Biomes.STONY_SHORE))
                            return true;
                    }
                }
            }
        }
        return false;
    }
}
