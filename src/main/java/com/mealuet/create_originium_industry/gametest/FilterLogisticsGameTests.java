package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.DustFilterBlockEntity;
import com.mealuet.create_originium_industry.block.ProcessSieveBlockEntity;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.SieveKind;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIItems;
import com.simibubi.create.AllBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class FilterLogisticsGameTests {
    private static final BlockPos FILTER = new BlockPos(4, 2, 4);

    private FilterLogisticsGameTests() {}

    @GameTest(template = "test_workshop", batch = "filter_logistics")
    public static void intakeOnlyAcceptsOneUsableInsert(GameTestHelper helper) {
        var filter = placeFilter(helper);
        var input = intake(helper);
        var stock = new ItemStack(SieveKind.ALLOY.item(), 4);
        var broken = COIBlocks.DUST_SIEVE.asStack();
        SieveKind.STANDARD.pack(broken, 0, 0);
        helper.assertFalse(input.isItemValid(0, new ItemStack(Items.IRON_INGOT)), "reject non-sieve");
        helper.assertFalse(input.isItemValid(0, broken), "do not route worn-out inserts");
        helper.assertFalse(input.insertItem(0, broken, false).isEmpty(), "reject spent insert");
        helper.assertValueEqual(input.insertItem(0, stock, true).getCount(), 3, "preview one");
        helper.assertFalse(filter.hasSieve(), "preview leaves slot open");
        helper.assertValueEqual(input.insertItem(0, stock, false).getCount(), 3, "accept one");
        helper.assertValueEqual(stock.getCount(), 4, "caller's stock untouched");
        helper.assertValueEqual(input.insertItem(0, stock, false).getCount(), 4, "cannot overwrite");
        helper.assertTrue(input.extractItem(0, 1, false).isEmpty(), "hopper can't steal insert");
        filter.acceptCapturedDust(17);
        var loose = filter.removeSieve();
        helper.assertTrue(loose.is(SieveKind.ALLOY.item()), "grade retained");
        helper.assertValueEqual(SieveKind.ALLOY.remaining(loose), SieveKind.ALLOY.durability() - 1, "wear retained");
        filter.insertSieve(loose);
        helper.assertValueEqual(filter.sieveDurability(), SieveKind.ALLOY.durability() - 1, "no free repair");
        helper.assertValueEqual(filter.byproductStored(), 17, "residue stays in the machine");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "filter_logistics")
    public static void comparatorTracksWearAndHopperRefillsOnlyOnBreak(GameTestHelper helper) {
        var filter = placeFilter(helper);
        var reader = FILTER.south();
        helper.setBlock(reader.below(), Blocks.STONE);
        helper.setBlock(reader, Blocks.COMPARATOR.defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        var last = COIBlocks.DUST_SIEVE.asStack();
        SieveKind.STANDARD.pack(last, 1, 0);
        filter.insertSieve(last);
        helper.runAfterDelay(5, () -> {
            helper.assertValueEqual(signal(helper, reader), 1, "last use still visible");
            filter.acceptCapturedDust(1);
        });
        helper.runAfterDelay(10, () -> {
            helper.assertValueEqual(signal(helper, reader), 0, "empty reads zero");
            helper.setBlock(FILTER.above(), Blocks.HOPPER);
            HopperBlockEntity hopper = helper.getBlockEntity(FILTER.above());
            hopper.setItem(0, new ItemStack(SieveKind.ALLOY.item(), 3));
        });
        helper.runAfterDelay(32, () -> {
            HopperBlockEntity hopper = helper.getBlockEntity(FILTER.above());
            helper.assertValueEqual(hopper.getItem(0).getCount(), 2, "one hopper transfer across several ticks");
            helper.assertValueEqual(filter.sieveKind(), SieveKind.ALLOY, "replacement fitted");
            helper.assertValueEqual(signal(helper, reader), 15, "new insert fully charged");
            helper.assertValueEqual(filter.byproductStored(), 1, "last cycle retained");
            helper.succeed();
        });
    }

    @GameTest(template = "test_workshop", batch = "filter_logistics")
    public static void barrelTakesOnlyWhatFitsAndRemainderDrops(GameTestHelper helper) {
        var barrel = placeBarrel(helper);
        var filter = placeFilter(helper);
        filter.insertSieve(COIBlocks.DUST_SIEVE.asStack());
        int cost = COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get();
        filter.acceptCapturedDust(130 * cost + 7);
        helper.assertValueEqual(barrel.countItem(COIItems.ORIGINIUM_DUST.get()), 130, "multiple complete stacks");
        for (int i = 1; i < barrel.getContainerSize(); i++) barrel.setItem(i, new ItemStack(Items.COBBLESTONE, 64));
        barrel.setItem(0, new ItemStack(COIItems.ORIGINIUM_DUST.get(), 63));
        filter.acceptCapturedDust(3 * cost);
        helper.assertValueEqual(barrel.getItem(0).getCount(), 64, "last space filled");
        helper.assertValueEqual(looseDust(helper), 2, "only excess on the ground");
        helper.assertValueEqual(filter.byproductStored(), 7, "fraction still in filter");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "filter_logistics")
    public static void dismantlingSeparatesTheSieveAndMachineResidue(GameTestHelper helper) {
        var filter = placeFilter(helper);
        filter.insertSieve(COIBlocks.ALLOY_SIEVE.asStack());
        filter.acceptCapturedDust(31);
        var drops = drops(helper);
        helper.assertValueEqual(drops.size(), 2, "one machine and one insert");
        var machine = drops.stream().filter(item -> item.is(COIBlocks.DUST_FILTER.asItem())).findFirst().orElseThrow();
        var sieve = drops.stream().filter(item -> item.is(SieveKind.ALLOY.item())).findFirst().orElseThrow();
        helper.setBlock(FILTER, Blocks.AIR);
        var placed = placeFilter(helper);
        restore(helper, machine);
        helper.assertFalse(placed.hasSieve(), "no hidden second insert");
        helper.assertValueEqual(placed.byproductStored(), 31, "buffer survives the move");
        placed.insertSieve(sieve);
        helper.assertValueEqual(placed.sieveDurability(), SieveKind.ALLOY.durability() - 1, "worn insert");
        helper.assertValueEqual(placed.byproductStored(), 31, "residue carried exactly once");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "filter_logistics")
    public static void processSieveKeepsItsWearAndDustAcrossBothUses(GameTestHelper helper) {
        var barrel = placeBarrel(helper);
        int cost = COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get();
        helper.setBlock(FILTER.west(), AllBlocks.BASIN.getDefaultState());
        var state = COIBlocks.DUST_SIEVE.getDefaultState().setValue(BlockStateProperties.FACING, Direction.EAST);
        helper.setBlock(FILTER, state);
        ProcessSieveBlockEntity sieve = helper.getBlockEntity(FILTER);
        sieve.acceptCapturedDust(2 * cost - 1);
        helper.assertValueEqual(barrel.getItem(0).getCount(), 1, "side attachment collects below");
        var drop = drops(helper).getFirst();
        helper.setBlock(FILTER, Blocks.AIR);
        helper.setBlock(FILTER, state);
        restore(helper, drop);
        ProcessSieveBlockEntity restored = helper.getBlockEntity(FILTER);
        helper.assertValueEqual(restored.durability(), SieveKind.STANDARD.durability() - 1, "attachment wear");
        helper.assertValueEqual(restored.byproductStored(), cost - 1, "attachment fraction");
        var insert = drops(helper).getFirst();
        helper.setBlock(FILTER, Blocks.AIR);
        var filter = placeFilter(helper);
        filter.insertSieve(COIBlocks.DUST_SIEVE.asStack());
        filter.acceptCapturedDust(3);
        filter.removeSieve();
        var input = intake(helper);
        helper.assertTrue(input.insertItem(0, insert, true).isEmpty(), "transfer preview");
        helper.assertValueEqual(barrel.getItem(0).getCount(), 1, "simulated merge produces nothing");
        helper.assertTrue(input.insertItem(0, insert, false).isEmpty(), "transfer");
        helper.assertValueEqual(barrel.getItem(0).getCount(), 2, "combined buffer paid once");
        helper.assertValueEqual(filter.byproductStored(), 2, "new fraction");
        helper.assertValueEqual(filter.sieveDurability(), restored.durability(), "same wear on either machine");
        helper.succeed();
    }

    @GameTest(template = "test_workshop", batch = "filter_logistics")
    public static void sieveNeverRecyclesIntoItsOwnBasin(GameTestHelper helper) {
        helper.setBlock(FILTER.below(), AllBlocks.BASIN.getDefaultState());
        helper.setBlock(FILTER, COIBlocks.DUST_SIEVE.getDefaultState()
                .setValue(BlockStateProperties.FACING, Direction.UP));
        ProcessSieveBlockEntity sieve = helper.getBlockEntity(FILTER);
        sieve.acceptCapturedDust(COIConfig.FILTER_BYPRODUCT_DUST_PER_ITEM.get());
        helper.assertValueEqual(looseDust(helper), 1, "full output leaves the recipe input alone");
        helper.succeed();
    }

    private static DustFilterBlockEntity placeFilter(GameTestHelper helper) {
        helper.setBlock(FILTER, COIBlocks.DUST_FILTER.getDefaultState());
        return helper.getBlockEntity(FILTER);
    }

    private static BarrelBlockEntity placeBarrel(GameTestHelper helper) {
        helper.setBlock(FILTER.below(), Blocks.BARREL);
        return helper.getBlockEntity(FILTER.below());
    }

    private static IItemHandler intake(GameTestHelper helper) {
        return helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(FILTER), Direction.UP);
    }

    private static int signal(GameTestHelper helper, BlockPos pos) {
        return helper.getBlockState(pos).getSignal(helper.getLevel(), helper.absolutePos(pos), Direction.NORTH);
    }

    private static List<ItemStack> drops(GameTestHelper helper) {
        return Block.getDrops(helper.getBlockState(FILTER), helper.getLevel(), helper.absolutePos(FILTER),
                helper.getBlockEntity(FILTER));
    }

    private static void restore(GameTestHelper helper, ItemStack item) {
        helper.assertTrue(BlockItem.updateCustomBlockEntityTag(helper.getLevel(), null, helper.absolutePos(FILTER), item),
                "vanilla block placement restores stored data");
    }

    private static int looseDust(GameTestHelper helper) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(FILTER)).inflate(2))
                .stream().map(ItemEntity::getItem).filter(stack -> stack.is(COIItems.ORIGINIUM_DUST.get()))
                .mapToInt(ItemStack::getCount).sum();
    }
}
