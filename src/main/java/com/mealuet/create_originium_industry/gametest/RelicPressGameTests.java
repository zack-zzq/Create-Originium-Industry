package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.item.Armament;
import com.mealuet.create_originium_industry.ponder.ForgePlan;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlock;
import com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlockEntity;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import net.createmod.catnip.math.Pointing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Map;

import static com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlock.POINTING;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

/** Real powered crafter walls. The last two inputs come straight from combat loot. */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class RelicPressGameTests {
    private RelicPressGameTests() {}

    private record Press(BlockPos base, Item weapon) {
        BlockPos cell(int x, int y) {
            return base.offset(x - 2, 4 - y, 0);
        }

        void build(GameTestHelper h) {
            h.setBlock(base.below(), Blocks.BARREL);
            for (int i = 0; i < 25; i++) {
                int x = i % 5;
                var direction = x < 2 ? Direction.EAST : x == 2 ? Direction.DOWN : Direction.WEST;
                var block = AllBlocks.MECHANICAL_CRAFTER.getDefaultState().setValue(HORIZONTAL_FACING, Direction.SOUTH);
                for (var arrow : Pointing.values()) {
                    var state = block.setValue(POINTING, arrow);
                    if (MechanicalCrafterBlock.getTargetDirection(state) == direction) h.setBlock(cell(x, i / 5), state);
                }
            }
            h.setBlock(base.west(3), AllBlocks.COGWHEEL.getDefaultState()
                    .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
            MachineDrive.power(h, base.west(3).north(), Direction.SOUTH, 128);
        }

        void load(GameTestHelper h, Player player, Map<Item, ItemStack> drops, boolean combat) {
            var level = h.getLevel();
            var key = BuiltInRegistries.ITEM.getKey(weapon).withPrefix("mechanical_crafting/");
            var recipe = (MechanicalCraftingRecipe) level.getRecipeManager().byKey(key).orElseThrow().value();
            h.assertTrue(output(h).isEmpty(), "no output until both drops are in place");
            for (int i = 0; i < 25; i++) {
                var part = recipe.getIngredients().get(i);
                var cell = cell(i % 5, i / 5);
                MechanicalCrafterBlockEntity crafter = h.getBlockEntity(cell);
                h.assertTrue(Math.abs(crafter.getSpeed()) == 128, "connected cog at " + cell);
                var stack = part.isEmpty() ? AllItems.CRAFTER_SLOT_COVER.asStack() : part.getItems()[0].copy();
                if (combat != drops.containsKey(stack.getItem())) continue;
                if (combat) stack = drops.remove(stack.getItem());
                var pos = h.absolutePos(cell);
                var hit = new BlockHitResult(pos.getCenter(), Direction.SOUTH, pos, false);
                player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                var result = level.getBlockState(pos).useItemOn(stack, level, player, InteractionHand.MAIN_HAND, hit);
                h.assertTrue(result.consumesAction() && player.getMainHandItem().isEmpty(), "hand load at " + cell);
            }
        }

        BarrelBlockEntity output(GameTestHelper h) {
            return h.getBlockEntity(base.below());
        }

        void verify(GameTestHelper h) {
            var stack = output(h).getItem(0);
            h.assertTrue(stack.is(weapon) && stack.getCount() == 1, "one weapon in output barrel, got " + stack);
            for (int i = 0; i < 25; i++) {
                MechanicalCrafterBlockEntity crafter = h.getBlockEntity(cell(i % 5, i / 5));
                h.assertTrue(crafter.getInventory().isEmpty(), "all inputs consumed");
            }
        }
    }

    @GameTest(template = "test_geode", batch = "relic_arms", timeoutTicks = 230)
    public static void everyArmamentAssemblesFromBothDemonstratedKills(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        // Independent walls in a 35 × 35 test plot, with a clear row behind each drive.
        for (Armament arm : Armament.values()) {
            int i = arm.ordinal();
            var base = new BlockPos(8 + 10 * (i % 3), 4, 5 + 5 * (i / 3));
            var press = new Press(base, COIItems.armament(arm).get());
            var drops = GuardianRelicGameTests.recoverDrops(h, player, ForgePlan.of(arm));
            press.build(h);
            h.runAfterDelay(12, () -> press.load(h, player, drops, false));
            h.runAfterDelay(42, () -> {
                press.load(h, player, drops, true);
                h.assertTrue(drops.isEmpty(), "used both recovered parts for " + arm);
            });
            h.runAfterDelay(196, () -> press.verify(h));
        }
        h.runAfterDelay(197, h::succeed);
    }

    @GameTest(template = "test_geode", batch = "relic_arms", timeoutTicks = 230)
    public static void fromFourGuardiansToTwoBarrels(GameTestHelper h) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        var drops = GuardianRelicGameTests.recoverDrops(h, player);
        var sea = new Press(new BlockPos(11, 4, 12), COIItems.WHALEFALL.get());
        var coast = new Press(new BlockPos(22, 4, 12), COIItems.DAYBREAK.get());
        sea.build(h);
        coast.build(h);
        h.runAfterDelay(12, () -> {
            sea.load(h, player, drops, false);
            coast.load(h, player, drops, false);
        });
        h.runAfterDelay(42, () -> {
            sea.load(h, player, drops, true);
            coast.load(h, player, drops, true);
            h.assertValueEqual(drops.keySet(), java.util.Set.of(COIItems.AEGIR_TRIM_FIN.get(),
                    COIItems.IBERIAN_ECHO_REED.get()), "all four specialist parts used");
        });
        h.runAfterDelay(196, () -> {
            sea.verify(h);
            coast.verify(h);
            h.succeed();
        });
    }
}
