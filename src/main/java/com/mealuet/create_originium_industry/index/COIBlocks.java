package com.mealuet.create_originium_industry.index;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.CoolingChamberBlock;
import com.mealuet.create_originium_industry.block.DustFilterBlock;
import com.mealuet.create_originium_industry.block.DustMeterBlock;
import com.mealuet.create_originium_industry.block.DustNozzleBlock;
import com.mealuet.create_originium_industry.block.PowerCoreBlock;
import com.mealuet.create_originium_industry.block.ProcessSieveBlock;
import com.mealuet.create_originium_industry.block.ReactorShaftBlock;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.item.EmptyCoolingCageItem;
import com.simibubi.create.api.stress.BlockStressValues;
import com.tterrag.registrate.util.entry.BlockEntry;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.fml.event.config.ModConfigEvent;

/**
 * Block registrations for Create: Originium Industry.
 */
public class COIBlocks {

    public static final BlockEntry<DustFilterBlock> DUST_FILTER = CreateOriginiumIndustry.REGISTRATE
            .block("originium_dust_filter", DustFilterBlock::new)
            .properties(p -> p
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            )
            .blockstate((ctx, prov) -> prov.horizontalBlock(ctx.getEntry(),
                    prov.models().getExistingFile(prov.modLoc("block/" + ctx.getName()))))
            .simpleItem()
            .register();

    /**
     * Process sieve attachment. Same registry path as the former placeholder item
     * so existing stacks stay {@code originium_dust_sieve}.
     */
    public static final BlockEntry<ProcessSieveBlock> DUST_SIEVE = CreateOriginiumIndustry.REGISTRATE
            .block("originium_dust_sieve", ProcessSieveBlock::new)
            .properties(p -> p
                    .strength(1.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            )
            .simpleItem()
            .register();

    /**
     * Alloy filter upgrade. New id — not a rename of {@link #DUST_SIEVE}.
     * Same attachment behaviour; higher durability and capture.
     */
    public static final BlockEntry<ProcessSieveBlock> ALLOY_SIEVE = CreateOriginiumIndustry.REGISTRATE
            .block("originium_alloy_sieve", ProcessSieveBlock::new)
            .properties(p -> p
                    .strength(2.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            )
            .simpleItem()
            .register();

    /**
     * Pollution-resistant Create-style casing. Adjacent faces seal process
     * emission ({@code pollution_resistant} / {@code reactor_housing}).
     */
    public static final BlockEntry<Block> ALLOY_CASING = CreateOriginiumIndustry.REGISTRATE
            .block("originium_alloy_casing", Block::new)
            .properties(p -> p
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(3.0f, 6.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
            )
            .simpleItem()
            .register();

    /**
     * M3 reactor shell precursor. Denser housing than the casing; crafted from
     * casings plus an empty cage.
     */
    public static final BlockEntry<Block> CORE_HOUSING = CreateOriginiumIndustry.REGISTRATE
            .block("originium_core_housing", Block::new)
            .properties(p -> p
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(4.0f, 8.0f)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
            )
            .simpleItem()
            .register();

    /**
     * Encased Fan nozzle. Same registry path as the former placeholder item.
     */
    public static final BlockEntry<DustNozzleBlock> DUST_NOZZLE = CreateOriginiumIndustry.REGISTRATE
            .block("originium_dust_nozzle", DustNozzleBlock::new)
            .properties(p -> p
                    .strength(1.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            )
            .simpleItem()
            .register();

    public static final BlockEntry<Block> EMPTY_COOLING_CAGE = CreateOriginiumIndustry.REGISTRATE
            .block("empty_snow_golem_cage", Block::new)
            .properties(p -> p.strength(1.5f).sound(SoundType.METAL).noOcclusion())
            .item(EmptyCoolingCageItem::new).build()
            .register();

    public static final BlockEntry<CoolingChamberBlock> COOLING_CHAMBER =
            chamber("originium_cooling_chamber", 1.5f);

    /** Original id retained for existing worlds. Reinforcement doubles storage, never the tier. */
    public static final BlockEntry<CoolingChamberBlock> SUPER_COOLING_CHAMBER =
            chamber("originium_super_cooling_chamber", 1.8f);

    private static BlockEntry<CoolingChamberBlock> chamber(String id, float strength) {
        return CreateOriginiumIndustry.REGISTRATE
                .block(id, CoolingChamberBlock::new)
                .properties(p -> p.strength(strength).sound(SoundType.COPPER).noOcclusion()
                        .lightLevel(state -> state.getValue(CoolingChamberBlock.COOLING).light))
                .simpleItem()
                .register();
    }

    /** Tank-mounted piston. Its separate cross-shaft is the only kinetic source. */
    public static final BlockEntry<PowerCoreBlock> POWER_CORE = CreateOriginiumIndustry.REGISTRATE
            .block("originium_power_core", PowerCoreBlock::new)
            .properties(p -> p
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(5.0f, 12.0f)
                    .lightLevel(state -> 4)
                    .sound(SoundType.METAL)
                    .requiresCorrectToolForDrops()
                    .noOcclusion()
            )
            .onRegister(COIBlocks::registerPowerCoreStress)
            .simpleItem()
            .register();

    // No item registration. The pick-block and loot results are create:shaft.
    public static final BlockEntry<ReactorShaftBlock> REACTOR_SHAFT = CreateOriginiumIndustry.REGISTRATE
            .block("originium_reactor_shaft", ReactorShaftBlock::new)
            .properties(p -> p.strength(1.5f).sound(SoundType.METAL).noOcclusion())
            .onRegister(COIBlocks::registerPowerCoreStress)
            .register();

    public static final BlockEntry<DustMeterBlock> DUST_METER = CreateOriginiumIndustry.REGISTRATE
            .block("originium_dust_meter", DustMeterBlock::new)
            .properties(p -> p
                    .strength(3.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            )
            .simpleItem()
            .register();

    /** Natural deposits grow upright. Silk Touch clusters can be mounted on any sturdy face. */
    public static final BlockEntry<AmethystClusterBlock> ORIGINIUM_CRYSTAL_CLUSTER = CreateOriginiumIndustry.REGISTRATE
            .block("originium_crystal_cluster", p -> new AmethystClusterBlock(13, 2, p))
            .properties(p -> p
                    .mapColor(MapColor.COLOR_BLACK)
                    .strength(1.5f)
                    .requiresCorrectToolForDrops()
                    .sound(SoundType.AMETHYST_CLUSTER)
                    .noCollission()
                    .noOcclusion()
                    .pushReaction(PushReaction.DESTROY)
                    .lightLevel(state -> 3)
            )
            .simpleItem()
            .register();

    /**
     * Overworld stone ore. New id — does not replace the frozen {@code raw_originium} item.
     * Drops {@code raw_originium} (silk touch keeps the block).
     */
    public static final BlockEntry<Block> RAW_ORIGINIUM_ORE = CreateOriginiumIndustry.REGISTRATE
            .block("raw_originium_ore", Block::new)
            .properties(p -> p
                    .mapColor(MapColor.STONE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops()
                    .strength(3.0f, 3.0f)
                    .sound(SoundType.STONE)
            )
            .simpleItem()
            .register();

    /**
     * Deepslate variant of {@link #RAW_ORIGINIUM_ORE}. Same drops, higher hardness.
     */
    public static final BlockEntry<Block> DEEPSLATE_RAW_ORIGINIUM_ORE = CreateOriginiumIndustry.REGISTRATE
            .block("deepslate_raw_originium_ore", Block::new)
            .properties(p -> p
                    .mapColor(MapColor.DEEPSLATE)
                    .instrument(NoteBlockInstrument.BASEDRUM)
                    .requiresCorrectToolForDrops()
                    .strength(4.5f, 3.0f)
                    .sound(SoundType.DEEPSLATE)
            )
            .simpleItem()
            .register();

    public static void register() {
        // Force class loading to trigger static field initialization
    }

    /**
     * Create's {@code BlockStressValues.RPM} holds a {@code GeneratedRpm}
     * int snapshot (not a supplier). A provider re-reads
     * {@link COIConfig#reactorGeneratedRpmInt()} after
     * {@link #invalidatePowerCoreRpmDisplay()} on COMMON config load/reload.
     * Capacity already accepts a live {@link java.util.function.DoubleSupplier}.
     */
    static void registerPowerCoreStress(Block block) {
        BlockStressValues.RPM.registerProvider(candidate ->
                candidate == block ? powerCoreGeneratedRpm() : null);
        BlockStressValues.CAPACITIES.register(block, COIConfig::reactorStressCapacity);
    }

    /**
     * Current config RPM as Create's display snapshot. {@code mayGenerateLess}
     * stays false to match {@link BlockStressValues#setGeneratorSpeed(int)}.
     */
    public static BlockStressValues.GeneratedRpm powerCoreGeneratedRpm() {
        return new BlockStressValues.GeneratedRpm(COIConfig.reactorGeneratedRpmInt(), false);
    }

    /**
     * Drop cached provider lookups so KineticStats / goggles pick up a new
     * {@code reactor.generatedRpm}. Safe no-op if nothing has queried RPM yet.
     */
    public static void invalidatePowerCoreRpmDisplay() {
        BlockStressValues.RPM.invalidate();
    }

    public static void onModConfig(ModConfigEvent event) {
        if (event.getConfig().getSpec() == COIConfig.COMMON_SPEC) {
            invalidatePowerCoreRpmDisplay();
        }
    }
}
