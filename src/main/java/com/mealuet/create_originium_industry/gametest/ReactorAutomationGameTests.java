package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.PowerCoreBlockEntity;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.funnel.AbstractFunnelBlock;
import com.simibubi.create.content.logistics.funnel.FunnelBlock;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.UUID;

import static com.mealuet.create_originium_industry.gametest.ReactorRig.*;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class ReactorAutomationGameTests {
    private ReactorAutomationGameTests() {}

    @GameTest(template = "test_workshop", batch = "reactor_automation")
    public static void hopperStocksColdReactorWhileSignalHoldsIgnition(GameTestHelper helper) {
        var core = place(helper, true);
        charge(core, 0, 4000);
        helper.setBlock(CORE.south(), Blocks.REDSTONE_BLOCK);
        helper.setBlock(CORE.above(), Blocks.HOPPER);
        HopperBlockEntity hopper = helper.getBlockEntity(CORE.above());
        hopper.setItem(0, Items.COAL.getDefaultInstance());
        hopper.setItem(1, COIItems.PUREST_ORIGINIUM.asStack(2));
        helper.runAfterDelay(25, () -> {
            helper.assertValueEqual(core.fuelCount(), 2, "fed from real hopper");
            helper.assertTrue(hopper.getItem(0).is(Items.COAL) && hopper.getItem(1).isEmpty(), "only Purest");
            helper.assertFalse(core.isRunning() || core.isGenerating(), "signal holds ignition");
            helper.assertValueEqual(progress(core), 0, "fuel intact");
            helper.assertValueEqual(tank(helper).getFluidAmount(), 4000, "no fluid spent");
            helper.assertTrue(core.shell() != null, "vessel remains assembled");
            helper.setBlock(CORE.south(), Blocks.AIR);
        });
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(core.isGenerating() && progress(core) > 0, "signal released");
            helper.assertTrue(shaft(helper).getGeneratedSpeed() != 0, "shaft turns");
            helper.succeed();
        });
    }

    @GameTest(template = "test_workshop", batch = "reactor_automation")
    public static void createFunnelFeedsFromTheSideWithoutTakingTheRodGap(GameTestHelper helper) {
        var core = place(helper, true);
        charge(core, 0, 4000);
        var side = CORE.south();
        helper.setBlock(side, AllBlocks.ANDESITE_FUNNEL.getDefaultState()
                .setValue(FunnelBlock.FACING, Direction.SOUTH).setValue(FunnelBlock.EXTRACTING, false));
        helper.runAfterDelay(8, () -> {
            var level = helper.getLevel();
            var pos = helper.absolutePos(side);
            var stock = COIItems.PUREST_ORIGINIUM.asStack(3);
            helper.assertValueEqual(AbstractFunnelBlock.tryInsert(level, pos, stock, true).getCount(), 2, "preview");
            helper.assertValueEqual(core.fuelCount(), 0, "simulated insertion");
            helper.assertValueEqual(AbstractFunnelBlock.tryInsert(level, pos, stock, false).getCount(), 2, "one delivered");
            helper.assertValueEqual(core.fuelCount(), 1, "hopper and funnel share the intake");
        });
        helper.runAfterDelay(14, () -> {
            helper.assertTrue(core.isGenerating(), "funnel leaves drive unobstructed");
            helper.succeed();
        });
    }

    @GameTest(template = "test_workshop", batch = "reactor_automation")
    public static void simulatedFuelNeverMutatesOrExceedsTheSharedLimit(GameTestHelper helper) {
        var core = place(helper, true);
        charge(core, 63, 4000);
        var feeder = feeder(helper);
        var stack = COIItems.PUREST_ORIGINIUM.asStack(4);
        helper.assertFalse(feeder.isItemValid(0, Items.COAL.getDefaultInstance()), "no ordinary fuel");
        helper.assertValueEqual(feeder.insertItem(0, stack, true).getCount(), 3, "preview accepts one");
        helper.assertValueEqual(core.fuelCount(), 63, "preview does not reserve a slot");
        helper.assertValueEqual(feeder.insertItem(0, stack, false).getCount(), 3, "one item committed");
        helper.assertValueEqual(feeder.insertItem(0, stack, true).getCount(), 4, "full preview");
        helper.assertValueEqual(feeder.insertItem(0, stack, false).getCount(), 4, "full refusal");
        helper.assertFalse(core.insertFuel(stack, false), "manual and automated limit is shared");
        helper.assertValueEqual(stack.getCount(), 4, "caller keeps original stack");
        helper.assertValueEqual(core.fuelCount(), 64, "no overflow");
        helper.assertTrue(feeder.extractItem(0, 64, false).isEmpty(), "feed port is input only");
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK,
                core.getBlockPos(), Direction.NORTH) == core.fluidHandler(), "pipe connection preserved");
        helper.setBlock(CORE, Blocks.AIR);
        helper.assertValueEqual(feeder.insertItem(0, stack, false).getCount(), 4, "discard old connection");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "reactor_automation")
    public static void stopAtBoundaryAndResumeWithoutSkippingFuel(GameTestHelper helper) {
        var world = helper.getLevel();
        var core = place(helper, true);
        charge(core, 3, 4000);
        core.tickReactor(world);
        helper.assertTrue(core.isGenerating(), "burn started");
        // Fast-forward only the fuel counter, keeping the real tank, drive and cooling loop.
        int period = COIConfig.reactorFuelTicksPerItem();
        var state = core.saveWithoutMetadata(world.registryAccess());
        state.putInt("FuelTicks", period - 2);
        core.loadWithComponents(state, world.registryAccess());
        helper.setBlock(CORE.south(), Blocks.REDSTONE_BLOCK);
        core.tickReactor(world);
        helper.assertTrue(core.isGenerating(), "existing burn continues even after a save");
        helper.assertValueEqual(progress(core), period - 1, "penultimate tick");
        helper.assertValueEqual(core.burnSeconds(), 1, "round the last partial second up");
        helper.assertValueEqual(core.getUpdateTag(world.registryAccess()).getInt("BurnSeconds"), 1, "synced seconds");
        helper.assertFalse(core.saveWithoutMetadata(world.registryAccess()).contains("BurnSeconds"), "derived field");
        core.tickReactor(world);
        helper.assertFalse(core.isRunning() || core.isGenerating(), "no extra tick at charge boundary");
        helper.assertValueEqual(core.fuelCount(), 2, "one complete burn");
        helper.assertValueEqual(shaft(helper).getGeneratedSpeed(), 0f, "no phantom drive");
        helper.assertValueEqual(core.comparatorSignal(), 0, "no residual stability signal");
        core.tickReactor(world);
        helper.assertValueEqual(progress(core), 0, "no second ignition");
        helper.assertValueEqual(core.burnSeconds(), 0, "no countdown while held");
        helper.assertTrue(core.snapshot().heat() == 0, "cold");
        helper.setBlock(CORE.south(), Blocks.AIR);
        core.tickReactor(world);
        helper.assertTrue(core.isGenerating(), "next charge starts");
        helper.assertValueEqual(progress(core), 1, "new burn begins at one");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "reactor_automation")
    public static void redstoneCannotQuenchAnUncooledCharge(GameTestHelper helper) {
        var core = place(helper, true);
        charge(core, 2, 4000);
        var world = helper.getLevel();
        core.tickReactor(world);
        helper.setBlock(CORE.south(), Blocks.REDSTONE_BLOCK);
        helper.setBlock(COOLER, Blocks.AIR);
        core.tickReactor(world);
        helper.assertTrue(core.isRunning() && !core.isGenerating(), "hot with stopped shaft");
        helper.assertTrue(core.instability() > 0 && core.snapshot().heat() > 0, "heat and risk remain");
        helper.assertValueEqual(progress(core), 2, "still burning");
        helper.assertTrue(core.extractFuel().is(COIItems.PUREST_ORIGINIUM.get()), "take spare");
        helper.assertTrue(core.extractFuel().isEmpty(), "quenching does not refund a burning charge");
        helper.assertFalse(core.isRunning(), "manual quench still works");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "reactor_automation")
    public static void hopperAndMechanicalHandCannotClearAMeltdown(GameTestHelper helper) {
        var core = place(helper, true);
        charge(core, 0, 4000);
        var world = helper.getLevel();
        var stack = COIItems.PUREST_ORIGINIUM.asStack(2);
        var hand = new FakePlayer(world, new GameProfile(UUID.randomUUID(), "coi-deployer"));
        hand.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
        helper.useBlock(CORE, hand);
        helper.assertValueEqual(core.fuelCount(), 1, "mechanical hand can normally feed");
        helper.assertValueEqual(hand.getMainHandItem().getCount(), 1, "one consumed");
        var automated = feeder(helper);
        core.triggerMeltdown(world);
        helper.assertTrue(core.shutdown(), "tripped");
        helper.assertValueEqual(automated.insertItem(0, stack, true).getCount(), 2, "blocked preview");
        helper.assertValueEqual(automated.insertItem(0, stack, false).getCount(), 2, "blocked hopper");
        helper.useBlock(CORE, hand);
        helper.assertTrue(core.shutdown() && core.fuelCount() == 0, "mechanical hand cannot reset");
        helper.assertValueEqual(hand.getMainHandItem().getCount(), 1, "no consumption");
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack.copy());
        helper.useBlock(CORE, player);
        helper.assertFalse(core.shutdown(), "player acknowledged trip");
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "manual charge consumed");
        helper.assertValueEqual(automated.insertItem(0, stack, false).getCount(), 1, "automation restored");
        helper.assertValueEqual(core.fuelCount(), 2, "one hand and one hopper item");
        helper.succeed();
    }

    private static int progress(PowerCoreBlockEntity core) {
        return core.saveWithoutMetadata(core.getLevel().registryAccess()).getInt("FuelTicks");
    }

    private static IItemHandler feeder(GameTestHelper helper) {
        return helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(CORE), Direction.NORTH);
    }
}
