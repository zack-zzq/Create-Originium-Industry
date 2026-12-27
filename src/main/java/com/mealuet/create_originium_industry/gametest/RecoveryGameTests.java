package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.core.purest.BasinProcessRequirements;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class RecoveryGameTests {
    private RecoveryGameTests() {}

    @GameTest(template = "test_workshop", batch = "condensate")
    public static void selectedRecipeConsumesExactlyOneBatch(GameTestHelper helper) {
        checkProduct(helper, Items.SUGAR, 25);
        checkProduct(helper, Items.REDSTONE, 25);
        checkProduct(helper, Items.LAPIS_LAZULI, 25);
        checkProduct(helper, Items.COAL_BLOCK, 400);
        checkProduct(helper, AllItems.BLAZE_CAKE.get(), 500);
        checkProduct(helper, COIBlocks.DUST_SIEVE.get().asItem(), 500);
        checkProduct(helper, Items.BLUE_ICE, 300);
        helper.succeed();
    }

    private static void checkProduct(GameTestHelper helper, Item item, int cost) {
        var level = helper.getLevel();
        var id = ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID,
                "mixing/recovery/" + BuiltInRegistries.ITEM.getKey(item).getPath());
        var recipe = level.getRecipeManager().byKey(id).orElseThrow().value();
        var pos = new BlockPos(2, 1, 2);
        helper.setBlock(pos, AllBlocks.BASIN.getDefaultState());
        BasinBlockEntity basin = helper.getBlockEntity(pos);
        var input = basin.inputTank.getCapability();
        Fluid fluid = COIFluids.REACTOR_CONDENSATE.getSource();
        input.fill(new FluidStack(fluid, cost), IFluidHandler.FluidAction.EXECUTE);
        helper.assertFalse(BasinProcessRequirements.matches(basin, recipe), "empty filter " + id);
        basin.getFilter().setFilter(item.getDefaultInstance());
        if (item == Items.BLUE_ICE) {
            helper.assertFalse(BasinRecipe.match(basin, recipe), "blue ice needs water");
            input.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        }
        helper.assertTrue(BasinProcessRequirements.matches(basin, recipe) && BasinRecipe.match(basin, recipe),
                "correct selection " + id);
        basin.getFilter().setFilter(Items.STICK.getDefaultInstance());
        helper.assertFalse(BasinProcessRequirements.matches(basin, recipe), "stale recipe " + id);
        basin.getFilter().setFilter(item.getDefaultInstance());
        helper.assertTrue(BasinRecipe.apply(basin, recipe), "apply " + id);
        ItemStack result = basin.getOutputInventory().extractItem(0, 64, false);
        helper.assertTrue(result.is(item) && result.getCount() == 1, "single product " + id);
        helper.assertTrue(basin.inputTank.isEmpty() && !BasinRecipe.match(basin, recipe), "spent full dose " + id);
        helper.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR);
    }
}
