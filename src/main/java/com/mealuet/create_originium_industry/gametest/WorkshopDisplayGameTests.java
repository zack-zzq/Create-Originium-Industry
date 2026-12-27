package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.block.DustFilterBlockEntity;
import com.mealuet.create_originium_industry.block.DustMeterBlockEntity;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.block.ProcessSieveBlockEntity;
import com.mealuet.create_originium_industry.compat.WorldSpace;
import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIDisplaySources;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlock;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class WorkshopDisplayGameTests {
    private static final BlockPos MACHINE = new BlockPos(3, 2, 3);
    private static final BlockPos SIGN = new BlockPos(5, 2, 5);

    private WorkshopDisplayGameTests() {}

    @GameTest(template = "empty", batch = "workshop_display")
    public static void displayMenuHasBothTranslations(GameTestHelper helper) {
        var en = TestResources.readJson("/assets/create_originium_industry/lang/en_us.json");
        var zh = TestResources.readJson("/assets/create_originium_industry/lang/zh_cn.json");
        for (var entry : List.of(COIDisplaySources.SPEED, COIDisplaySources.FUEL, COIDisplaySources.RESERVE,
                COIDisplaySources.BURN,
                COIDisplaySources.ALARM, COIDisplaySources.COOLING, COIDisplaySources.DUST, COIDisplaySources.SIEVE)) {
            var name = entry.get().getName().getContents();
            helper.assertTrue(name instanceof TranslatableContents, "localized source name");
            var key = ((TranslatableContents) name).getKey();
            helper.assertTrue(en.has(key) && zh.has(key), "missing display source name " + key);
        }
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "workshop_display")
    public static void reactorLinkReportsOutputFuelAndResidualHeat(GameTestHelper helper) {
        var world = helper.getLevel();
        var core = ReactorRig.place(helper, true);
        ReactorRig.charge(core, 3, 4000);
        var link = connect(helper, ReactorRig.CORE);
        expect(helper, link, COIDisplaySources.RESERVE.get(), "3");
        core.tickReactor(world);
        expect(helper, link, COIDisplaySources.SPEED.get(), "32");
        expect(helper, link, COIDisplaySources.BURN.get(), "60");
        expect(helper, link, COIDisplaySources.FUEL.get(), "3");
        expect(helper, link, COIDisplaySources.RESERVE.get(), "2");
        expect(helper, link, COIDisplaySources.ALARM.get(), "0");
        core.reverse();
        expect(helper, link, COIDisplaySources.SPEED.get(), "-32");
        helper.setBlock(ReactorRig.COOLER, Blocks.AIR);
        core.tickReactor(world);
        expect(helper, link, COIDisplaySources.SPEED.get(), "0");
        expect(helper, link, COIDisplaySources.BURN.get(), "60");
        expect(helper, link, COIDisplaySources.ALARM.get(), "1");
        expect(helper, link, COIDisplaySources.RESERVE.get(), "2");
        core.triggerMeltdown(world);
        expect(helper, link, COIDisplaySources.RESERVE.get(), "0");
        expect(helper, link, COIDisplaySources.BURN.get(), "0");
        expect(helper, link, COIDisplaySources.FUEL.get(), "0");
        expect(helper, link, COIDisplaySources.ALARM.get(), "1");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "workshop_display")
    public static void condenserReadsOnlyTheCurrentlyAttachedCore(GameTestHelper helper) {
        var core = ReactorRig.place(helper, true);
        var mount = core.getBlockState();
        var roof = ReactorRig.TANK.above(2);
        helper.setBlock(roof, COIBlocks.CONDENSER.getDefaultState());
        var link = connect(helper, roof);
        var source = COIDisplaySources.RESERVE.get();
        ReactorRig.charge(core, 5, 4000);
        core.tickReactor(helper.getLevel());
        int before = core.condensate();
        expect(helper, link, source, "4");
        helper.assertValueEqual(core.condensate(), before, "read without draining the roof outlet");
        helper.assertValueEqual(core.fuelCount(), 5, "read without extracting fuel");

        helper.setBlock(ReactorRig.CORE, Blocks.AIR);
        expect(helper, link, source, "");
        helper.setBlock(ReactorRig.CORE, mount);
        PowerCoreBlockEntity replacement = helper.getBlockEntity(ReactorRig.CORE);
        ReactorRig.charge(replacement, 9, 4000);
        replacement.tickReactor(helper.getLevel());
        expect(helper, link, source, "8");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "workshop_display")
    public static void filterSignRefreshesAndKeepsItsLabelThroughReload(GameTestHelper helper) {
        helper.setBlock(MACHINE, COIBlocks.DUST_FILTER.getDefaultState());
        DustFilterBlockEntity filter = helper.getBlockEntity(MACHINE);
        var link = connect(helper, MACHINE);
        link.getSourceConfig().putString("Label", "Mesh");
        expect(helper, link, COIDisplaySources.SIEVE.get(), "Mesh 0");
        var registry = helper.getLevel().registryAccess();
        var saved = link.saveWithoutMetadata(registry);
        link.activeSource = null;
        link.loadWithComponents(saved, registry);
        helper.assertTrue(link.activeSource == COIDisplaySources.SIEVE.get(), "persisted source id");
        filter.insertSieve(COIBlocks.ALLOY_SIEVE.asStack());
        filter.acceptCapturedDust(1);
        helper.runAfterDelay(25, () -> {
            helper.assertValueEqual(line(helper), "Mesh 1499", "passive refresh on a real sign");
            filter.removeSieve();
        });
        helper.runAfterDelay(50, () -> {
            helper.assertValueEqual(line(helper), "Mesh 0", "no stale durability");
            helper.setBlock(MACHINE, COIBlocks.DUST_METER.getDefaultState());
            link.updateGatheredData();
            helper.assertTrue(link.activeSource == null, "Create detaches the incompatible source");
            helper.succeed();
        });
    }

    @GameTest(template = "test_workshop", batch = "workshop_display")
    public static void coolerReportsOnlyTheActiveTier(GameTestHelper helper) {
        for (var block : List.of(COIBlocks.COOLING_CHAMBER, COIBlocks.SUPER_COOLING_CHAMBER)) {
            helper.setBlock(MACHINE, block.getDefaultState());
            CoolingChamberBlockEntity cooler = helper.getBlockEntity(MACHINE);
            var link = connect(helper, MACHINE);
            expect(helper, link, COIDisplaySources.COOLING.get(), "0");
            cooler.feed(Items.SNOWBALL.getDefaultInstance(), false);
            expect(helper, link, COIDisplaySources.COOLING.get(), "10");
            cooler.feed(Items.BLUE_ICE.getDefaultInstance(), false);
            expect(helper, link, COIDisplaySources.COOLING.get(), "300");
            var registry = helper.getLevel().registryAccess();
            var state = cooler.saveWithoutMetadata(registry);
            state.putInt("SuperTicks", 1);
            cooler.loadWithComponents(state, registry);
            expect(helper, link, COIDisplaySources.COOLING.get(), "1");
            cooler.tick();
            expect(helper, link, COIDisplaySources.COOLING.get(), "10");
        }
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "workshop_display")
    public static void dustAndProcessSieveSourcesReadWithoutConsuming(GameTestHelper helper) {
        var level = helper.getLevel();
        helper.setBlock(MACHINE, COIBlocks.DUST_METER.getDefaultState());
        DustMeterBlockEntity meter = helper.getBlockEntity(MACHINE);
        var link = connect(helper, MACHINE);
        var chunk = WorldSpace.toDustChunk(level, helper.absolutePos(MACHINE));
        OriginiumDustManager.setDust(level, chunk, 1717, DustReason.DEBUG);
        meter.refreshFromServer();
        expect(helper, link, COIDisplaySources.DUST.get(), "1717");
        helper.assertValueEqual(OriginiumDustManager.getDust(level, chunk), 1717, "read only");
        OriginiumDustManager.clearDust(level, chunk, DustReason.DEBUG);

        helper.setBlock(MACHINE.west(), AllBlocks.BASIN.getDefaultState());
        for (var block : List.of(COIBlocks.DUST_SIEVE, COIBlocks.ALLOY_SIEVE)) {
            helper.setBlock(MACHINE, block.getDefaultState().setValue(BlockStateProperties.FACING, Direction.EAST));
            ProcessSieveBlockEntity sieve = helper.getBlockEntity(MACHINE);
            sieve.acceptCapturedDust(7);
            expect(helper, link, COIDisplaySources.SIEVE.get(), Integer.toString(sieve.sieveKind().durability() - 1));
            helper.assertValueEqual(sieve.byproductStored(), 7, "link cannot collect dust");
        }
        helper.succeed();
    }

    private static DisplayLinkBlockEntity connect(GameTestHelper helper, BlockPos source) {
        helper.setBlock(SIGN.below(), Blocks.STONE);
        helper.setBlock(SIGN, Blocks.OAK_SIGN);
        helper.setBlock(source.south(), AllBlocks.DISPLAY_LINK.getDefaultState()
                .setValue(DisplayLinkBlock.FACING, Direction.SOUTH));
        DisplayLinkBlockEntity link = helper.getBlockEntity(source.south());
        link.target(helper.absolutePos(SIGN));
        link.targetLine = 1;
        return link;
    }

    private static void expect(GameTestHelper helper, DisplayLinkBlockEntity link, DisplaySource source, String expected) {
        var sources = DisplaySource.getAll(helper.getLevel(), link.getSourcePosition());
        helper.assertTrue(sources.contains(source), "display source registered on the selected machine");
        link.activeSource = source;
        link.updateGatheredData();
        helper.assertValueEqual(line(helper), expected, "Create sign target");
    }

    private static String line(GameTestHelper helper) {
        SignBlockEntity sign = helper.getBlockEntity(SIGN);
        return sign.getFrontText().getMessage(1, false).getString();
    }
}
