package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.block.DustFilterBlockEntity;
import com.mealuet.create_originium_industry.block.ProcessSieveBlockEntity;
import com.mealuet.create_originium_industry.core.oridust.SieveKind;
import com.mealuet.create_originium_industry.index.COIBlockEntityTypes;
import com.mealuet.create_originium_industry.index.COIBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class WorkshopSyncGameTests {
    private WorkshopSyncGameTests() {}

    @GameTest(template = "empty", batch = "workshop")
    public static void gogglesSeeInsertWearRemovalAndExpiry(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess();
        var type = COIBlockEntityTypes.DUST_FILTER.get();
        var state = COIBlocks.DUST_FILTER.getDefaultState();
        var copy = new DustFilterBlockEntity(type, BlockPos.ZERO, state);
        // A second instance receives only the updates requested by the first.
        var source = new DustFilterBlockEntity(type, BlockPos.ZERO, state) {
            @Override public void sendData() {
                copy.readClient(getUpdateTag(registry), registry);
            }
        };
        source.insertSieve(COIBlocks.ALLOY_SIEVE.asStack());
        helper.assertTrue(copy.hasSieve(), "goggles see insertion before rotation");
        helper.assertValueEqual(copy.sieveKind(), SieveKind.ALLOY, "alloy insert");
        source.setSpeed(64);
        helper.assertValueEqual(source.absorptionPerCycle(), 5, "loaded filter at reference speed");
        source.acceptCapturedDust(5);
        helper.assertValueEqual(copy.sieveDurability(), 1499, "one capture");
        source.removeSieve();
        helper.assertFalse(copy.hasSieve(), "goggles see ejection");
        helper.assertValueEqual(source.absorptionPerCycle(), 0, "empty spinning filter");
        source.insertSieve(COIBlocks.DUST_SIEVE.asStack());
        CompoundTag last = source.getUpdateTag(registry);
        last.putInt("SieveDurability", 1);
        source.readClient(last, registry);
        source.acceptCapturedDust(1);
        helper.assertFalse(copy.hasSieve(), "goggles see expiry");
        helper.assertValueEqual(source.absorptionPerCycle(), 0, "expired filter");
        helper.assertValueEqual(copy.sieveDurability(), 0, "no remaining cycles");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "workshop")
    public static void placedSieveAndChamberBroadcastWear(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess();
        var sieveType = COIBlockEntityTypes.PROCESS_SIEVE.get();
        var sieveState = COIBlocks.DUST_SIEVE.getDefaultState();
        var sieveCopy = new ProcessSieveBlockEntity(sieveType, BlockPos.ZERO, sieveState);
        var sieve = new ProcessSieveBlockEntity(sieveType, BlockPos.ZERO, sieveState) {
            @Override public void sendData() {
                sieveCopy.readClient(getUpdateTag(registry), registry);
            }
        };
        sieve.acceptCapturedDust(4);
        helper.assertValueEqual(sieveCopy.durability(), 499, "sieve wear");

        var chamberType = COIBlockEntityTypes.COOLING_CHAMBER.get();
        var chamberState = COIBlocks.SUPER_COOLING_CHAMBER.getDefaultState();
        var chamberCopy = new CoolingChamberBlockEntity(chamberType, BlockPos.ZERO, chamberState);
        var chamber = new CoolingChamberBlockEntity(chamberType, BlockPos.ZERO, chamberState) {
            @Override public void sendData() {
                chamberCopy.readClient(getUpdateTag(registry), registry);
            }
        };
        chamber.feed(net.minecraft.world.item.Items.ICE.getDefaultInstance(), false);
        helper.assertValueEqual(chamberCopy.remainingTicks(), 1200, "ordinary cooling time");
        chamber.feed(net.minecraft.world.item.Items.BLUE_ICE.getDefaultInstance(), false);
        helper.assertValueEqual(chamberCopy.remainingTicks(), 6000, "supercooling takes priority");
        helper.succeed();
    }
}
