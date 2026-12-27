package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.index.COITags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;

/** New terrain has only geodes. Already generated ore must remain mineable in existing saves. */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class WorldGenGameTests {

    private WorldGenGameTests() {}

    @GameTest(template = "empty", batch = "worldgen")
    public static void oreVeinsAreNotInAnyGenerationStage(GameTestHelper helper) {
        var registries = helper.getLevel().registryAccess();
        for (String name : List.of("raw_originium_ore", "deepslate_raw_originium_ore")) {
            var feature = ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, name);
            var modifier = feature.withPrefix("add_");
            helper.assertFalse(registries.registryOrThrow(Registries.CONFIGURED_FEATURE).containsKey(feature),
                    "no configured ore " + name);
            helper.assertFalse(registries.registryOrThrow(Registries.PLACED_FEATURE).containsKey(feature),
                    "no placed ore " + name);
            helper.assertFalse(registries.registryOrThrow(NeoForgeRegistries.Keys.BIOME_MODIFIERS).containsKey(modifier),
                    "no ore biome modifier " + name);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "worldgen")
    public static void oreBlocksKeepRawOriginiumItemId(GameTestHelper helper) {
        helper.assertTrue(COIItems.RAW_ORIGINIUM.get() != Items.AIR, "raw_originium item");
        helper.assertTrue(COIBlocks.RAW_ORIGINIUM_ORE.get() != Blocks.AIR, "stone ore");
        helper.assertTrue(COIBlocks.DEEPSLATE_RAW_ORIGINIUM_ORE.get() != Blocks.AIR, "deepslate ore");
        helper.assertTrue(
                COIBlocks.RAW_ORIGINIUM_ORE.asItem() != COIItems.RAW_ORIGINIUM.get(),
                "ore block is a new id, not a rename of raw_originium"
        );
        helper.assertTrue(
                COIBlocks.RAW_ORIGINIUM_ORE.getId().getPath().equals("raw_originium_ore"),
                "stone ore path"
        );
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "worldgen")
    public static void oreIsMineableWithIronPickaxe(GameTestHelper helper) {
        BlockState stoneOre = COIBlocks.RAW_ORIGINIUM_ORE.getDefaultState();
        BlockState deepOre = COIBlocks.DEEPSLATE_RAW_ORIGINIUM_ORE.getDefaultState();
        helper.assertTrue(stoneOre.is(BlockTags.MINEABLE_WITH_PICKAXE), "stone mineable/pickaxe");
        helper.assertTrue(deepOre.is(BlockTags.MINEABLE_WITH_PICKAXE), "deepslate mineable/pickaxe");
        helper.assertTrue(stoneOre.is(BlockTags.NEEDS_IRON_TOOL), "stone needs iron");
        helper.assertTrue(deepOre.is(BlockTags.NEEDS_IRON_TOOL), "deepslate needs iron");
        helper.assertTrue(stoneOre.is(COITags.Blocks.RAW_ORIGINIUM_ORES), "mod ore tag");
        helper.assertTrue(stoneOre.is(Tags.Blocks.ORES), "c:ores");
        helper.assertTrue(new ItemStack(Items.IRON_PICKAXE).isCorrectToolForDrops(stoneOre), "iron harvests");
        helper.assertFalse(new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(stoneOre), "stone cannot harvest");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "worldgen")
    public static void miningDropsRawOriginium(GameTestHelper helper) {
        ItemStack iron = new ItemStack(Items.IRON_PICKAXE);
        List<ItemStack> stoneDrops = Block.getDrops(
                COIBlocks.RAW_ORIGINIUM_ORE.getDefaultState(),
                helper.getLevel(),
                helper.absolutePos(new BlockPos(1, 1, 1)),
                null,
                null,
                iron
        );
        List<ItemStack> deepDrops = Block.getDrops(
                COIBlocks.DEEPSLATE_RAW_ORIGINIUM_ORE.getDefaultState(),
                helper.getLevel(),
                helper.absolutePos(new BlockPos(1, 1, 1)),
                null,
                null,
                iron
        );
        helper.assertValueEqual(count(stoneDrops, COIItems.RAW_ORIGINIUM.get()), 1, "stone ore -> raw");
        helper.assertValueEqual(count(deepDrops, COIItems.RAW_ORIGINIUM.get()), 1, "deepslate ore -> raw");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "worldgen")
    public static void silkTouchKeepsOreBlock(GameTestHelper helper) {
        ItemStack silk = new ItemStack(Items.IRON_PICKAXE);
        silk.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
                .getOrThrow(Enchantments.SILK_TOUCH), 1);
        List<ItemStack> drops = Block.getDrops(
                COIBlocks.RAW_ORIGINIUM_ORE.getDefaultState(),
                helper.getLevel(),
                helper.absolutePos(new BlockPos(1, 1, 1)),
                null,
                null,
                silk
        );
        helper.assertValueEqual(count(drops, COIBlocks.RAW_ORIGINIUM_ORE.asItem()), 1, "silk -> ore block");
        helper.assertValueEqual(count(drops, COIItems.RAW_ORIGINIUM.get()), 0, "silk does not drop raw");
        helper.succeed();
    }

    private static int count(List<ItemStack> drops, net.minecraft.world.item.Item item) {
        int total = 0;
        for (ItemStack stack : drops) {
            if (stack.is(item)) {
                total += stack.getCount();
            }
        }
        return total;
    }
}
