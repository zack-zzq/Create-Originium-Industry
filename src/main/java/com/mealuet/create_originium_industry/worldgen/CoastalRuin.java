package com.mealuet.create_originium_industry.worldgen;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIStructures;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** The site check uses the same height and biome sources during generation and /locate. */
public final class CoastalRuin extends Structure {
    public enum Site implements StringRepresentable {
        TIDE_COURT("aegir_tide_court", 15),
        AQUEDUCT("aegir_broken_aqueduct", 12),
        BEACON("iberian_ruined_beacon", 0),
        CHAPEL("iberian_ebb_chapel", 0);

        private final String name;
        public final ResourceLocation template;
        final int minimumDepth;

        Site(String name, int minimumDepth) {
            this.name = name;
            template = ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "coast/" + name);
            this.minimumDepth = minimumDepth;
        }

        @Override
        public String getSerializedName() {
            return name;
        }

        public boolean submerged() {
            return minimumDepth > 0;
        }
    }

    public static final MapCodec<CoastalRuin> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(settingsCodec(instance),
                    StringRepresentable.fromEnum(Site::values).fieldOf("site").forGetter(ruin -> ruin.site))
                    .apply(instance, CoastalRuin::new));
    private final Site site;

    public CoastalRuin(StructureSettings settings, Site site) {
        super(settings);
        this.site = site;
    }

    @Override public StructureType<?> type() { return COIStructures.COASTAL_RUIN.get(); }

    @Override
    public Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        int sea = context.chunkGenerator().getSeaLevel();
        int x = context.chunkPos().getMiddleBlockX(), z = context.chunkPos().getMiddleBlockZ();
        if (site.submerged()) return siteAt(context, x, z, sea);
        // Narrow, curving beaches often run through a corner of a chunk.
        for (int i = 0; i <= 4; i++) {
            int dx = i == 0 ? 0 : i % 2 == 0 ? 5 : -5;
            int dz = i == 0 ? 0 : i <= 2 ? -5 : 5;
            var candidate = siteAt(context, x + dx, z + dz, sea);
            if (candidate.isPresent()) return candidate;
        }
        return Optional.empty();
    }

    private Optional<GenerationStub> siteAt(GenerationContext ctx, int x, int z, int sea) {
        if (!ctx.validBiome().test(biome(ctx, x, sea, z))) return Optional.empty();
        int floor = floor(ctx, x, z);
        Rotation rotation;
        if (site.submerged()) {
            if (floor < sea - 46 || floor > sea - site.minimumDepth || !water(ctx, x, z, sea))
                return Optional.empty();
            rotation = Rotation.getRandom(ctx.random());
        } else {
            if (floor < sea || floor > sea + 5 || water(ctx, x, z, sea)) return Optional.empty();
            var facing = coast(ctx, x, z, sea);
            if (facing.isEmpty()) return Optional.empty();
            rotation = facing.get();
        }
        // Check the foundation, not the scattered rubble. Skip cliffs and deep ravines.
        int reach = site == Site.AQUEDUCT || site == Site.CHAPEL ? 10 : 7;
        Direction front = rotation.rotate(Direction.NORTH);
        var center = new BlockPos(x, floor, z);
        for (int end : new int[]{-reach, reach}) {
            for (int side : new int[]{-6, 6}) {
                BlockPos sample = center.relative(front, end).relative(front.getClockWise(), side);
                int delta = floor(ctx, sample.getX(), sample.getZ()) - floor;
                if (delta < -7 || delta > (site.submerged() ? 5 : 3)) return Optional.empty();
            }
        }
        if (ctx.structureTemplateManager().get(site.template).isEmpty()) return Optional.empty();
        return Optional.of(new GenerationStub(center, builder -> builder.addPiece(
                new CoastalRuinPiece(ctx.structureTemplateManager(), site, center, rotation))));
    }

    private static Optional<Rotation> coast(GenerationContext ctx, int x, int z, int sea) {
        for (Rotation r : Rotation.getShuffled(ctx.random())) {
            Direction front = r.rotate(Direction.NORTH);
            for (int distance : new int[]{20, 36}) {
                int u = x + front.getStepX() * distance, v = z + front.getStepZ() * distance;
                if (biome(ctx, u, sea, v).is(BiomeTags.IS_OCEAN) && water(ctx, u, v, sea))
                    return Optional.of(r);
            }
        }
        return Optional.empty();
    }

    private static Holder<Biome> biome(GenerationContext ctx, int x, int y, int z) {
        return ctx.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y),
                QuartPos.fromBlock(z), ctx.randomState().sampler());
    }

    private static int floor(GenerationContext ctx, int x, int z) {
        return ctx.chunkGenerator().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                ctx.heightAccessor(), ctx.randomState());
    }

    private static boolean water(GenerationContext ctx, int x, int z, int sea) {
        return ctx.chunkGenerator().getBaseColumn(x, z, ctx.heightAccessor(), ctx.randomState())
                .getBlock(sea - 1).getFluidState().is(FluidTags.WATER);
    }
}
