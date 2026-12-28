package com.mealuet.create_originium_industry.index;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.AegirAirGrateBlock;
import com.mealuet.create_originium_industry.block.AegirPressureSwitchBlock;
import com.mealuet.create_originium_industry.block.BuddingOriginiumBlock;
import com.mealuet.create_originium_industry.block.CondenserBlock;
import com.mealuet.create_originium_industry.block.CoolingChamberBlock;
import com.mealuet.create_originium_industry.block.CrystalBedBlock;
import com.mealuet.create_originium_industry.block.DustFilterBlock;
import com.mealuet.create_originium_industry.block.DustMeterBlock;
import com.mealuet.create_originium_industry.block.DustNozzleBlock;
import com.mealuet.create_originium_industry.block.PowerCoreBlock;
import com.mealuet.create_originium_industry.block.ProcessSieveBlock;
import com.mealuet.create_originium_industry.block.ReactorShaftBlock;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.item.EmptyCoolingCageItem;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.stress.BlockStressValues;
import com.tterrag.registrate.util.entry.BlockEntry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.AmethystBlock;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Block registrations for Create: Originium Industry.
 */
public class COIBlocks {

    public static final BlockEntry<Block> AEGIR_PRESSURE_TILES =
            masonry("aegir_pressure_tiles", MapColor.TERRACOTTA_CYAN, SoundType.TUFF_BRICKS, 0);
    public static final BlockEntry<Block> AEGIR_RIB =
            masonry("aegir_rib", MapColor.COLOR_CYAN, SoundType.COPPER, 0);
    public static final BlockEntry<Block> AEGIR_CURRENT_INLAY =
            masonry("aegir_current_inlay", MapColor.COLOR_CYAN, SoundType.AMETHYST, 10);
    public static final BlockEntry<AegirAirGrateBlock> AEGIR_AIR_GRATE = CreateOriginiumIndustry.REGISTRATE
            .block("aegir_air_grate", AegirAirGrateBlock::new)
            .properties(p -> p.mapColor(MapColor.COLOR_CYAN).sound(SoundType.COPPER_GRATE)
                    .lightLevel(s -> 8).strength(3, 6).requiresCorrectToolForDrops())
            .simpleItem().register();

    public static final BlockEntry<AegirPressureSwitchBlock> AEGIR_PRESSURE_SWITCH = CreateOriginiumIndustry.REGISTRATE
            .block("aegir_pressure_switch", AegirPressureSwitchBlock::new)
            .properties(p -> p.mapColor(MapColor.COLOR_CYAN).sound(SoundType.COPPER).noOcclusion()
                    .lightLevel(s -> s.getValue(AegirPressureSwitchBlock.POWERED) ? 9 : 3)
                    .strength(3, 6).requiresCorrectToolForDrops())
            .simpleItem().register();

    public static final BlockEntry<Block> IBERIAN_SALT_BRICKS =
            masonry("iberian_salt_bricks", MapColor.SAND, SoundType.CALCITE, 0);
    public static final BlockEntry<Block> IBERIAN_SUNSTONE =
            masonry("iberian_sunstone", MapColor.TERRACOTTA_WHITE, SoundType.TUFF_BRICKS, 0);
    public static final BlockEntry<TransparentBlock> IBERIAN_ROSE_WINDOW = CreateOriginiumIndustry.REGISTRATE
            .block("iberian_rose_window", TransparentBlock::new)
            .properties(p -> p.mapColor(MapColor.COLOR_RED).sound(SoundType.GLASS)
                    .strength(.6f).noOcclusion().isValidSpawn((s, l, pos, mob) -> false))
            .simpleItem().register();
    public static final BlockEntry<CopperBulbBlock> IBERIAN_SIGNAL_LAMP = CreateOriginiumIndustry.REGISTRATE
            .block("iberian_signal_lamp", CopperBulbBlock::new)
            .properties(p -> p.mapColor(MapColor.COLOR_RED).sound(SoundType.COPPER_BULB)
                    .strength(3, 6).requiresCorrectToolForDrops().isRedstoneConductor((s, l, pos) -> false)
                    .lightLevel(s -> s.getValue(CopperBulbBlock.LIT) ? 15 : 0))
            .simpleItem().register();

    private static BlockEntry<Block> masonry(String name, MapColor color, SoundType sound, int light) {
        return CreateOriginiumIndustry.REGISTRATE.block(name, Block::new)
                .properties(p -> p.mapColor(color).sound(sound).strength(2.5f, 6)
                        .requiresCorrectToolForDrops().lightLevel(s -> light))
                .simpleItem().register();
    }

    public static final BlockEntry<CondenserBlock> CONDENSER = CreateOriginiumIndustry.REGISTRATE
            .block("originium_condenser", CondenserBlock::new)
            .properties(p -> p.mapColor(MapColor.COLOR_ORANGE).strength(3.0f, 6.0f)
                    .sound(SoundType.COPPER).noOcclusion().requiresCorrectToolForDrops())
            .transform(DisplaySource.displaySource(COIDisplaySources.RESERVE))
            .simpleItem()
            .register();

    public static final BlockEntry<DustFilterBlock> DUST_FILTER = CreateOriginiumIndustry.REGISTRATE
            .block("originium_dust_filter", DustFilterBlock::new)
            .properties(p -> p
                    .strength(3.5f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            )
            .blockstate((ctx, prov) -> prov.horizontalBlock(ctx.getEntry(),
                    prov.models().getExistingFile(prov.modLoc("block/" + ctx.getName()))))
            .transform(DisplaySource.displaySource(COIDisplaySources.SIEVE))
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
            .transform(DisplaySource.displaySource(COIDisplaySources.SIEVE))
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
            .transform(DisplaySource.displaySource(COIDisplaySources.SIEVE))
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

    public static final BlockEntry<CoolingChamberBlock> COOLING_CHAMBER = CreateOriginiumIndustry.REGISTRATE
            .block("originium_cooling_chamber", CoolingChamberBlock::new)
            .properties(p -> p.strength(1.5f).sound(SoundType.COPPER).noOcclusion()
                    .lightLevel(state -> state.getValue(CoolingChamberBlock.COOLING).light))
            .transform(DisplaySource.displaySource(COIDisplaySources.COOLING))
            .simpleItem()
            .register();

    /** Old block palettes and item stacks resolve to the one remaining cage. */
    public static void registerCoolerAliases(RegisterEvent event) {
        if (event.getRegistryKey().equals(Registries.BLOCK) || event.getRegistryKey().equals(Registries.ITEM)) {
            var legacy = ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "originium_super_cooling_chamber");
            event.getRegistry().addAlias(legacy, COOLING_CHAMBER.getId());
        }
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
            .transform(DisplaySource.displaySource(COIDisplaySources.SPEED))
            .transform(DisplaySource.displaySource(COIDisplaySources.FUEL))
            .transform(DisplaySource.displaySource(COIDisplaySources.BURN))
            .transform(DisplaySource.displaySource(COIDisplaySources.ALARM))
            .transform(DisplaySource.displaySource(COIDisplaySources.RESERVE))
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
            .transform(DisplaySource.displaySource(COIDisplaySources.DUST))
            .simpleItem()
            .register();

    // Progression is driven by the same bounded server checks as other dust deposits.
    public static final BlockEntry<Block> CONTAMINATED_GRASS = CreateOriginiumIndustry.REGISTRATE
            .block("originium_contaminated_grass_block", Block::new)
            .properties(p -> p.mapColor(MapColor.GRASS).strength(0.6f).sound(SoundType.GRASS))
            .simpleItem()
            .register();

    /** Geode matrix is decorative. Only the unharvestable budding variety grows new crystals. */
    public static final BlockEntry<AmethystBlock> ORIGINIUM_MATRIX = CreateOriginiumIndustry.REGISTRATE
            .block("originium_matrix", AmethystBlock::new)
            .properties(p -> p.mapColor(MapColor.COLOR_BLACK).strength(1.5f)
                    .sound(SoundType.AMETHYST).requiresCorrectToolForDrops())
            .simpleItem()
            .register();

    public static final BlockEntry<CrystalBedBlock> CRYSTAL_BED = CreateOriginiumIndustry.REGISTRATE
            .block("originium_crystal_bed", CrystalBedBlock::new)
            .properties(p -> p.mapColor(MapColor.COLOR_BLACK).strength(3.0f, 6.0f)
                    .sound(SoundType.METAL).requiresCorrectToolForDrops())
            .simpleItem()
            .register();

    public static final BlockEntry<BuddingOriginiumBlock> BUDDING_ORIGINIUM = CreateOriginiumIndustry.REGISTRATE
            .block("budding_originium", BuddingOriginiumBlock::new)
            .properties(p -> p.mapColor(MapColor.COLOR_BLACK).strength(1.5f)
                    .sound(SoundType.AMETHYST).requiresCorrectToolForDrops()
                    .pushReaction(PushReaction.DESTROY).randomTicks().lightLevel(state -> 4))
            .simpleItem()
            .register();

    public static final BlockEntry<AmethystClusterBlock> SMALL_ORIGINIUM_BUD =
            crystal("small_originium_bud", 5, 4, 2, SoundType.SMALL_AMETHYST_BUD);
    public static final BlockEntry<AmethystClusterBlock> MEDIUM_ORIGINIUM_BUD =
            crystal("medium_originium_bud", 8, 3, 3, SoundType.MEDIUM_AMETHYST_BUD);
    public static final BlockEntry<AmethystClusterBlock> LARGE_ORIGINIUM_BUD =
            crystal("large_originium_bud", 11, 2, 4, SoundType.LARGE_AMETHYST_BUD);
    public static final BlockEntry<AmethystClusterBlock> ORIGINIUM_CRYSTAL_CLUSTER =
            crystal("originium_crystal_cluster", 13, 2, 6, SoundType.AMETHYST_CLUSTER);

    private static BlockEntry<AmethystClusterBlock> crystal(String id, int height, int inset, int light, SoundType sound) {
        return CreateOriginiumIndustry.REGISTRATE
                .block(id, p -> new AmethystClusterBlock(height, inset, p))
                .properties(p -> p.mapColor(MapColor.COLOR_BLACK).strength(1.5f)
                        .requiresCorrectToolForDrops().sound(sound).noCollission().noOcclusion()
                        .pushReaction(PushReaction.DESTROY).lightLevel(state -> light))
                .simpleItem()
                .register();
    }

    /**
     * Legacy ore kept for older saves. New terrain generates geodes.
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
