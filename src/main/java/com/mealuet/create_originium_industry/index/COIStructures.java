package com.mealuet.create_originium_industry.index;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.worldgen.CoastalRuin;
import com.mealuet.create_originium_industry.worldgen.CoastalRuinPiece;
import com.mealuet.create_originium_industry.worldgen.MaritimeLandmark;
import com.mealuet.create_originium_industry.worldgen.TideChartFunction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class COIStructures {
    private static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, CreateOriginiumIndustry.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, CreateOriginiumIndustry.MODID);
    private static final DeferredRegister<LootItemFunctionType<?>> FUNCTIONS =
            DeferredRegister.create(Registries.LOOT_FUNCTION_TYPE, CreateOriginiumIndustry.MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<CoastalRuin>> COASTAL_RUIN =
            TYPES.register("coastal_ruin", () -> () -> CoastalRuin.CODEC);
    public static final DeferredHolder<StructureType<?>, StructureType<MaritimeLandmark>> MARITIME_LANDMARK =
            TYPES.register("maritime_landmark", () -> () -> MaritimeLandmark.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType.StructureTemplateType> COASTAL_PIECE =
            PIECES.register("coastal_ruin", () -> CoastalRuinPiece::new);
    public static final DeferredHolder<LootItemFunctionType<?>, LootItemFunctionType<TideChartFunction>> TIDE_CHART =
            FUNCTIONS.register("tide_chart", () -> new LootItemFunctionType<>(TideChartFunction.CODEC));

    private COIStructures() {}

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
        FUNCTIONS.register(bus);
    }
}
