package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.AegirAirGrateBlock;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CopperBulbBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class CoastalMaterialGameTests {
    private CoastalMaterialGameTests() {}

    @GameTest(template = "test_workshop", batch = "coast")
    public static void signalLampLatchesOncePerPulse(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos lamp = h.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(lamp, COIBlocks.IBERIAN_SIGNAL_LAMP.getDefaultState());
        for (boolean lit : List.of(true, false)) {
            level.setBlockAndUpdate(lamp.below(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(lamp.east(), Blocks.STONE.defaultBlockState());
            var state = level.getBlockState(lamp);
            h.assertValueEqual(state.getValue(CopperBulbBlock.LIT), lit, "one edge only");
            h.assertValueEqual(state.getLightEmission(level, lamp), lit ? 15 : 0, "beacon brightness");
            h.assertValueEqual(state.getAnalogOutputSignal(level, lamp), lit ? 15 : 0, "comparator");
            level.setBlockAndUpdate(lamp.below(), Blocks.AIR.defaultBlockState());
            h.assertValueEqual(level.getBlockState(lamp).getValue(CopperBulbBlock.LIT), lit, "latched after falling edge");
            level.setBlockAndUpdate(lamp.east(), Blocks.AIR.defaultBlockState());
        }
        h.succeed();
    }

    @GameTest(template = "test_workshop", batch = "coast")
    public static void theGrateNeedsOpenWaterUpToTheEyes(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos p = h.absolutePos(new BlockPos(2, 1, 2));
        level.setBlockAndUpdate(p, COIBlocks.AEGIR_AIR_GRATE.getDefaultState());
        for (int y = 1; y <= 3; y++) level.setBlockAndUpdate(p.above(y), Blocks.WATER.defaultBlockState());
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "coi-diver")) {
            @Override public boolean isEyeInFluid(TagKey<Fluid> fluid) { return fluid == FluidTags.WATER; }
        };
        player.setPos(p.getX() + .5, p.getY() + 1, p.getZ() + .5);
        player.tickCount = 10;
        player.setAirSupply(10);
        var tick = new PlayerTickEvent.Post(player);
        h.assertTrue(AegirAirGrateBlock.aboveGrate(level, p.above()), "swimming");
        h.assertFalse(AegirAirGrateBlock.aboveGrate(level, p.above(3)), "too far");
        AegirAirGrateBlock.breathe(tick);
        h.assertValueEqual(player.getAirSupply(), 70, "standing breath");
        player.setAirSupply(player.getMaxAirSupply() - 5);
        AegirAirGrateBlock.breathe(tick);
        h.assertValueEqual(player.getAirSupply(), player.getMaxAirSupply(), "clamped to lung capacity");
        player.setAirSupply(10);
        level.setBlockAndUpdate(p.above(), Blocks.PRISMARINE_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true));
        AegirAirGrateBlock.breathe(tick);
        h.assertValueEqual(player.getAirSupply(), 10, "waterlogged stone blocks the vent");
        level.setBlockAndUpdate(p.above(), Blocks.AIR.defaultBlockState());
        h.assertFalse(AegirAirGrateBlock.aboveGrate(level, p.above(2)), "no breathing through a dry gap");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "coast")
    public static void bothStylesAreCraftableSalvage(GameTestHelper h) {
        var level = h.getLevel();
        for (var block : List.of(COIBlocks.AEGIR_PRESSURE_TILES, COIBlocks.AEGIR_RIB, COIBlocks.AEGIR_CURRENT_INLAY,
                COIBlocks.AEGIR_AIR_GRATE, COIBlocks.AEGIR_PRESSURE_SWITCH, COIBlocks.IBERIAN_SALT_BRICKS, COIBlocks.IBERIAN_SUNSTONE,
                COIBlocks.IBERIAN_ROSE_WINDOW, COIBlocks.IBERIAN_SIGNAL_LAMP)) {
            String name = block.getId().getPath();
            var recipe = level.getRecipeManager().byKey(block.getId().withPrefix("crafting/")).orElseThrow().value();
            h.assertTrue(recipe.getResultItem(level.registryAccess()).is(block.asItem()), "craft " + name);
            var tool = new ItemStack(Items.IRON_PICKAXE);
            var drops = Block.getDrops(block.getDefaultState(), level, h.absolutePos(BlockPos.ZERO), null, null, tool);
            h.assertTrue(drops.size() == 1 && drops.getFirst().is(block.asItem()), "salvage " + name);
            h.assertTrue(!block.getDefaultState().requiresCorrectToolForDrops()
                    || tool.isCorrectToolForDrops(block.getDefaultState()), "pickaxe " + name);
            for (String lang : List.of("en_us", "zh_cn"))
                h.assertTrue(TestResources.readJson(TestResources.ASSETS + "lang/" + lang + ".json")
                        .has(block.get().getDescriptionId()), lang + " " + name);
            h.assertTrue(TestResources.readJson(TestResources.ASSETS + "blockstates/" + name + ".json")
                    .has("variants"), "blockstate " + name);
            h.assertTrue(TestResources.readJson(TestResources.ASSETS + "models/item/" + name + ".json")
                    .has("parent"), "inventory " + name);
            h.assertValueEqual(TestResources.pngSize(TestResources.ASSETS + "textures/block/" + name + ".png")
                    .width(), 16, "texel density " + name);
        }
        h.succeed();
    }
}
