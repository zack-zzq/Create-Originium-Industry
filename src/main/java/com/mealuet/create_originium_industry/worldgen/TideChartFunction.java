package com.mealuet.create_originium_industry.worldgen;

import com.mealuet.create_originium_industry.index.COIStructures;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.parameters.LootContextParam;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;

import java.util.List;
import java.util.Set;

/** Only the Iberian chart case uses this function. Regular explorer maps keep their vanilla renderer. */
public final class TideChartFunction extends LootItemConditionalFunction {
    public static final MapCodec<TideChartFunction> CODEC = RecordCodecBuilder.mapCodec(builder ->
            commonFields(builder).and(builder.group(
                    TagKey.codec(Registries.STRUCTURE).fieldOf("destination").forGetter(f -> f.destination),
                    Codec.intRange(0, 4).optionalFieldOf("zoom", 2).forGetter(f -> f.zoom),
                    Codec.intRange(0, 50).optionalFieldOf("search_radius", 6).forGetter(f -> f.radius),
                    Codec.BOOL.optionalFieldOf("skip_existing_chunks", false).forGetter(f -> f.skipExisting)
            )).apply(builder, TideChartFunction::new));

    private final TagKey<Structure> destination;
    private final int zoom;
    private final int radius;
    private final boolean skipExisting;

    public TideChartFunction(List<LootItemCondition> conditions, TagKey<Structure> destination,
                             int zoom, int radius, boolean skipExisting) {
        super(conditions);
        this.destination = destination;
        this.zoom = zoom;
        this.radius = radius;
        this.skipExisting = skipExisting;
    }

    @Override
    public LootItemFunctionType<TideChartFunction> getType() {
        return COIStructures.TIDE_CHART.get();
    }

    @Override
    public Set<LootContextParam<?>> getReferencedContextParams() {
        return Set.of(LootContextParams.ORIGIN);
    }

    @Override
    protected ItemStack run(ItemStack stack, LootContext context) {
        if (!stack.is(Items.MAP)) return stack;
        var origin = context.getParamOrNull(LootContextParams.ORIGIN);
        if (origin == null) return stack;
        var level = context.getLevel();
        var target = CoastalSoundings.locate(level, destination, BlockPos.containing(origin), radius, skipExisting);
        return target == null ? stack : TideChart.create(level, target, (byte) zoom);
    }
}
