package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.DustMeterBlock;
import com.mealuet.create_originium_industry.block.DustMeterBlockEntity;
import com.mealuet.create_originium_industry.block.DustNozzleBlock;
import com.mealuet.create_originium_industry.block.DustNozzleBlockEntity;
import com.mealuet.create_originium_industry.block.ProcessSieveBlock;
import com.mealuet.create_originium_industry.block.ProcessSieveBlockEntity;
import com.mealuet.create_originium_industry.compat.WorldSpace;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.DustDial;
import com.mealuet.create_originium_industry.core.oridust.DustLevel;
import com.mealuet.create_originium_industry.core.oridust.DustProductionHelper;
import com.mealuet.create_originium_industry.core.oridust.DustPurification;
import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.DustRedirect;
import com.mealuet.create_originium_industry.core.oridust.IDustPurifier;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.index.COITags;
import com.simibubi.create.AllBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;

/**
 * Coverage for issue #4: Basin/process sieve, Encased Fan nozzle redirection,
 * and dust meter readout.
 */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class DustDevicesGameTests {

    private DustDevicesGameTests() {}

    @GameTest(template = "empty", batch = "dust_devices")
    public static void processSieveCapturesEmitAndYieldsByproduct(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos sieveRel = new BlockPos(1, 1, 1);
        BlockPos emitRel = new BlockPos(2, 1, 1);
        helper.setBlock(sieveRel, COIBlocks.DUST_SIEVE.getDefaultState().setValue(ProcessSieveBlock.FACING, Direction.EAST));

        ProcessSieveBlockEntity sieve = helper.getBlockEntity(sieveRel);
        helper.assertTrue(sieve != null, "sieve BE");
        helper.assertTrue(sieve instanceof IDustPurifier, "sieve is purifier");
        sieve.activatePurifierForGameTest();
        helper.assertTrue(sieve.isPurifierActive(), "placed sieve is active without RPM");
        helper.assertTrue(
                helper.getBlockState(sieveRel).is(COITags.Blocks.DUST_FILTERS),
                "sieve tagged dust_filters"
        );

        BlockPos emitPos = helper.absolutePos(emitRel);
        BlockPos sievePos = helper.absolutePos(sieveRel);
        ChunkPos chunk = WorldSpace.toDustChunk(level, emitPos);
        OriginiumDustManager.clearDust(level, chunk, DustReason.DEBUG);

        var milling = recipe(helper, "milling/raw_originium_milling");
        int incoming = DustProductionHelper.getDustForRecipe(level, milling);
        helper.assertValueEqual(COIConfig.PROCESS_SIEVE_EMISSION_CAPTURE.get(), 0.4, "40% process capture");
        DustProductionHelper.emitDustFromRecipe(level, emitPos, milling);

        int captured = (int) Math.round(incoming * 0.4);
        int remaining = incoming - captured;
        helper.assertValueEqual(OriginiumDustManager.getDust(level, chunk), remaining, "filtered mill emit");
        helper.assertValueEqual(sieve.byproductStored(), captured, "80*0.4=32 buffered");
        helper.assertValueEqual(countOriginiumDustItems(level, sievePos), 0, "no item yet");

        var melt = recipe(helper, "mixing/originium_mixing");
        int meltIn = DustProductionHelper.getDustForRecipe(level, melt);
        DustProductionHelper.emitDustFromRecipe(level, emitPos, melt);
        int meltCaptured = (int) Math.round(meltIn * 0.4);
        int capturedAll = captured + meltCaptured;
        int ratio = COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get();
        helper.assertValueEqual(countOriginiumDustItems(level, sievePos), capturedAll / ratio, "byproduct items");
        helper.assertValueEqual(sieve.byproductStored(), capturedAll % ratio, "remainder");
        helper.assertValueEqual(
                countOriginiumDustItems(level, sievePos) * ratio + sieve.byproductStored(),
                capturedAll,
                "no dup, no void"
        );
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "dust_devices")
    public static void basinSideSieveIsFoundFromMixerEmitPos(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos basinRel = new BlockPos(1, 1, 1);
        BlockPos sieveRel = new BlockPos(2, 1, 1);
        BlockPos emitRel = new BlockPos(1, 2, 1);

        helper.setBlock(basinRel, AllBlocks.BASIN.getDefaultState());
        helper.setBlock(sieveRel, COIBlocks.DUST_SIEVE.getDefaultState().setValue(ProcessSieveBlock.FACING, Direction.EAST));

        ProcessSieveBlockEntity sieve = helper.getBlockEntity(sieveRel);
        helper.assertTrue(sieve != null, "sieve BE on basin side");
        sieve.activatePurifierForGameTest();

        BlockPos emitPos = helper.absolutePos(emitRel);
        helper.assertTrue(
                DustPurification.findNearby(level, emitPos).contains(sieve),
                "mixer emit sees basin-adjacent sieve"
        );

        ChunkPos chunk = WorldSpace.toDustChunk(level, emitPos);
        OriginiumDustManager.clearDust(level, chunk, DustReason.DEBUG);
        var heated = recipe(helper, "mixing/originium_shard_mixing");
        int incoming = DustProductionHelper.getDustForRecipe(level, heated);
        DustProductionHelper.emitDustFromRecipe(level, emitPos, heated);
        int captured = (int) Math.round(incoming * COIConfig.PROCESS_SIEVE_EMISSION_CAPTURE.get());
        helper.assertValueEqual(
                OriginiumDustManager.getDust(level, chunk),
                incoming - captured,
                "basin-side sieve reduced mixer emit"
        );
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "dust_devices")
    public static void nozzleRedirectsDustToDownwindChunk(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        ChunkPos from = WorldSpace.toDustChunk(level, pos);
        ChunkPos to = DustRedirect.neighbourChunk(from, Direction.EAST);

        OriginiumDustManager.clearDust(level, from, DustReason.DEBUG);
        OriginiumDustManager.clearDust(level, to, DustReason.DEBUG);
        OriginiumDustManager.setDust(level, from, 500, DustReason.DEBUG);

        DustRedirect.Transfer transfer = DustRedirect.moveToNeighbour(level, pos, Direction.EAST, 80);
        helper.assertValueEqual(transfer.moved(), 80, "moved");
        helper.assertValueEqual(OriginiumDustManager.getDust(level, from), 420, "source reduced");
        helper.assertValueEqual(OriginiumDustManager.getDust(level, to), 80, "downwind gained");
        helper.assertValueEqual(
                OriginiumDustManager.getDust(level, from) + OriginiumDustManager.getDust(level, to),
                500,
                "redirect conserves dust"
        );

        helper.setBlock(new BlockPos(1, 1, 1),
                COIBlocks.DUST_NOZZLE.getDefaultState().setValue(DustNozzleBlock.FACING, Direction.EAST));
        DustNozzleBlockEntity nozzle = helper.getBlockEntity(new BlockPos(1, 1, 1));
        helper.assertTrue(nozzle != null, "nozzle BE");
        nozzle.activateAirflowForGameTest(Direction.EAST, 64f);
        helper.assertTrue(nozzle.hasAirflow(), "test airflow");

        OriginiumDustManager.setDust(level, from, 200, DustReason.DEBUG);
        OriginiumDustManager.setDust(level, to, 0, DustReason.DEBUG);
        int moved = nozzle.redirectNowForGameTest(50);
        helper.assertValueEqual(moved, 50, "nozzle moved");
        helper.assertValueEqual(OriginiumDustManager.getDust(level, from), 150, "nozzle source");
        helper.assertValueEqual(OriginiumDustManager.getDust(level, to), 50, "nozzle dest");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "dust_devices")
    public static void dustMeterMatchesServerDustAndComparator(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos meterRel = new BlockPos(1, 1, 1);
        helper.setBlock(meterRel, COIBlocks.DUST_METER.getDefaultState());
        DustMeterBlockEntity meter = helper.getBlockEntity(meterRel);
        helper.assertTrue(meter != null, "meter BE");

        BlockPos abs = helper.absolutePos(meterRel);
        ChunkPos chunk = WorldSpace.toDustChunk(level, abs);
        OriginiumDustManager.setDust(level, chunk, 1500, DustReason.DEBUG);

        meter.refreshFromServer();
        helper.assertValueEqual(meter.syncedDust(), 1500, "meter matches SavedData");
        helper.assertValueEqual(meter.risk(), DustLevel.MEDIUM, "risk tier");
        helper.assertValueEqual(meter.protectionPercent(), 0, "no player on a dedicated server");
        var registry = helper.getLevel().registryAccess();
        var snapshot = meter.getUpdateTag(registry);
        helper.assertFalse(snapshot.contains("ProtectionPercent"), "no bystander data on the wire");
        snapshot.putInt("ProtectionPercent", 92);
        snapshot.putString("Risk", "critical");
        meter.readClient(snapshot, registry);
        helper.assertValueEqual(meter.protectionPercent(), 0, "old gear hint ignored");
        helper.assertValueEqual(meter.risk(), DustLevel.MEDIUM, "legacy risk cannot override a reading");
        helper.assertFalse(meter.saveWithoutMetadata(registry).contains("ProtectionPercent"), "no player data on disk");
        int expectedSignal = (int) Math.ceil(1500 * 15.0 / COIConfig.METER_COMPARATOR_FULL_DUST.get());
        helper.assertValueEqual(meter.comparatorSignal(), expectedSignal, "comparator scale");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "dust_dial")
    public static void everyDustValueHasItsOwnMark(GameTestHelper helper) {
        int[] stops = {0, 500, 1500, 4000, 8000, 10_000};
        for (int i = 0; i < stops.length; i++) {
            helper.assertValueEqual(DustLevel.deflection(stops[i]), i / 5f, "risk boundary " + i);
        }
        float previous = -1;
        for (int dust = 0; dust <= COIConfig.MAX_DUST_LEVEL.get(); dust++) {
            float value = DustLevel.deflection(dust);
            helper.assertTrue(value > previous, "continuous reading " + dust);
            previous = value;
        }
        helper.assertValueEqual(DustLevel.deflection(-1), 0f, "lower stop");
        helper.assertValueEqual(DustLevel.deflection(Integer.MAX_VALUE), 1f, "upper stop");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "dust_dial")
    public static void dialIsIndependentOfFrameRateAndStaysWithinStops(GameTestHelper helper) {
        var dial = new DustDial(0);
        var unseen = new DustDial(0);
        for (float goal : new float[]{1, 0, .3f, .6f, 0}) {
            boolean rising = goal > dial.sample(1);
            float start = dial.sample(1);
            for (int tick = 0; tick < 24; tick++) {
                float end = dial.sample(1);
                dial.tick(goal);
                unseen.tick(goal);
                helper.assertTrue(Math.abs(end - dial.sample(0)) < .000001f, "joined tick samples");
                float last = dial.sample(0);
                for (int sub = 1; sub <= 12; sub++) {
                    float sample = dial.sample(sub / 12f);
                    helper.assertTrue(rising ? sample >= last : sample <= last, "no backlash");
                    helper.assertTrue(sample >= 0 && sample <= 1, "bounded travel");
                    last = sample;
                }
                if (tick == 0) helper.assertTrue(dial.sample(.5f) != start && dial.sample(.5f) != goal,
                        "real sub-tick travel");
                helper.assertValueEqual(dial.sample(1), unseen.sample(1), "render passes never move the spring");
            }
            helper.assertValueEqual(dial.sample(1), goal, "stable stop");
        }
        dial.tick(1);
        dial.tick(1);
        float before = dial.sample(1);
        dial.tick(0);
        helper.assertTrue(Math.abs(dial.sample(0) - before) < .000001f, "no snap on reversal");
        helper.assertTrue(dial.sample(.05f) > before, "preserves momentum on reversal");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "dust_devices")
    public static void meterDialTracksBothRefreshPathsAndOldSnapshots(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, COIBlocks.DUST_METER.getDefaultState().setValue(DustMeterBlock.FACING, Direction.EAST));
        DustMeterBlockEntity meter = helper.getBlockEntity(pos);
        ServerLevel level = helper.getLevel();
        ChunkPos chunk = WorldSpace.toDustChunk(level, meter.getBlockPos());
        for (DustLevel risk : DustLevel.values()) {
            OriginiumDustManager.setDust(level, chunk, risk.getMinDust(), DustReason.DEBUG);
            meter.lazyTick();
            helper.assertValueEqual(helper.getBlockState(pos).getValue(DustMeterBlock.RISK), risk, "dial");
            helper.assertTrue(level.getBlockEntity(meter.getBlockPos()) == meter, "same meter BE");
        }
        // Upgrade path: the snapshot agrees with SavedData, but the old block lacked the risk property.
        level.setBlock(meter.getBlockPos(), meter.getBlockState().setValue(DustMeterBlock.RISK, DustLevel.SAFE),
                Block.UPDATE_CLIENTS);
        meter.refreshFromServer();
        helper.assertValueEqual(meter.getBlockState().getValue(DustMeterBlock.RISK), DustLevel.CRITICAL, "restored");
        helper.assertValueEqual(meter.getBlockState().getValue(DustMeterBlock.FACING), Direction.EAST, "facing");
        OriginiumDustManager.setDust(level, chunk, 0, DustReason.DEBUG);
        meter.refreshFromServer();
        helper.assertValueEqual(meter.getBlockState().getValue(DustMeterBlock.RISK), DustLevel.SAFE, "reset");
        helper.assertValueEqual(meter.comparatorSignal(), 0, "reset redstone");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "dust_devices")
    public static void mountingPlatesStayFlushOnAllSixFaces(GameTestHelper helper) {
        BlockPos center = new BlockPos(1, 2, 1);
        helper.setBlock(center, AllBlocks.BASIN.getDefaultState());
        for (Block plate : new Block[] {COIBlocks.DUST_SIEVE.get(), COIBlocks.ALLOY_SIEVE.get()}) {
            for (Direction face : Direction.values()) {
                BlockPos pos = helper.absolutePos(center).relative(face);
                var state = plate.defaultBlockState().setValue(BlockStateProperties.FACING, face);
                helper.assertTrue(state.canSurvive(helper.getLevel(), pos), "basin supports " + face);
                var shape = state.getShape(helper.getLevel(), pos);
                double start = face.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 0 : 14 / 16.0;
                helper.assertValueEqual(shape.min(face.getAxis()), start, "rear edge " + face);
                helper.assertValueEqual(shape.max(face.getAxis()), start + 2 / 16.0, "front edge " + face);
                helper.assertFalse(state.canSurvive(helper.getLevel(), pos.relative(face)), "unsupported " + face);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "dust_devices")
    public static void survivalRecipesAndCreativeItemsExist(GameTestHelper helper) {
        helper.assertTrue(recipePresent(helper, "crafting/originium_dust_sieve"), "sieve recipe");
        helper.assertTrue(recipePresent(helper, "crafting/originium_dust_nozzle"), "nozzle recipe");
        helper.assertTrue(recipePresent(helper, "crafting/originium_dust_meter"), "meter recipe");
        helper.assertTrue(recipePresent(helper, "crafting/originium_dust_filter"), "filter recipe");
        helper.assertTrue(recipePresent(helper, "crafting/originium_respirator"), "respirator recipe");
        helper.assertTrue(recipePresent(helper, "crafting/originium_filter_canister"), "canister recipe");
        helper.assertTrue(COIBlocks.DUST_SIEVE.asItem() != net.minecraft.world.item.Items.AIR, "sieve item");
        helper.assertTrue(COIBlocks.DUST_NOZZLE.asItem() != net.minecraft.world.item.Items.AIR, "nozzle item");
        helper.assertTrue(COIBlocks.DUST_METER.asItem() != net.minecraft.world.item.Items.AIR, "meter item");
        helper.assertTrue(COIItems.ORIGINIUM_DUST.get() != net.minecraft.world.item.Items.AIR, "dust item");
        helper.assertTrue(COIItems.RAW_ORIGINIUM.get() != net.minecraft.world.item.Items.AIR, "raw originium item");
        helper.assertTrue(COIBlocks.RAW_ORIGINIUM_ORE.asItem() != net.minecraft.world.item.Items.AIR, "ore item");
        helper.succeed();
    }

    private static boolean recipePresent(GameTestHelper helper, String path) {
        Optional<RecipeHolder<?>> holder = helper.getLevel().getRecipeManager().byKey(
                ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, path));
        return holder.isPresent();
    }

    private static net.minecraft.world.item.crafting.Recipe<?> recipe(GameTestHelper helper, String path) {
        Optional<RecipeHolder<?>> holder = helper.getLevel().getRecipeManager().byKey(
                ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, path));
        helper.assertTrue(holder.isPresent(), "recipe loaded: " + path);
        return holder.get().value();
    }

    private static int countOriginiumDustItems(ServerLevel level, BlockPos around) {
        AABB box = new AABB(around).inflate(1.5);
        int total = 0;
        for (ItemEntity entity : level.getEntitiesOfClass(ItemEntity.class, box)) {
            if (entity.getItem().is(COIItems.ORIGINIUM_DUST.get())) {
                total += entity.getItem().getCount();
            }
        }
        return total;
    }
}
