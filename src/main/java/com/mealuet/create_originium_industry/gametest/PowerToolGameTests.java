package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.ProcessSieveBlock;
import com.mealuet.create_originium_industry.block.ProcessSieveBlockEntity;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIDataComponents;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.item.ToolDrive;
import com.mealuet.create_originium_industry.item.ToolMotion;
import com.simibubi.create.AllBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class PowerToolGameTests {
    private static final BlockPos WORK = new BlockPos(1, 1, 1);

    private PowerToolGameTests() {}

    @GameTest(template = "empty", batch = "power_tools")
    public static void headsChooseToolAndAlloyRepairsBoth(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        for (boolean saw : List.of(true, false)) {
            ItemStack head = saw ? AllBlocks.MECHANICAL_SAW.asStack() : AllBlocks.MECHANICAL_DRILL.asStack();
            ItemStack alloy = COIItems.ORIGINIUM_ALLOY_INGOT.asStack();
            CraftingInput input = CraftingInput.of(3, 3, List.of(
                    ItemStack.EMPTY, ItemStack.EMPTY, head,
                    alloy, COIItems.PUREST_ORIGINIUM.asStack(), alloy.copy(),
                    AllBlocks.SHAFT.asStack(), AllBlocks.COGWHEEL.asStack(), ItemStack.EMPTY));
            var recipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level).orElseThrow();
            ItemStack result = recipe.value().assemble(input, level.registryAccess());
            helper.assertTrue(result.is(saw ? COIItems.FLYWHEEL_SAW.get() : COIItems.IMPACT_DRILL.get()), "output");
            helper.assertTrue(result.is(saw ? ItemTags.SWORDS : ItemTags.PICKAXES), "vanilla tool tag");
            helper.assertValueEqual(result.getMaxStackSize(), 1, "single tool");
            helper.assertValueEqual(result.getMaxDamage(), 900, "alloy wear budget");
            helper.assertTrue(result.getItem().isValidRepairItem(result, alloy), "repairs with alloy");
            helper.assertFalse(result.getItem().isValidRepairItem(result, new ItemStack(Items.IRON_INGOT)), "no iron repair");
            helper.assertFalse(ToolDrive.engaged(result), "crafted in standard gear");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "power_tools")
    public static void shiftSwitchPersistsOnOneStackAndPreservesEnchantments(GameTestHelper helper) {
        Player player = operator(helper, GameType.SURVIVAL);
        var access = helper.getLevel().registryAccess();
        var silk = access.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH);
        ItemStack drill = COIItems.IMPACT_DRILL.asStack();
        drill.enchant(silk, 1);
        drill.setDamageValue(15);
        player.setItemInHand(InteractionHand.MAIN_HAND, drill);
        ItemStack other = COIItems.IMPACT_DRILL.asStack();
        player.setItemInHand(InteractionHand.OFF_HAND, other);
        var result = drill.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(result.getResult(), InteractionResult.PASS, "ordinary use leaves offhand available");
        helper.assertFalse(ToolDrive.engaged(drill), "no switch without sneak");
        shift(player);
        helper.assertTrue(ToolDrive.engaged(drill), "enabled");
        helper.assertFalse(ToolDrive.engaged(other), "offhand untouched");
        ItemStack restored = ItemStack.parse(access, drill.save(access)).orElseThrow();
        helper.assertTrue(ToolDrive.engaged(restored), "survives reload");
        helper.assertValueEqual(restored.getDamageValue(), 15, "switch does not wear or repair");
        helper.assertValueEqual(restored.getEnchantmentLevel(silk), 1, "silk touch retained");
        player.setItemInHand(InteractionHand.MAIN_HAND, restored);
        shift(player);
        helper.assertFalse(ToolDrive.engaged(restored), "disengaged");
        helper.assertTrue(ToolDrive.engaged(drill), "independent stacks");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "power_tools")
    public static void sawChargesOncePerHitAndRespectsTheLastUse(GameTestHelper helper) {
        Player user = operator(helper, GameType.SURVIVAL);
        Player target = operator(helper, GameType.SURVIVAL);
        ItemStack saw = COIItems.FLYWHEEL_SAW.asStack();
        user.setItemInHand(InteractionHand.MAIN_HAND, saw);
        try (var air = new TestAir(helper.getLevel(), helper.absolutePos(WORK))) {
            helper.assertValueEqual(damage(saw), 7.0, "standard attack");
            saw.postHurtEnemy(target, user);
            helper.assertValueEqual(saw.getDamageValue(), 1, "standard wear");
            shift(user);
            helper.assertValueEqual(damage(saw), 10.0, "overdriven attack");
            helper.assertTrue(saw.hurtEnemy(target, user), "sword starts one hit");
            helper.assertValueEqual(air.dust(), 0, "no charge until post-hit");
            saw.postHurtEnemy(target, user);
            helper.assertValueEqual(air.dust(), 20, "one vent");
            helper.assertValueEqual(saw.getDamageValue(), 3, "two wear, no extra vanilla charge");
            saw.setDamageValue(saw.getMaxDamage() - 1);
            saw.postHurtEnemy(target, user);
            helper.assertTrue(saw.isEmpty(), "broken");
            helper.assertValueEqual(air.dust(), 40, "final hit still vents once");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "power_tools")
    public static void drillUsesPickaxeRulesOnly(GameTestHelper helper) {
        Player miner = operator(helper, GameType.SURVIVAL);
        ItemStack drill = COIItems.IMPACT_DRILL.asStack();
        miner.setItemInHand(InteractionHand.MAIN_HAND, drill);
        BlockPos pos = helper.absolutePos(WORK);
        var stone = Blocks.STONE.defaultBlockState();
        var wood = Blocks.OAK_LOG.defaultBlockState();
        try (var air = new TestAir(helper.getLevel(), helper.absolutePos(WORK))) {
            helper.assertValueEqual(drill.getDestroySpeed(stone), 8f, "ordinary speed");
            drill.mineBlock(helper.getLevel(), stone, pos, miner);
            shift(miner);
            helper.assertTrue(drill.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), "diamond tier");
            helper.assertValueEqual(drill.getDestroySpeed(stone), 16f, "double speed");
            helper.assertValueEqual(drill.getDestroySpeed(wood), 1f, "no axe bonus");
            drill.mineBlock(helper.getLevel(), wood, pos, miner);
            drill.mineBlock(helper.getLevel(), Blocks.AIR.defaultBlockState(), pos, miner);
            helper.assertValueEqual(drill.getDamageValue(), 2, "ordinary wear for wood, none for air");
            helper.assertValueEqual(air.dust(), 0, "no exhaust for wood or air");
            drill.mineBlock(helper.getLevel(), stone, pos, miner);
            helper.assertValueEqual(drill.getDamageValue(), 4, "double wear");
            helper.assertValueEqual(air.dust(), 10, "drilling exhaust");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "power_tools")
    public static void toolExhaustReachesTheRecyclingLoop(GameTestHelper helper) {
        var pos = WORK.east();
        helper.setBlock(pos, COIBlocks.ALLOY_SIEVE.getDefaultState().setValue(ProcessSieveBlock.FACING, Direction.EAST));
        ProcessSieveBlockEntity sieve = helper.getBlockEntity(pos);
        sieve.activatePurifierForGameTest();
        Player miner = operator(helper, GameType.SURVIVAL);
        ItemStack drill = COIItems.IMPACT_DRILL.asStack();
        miner.setItemInHand(InteractionHand.MAIN_HAND, drill);
        shift(miner);
        try (var air = new TestAir(helper.getLevel(), helper.absolutePos(WORK))) {
            for (int i = 0; i < 15; i++) {
                drill.mineBlock(helper.getLevel(), Blocks.STONE.defaultBlockState(), helper.absolutePos(WORK), miner);
            }
            helper.assertValueEqual(air.dust(), 45, "30% deposited");
            helper.assertValueEqual(sieve.byproductStored(), 5, "105 captured, 5 left after recovery");
            var drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(1),
                    item -> item.getItem().is(COIItems.ORIGINIUM_DUST.get()));
            helper.assertValueEqual(drops.size(), 1, "one recovered stack");
            helper.assertValueEqual(drops.getFirst().getItem().getCount(), 1, "one dust");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "power_tools")
    public static void creativeAndProductionSwitchAreRespected(GameTestHelper helper) {
        boolean enabled = COIConfig.ENABLE_DUST_PRODUCTION.get();
        try (var air = new TestAir(helper.getLevel(), helper.absolutePos(WORK))) {
            for (GameType mode : List.of(GameType.CREATIVE, GameType.SURVIVAL)) {
                COIConfig.ENABLE_DUST_PRODUCTION.set(mode == GameType.CREATIVE);
                Player miner = operator(helper, mode);
                ItemStack drill = COIItems.IMPACT_DRILL.asStack();
                miner.setItemInHand(InteractionHand.MAIN_HAND, drill);
                shift(miner);
                drill.mineBlock(helper.getLevel(), Blocks.STONE.defaultBlockState(), helper.absolutePos(WORK), miner);
                helper.assertValueEqual(air.dust(), 0, "no exhaust in " + mode);
                helper.assertValueEqual(drill.getDamageValue(), miner.isCreative() ? 0 : 2, "wear in " + mode);
            }
        } finally {
            COIConfig.ENABLE_DUST_PRODUCTION.set(enabled);
        }
        helper.succeed();
    }

    private static Player operator(GameTestHelper helper, GameType type) {
        Player player = helper.makeMockPlayer(type);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(WORK)));
        return player;
    }

    @GameTest(template = "empty", batch = "power_tools")
    public static void spindleStartsCoastsAndMaintainsPhaseBetweenFrames(GameTestHelper helper) {
        for (var kind : ToolMotion.Drive.values()) {
            var motion = new ToolMotion(kind);
            float peak = 0;
            float angle = 0;
            for (int tick = 0; tick < 200; ++tick) {
                motion.tick(tick < 80, tick >= 40 && tick < 90);
                helper.assertTrue(Math.abs(Mth.wrapDegrees(motion.angle(0) - angle)) < .0001,
                        "angle at tick boundary");
                float speed = motion.angle(1) - motion.angle(0);
                for (int i = 1; i <= 10; i++) {
                    float t = i / 10f;
                    helper.assertTrue(motion.angle(t) >= motion.angle((i - 1) / 10f) - .0001, "no reverse");
                    helper.assertTrue(motion.load(t) >= 0 && motion.load(t) <= 1, "load");
                    helper.assertTrue(motion.stroke(t) >= 0 && motion.stroke(t) <= 1.201f, "inside chuck");
                    peak = Math.max(peak, motion.stroke(t));
                }
                if (kind != ToolMotion.Drive.PROBE) {
                    if (tick == 36) helper.assertTrue(speed > 16 && speed < 40, "normal");
                    if (tick == 76) helper.assertTrue(speed > 30, "overdrive");
                    if (tick == 86) helper.assertTrue(speed > 3 && speed < 39, "coasting");
                }
                angle = motion.angle(1);
            }
            helper.assertValueEqual(motion.load(1), 0f, "stopped");
            helper.assertValueEqual(motion.angle(1), motion.angle(0), "stationary");
            if (kind == ToolMotion.Drive.DRILL) helper.assertTrue(peak > 1.15f, "full percussion travel");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "power_tools")
    public static void firstToolContactSoundsImmediatelyAndCoastingCannotRetriggerIt(GameTestHelper helper) {
        for (var kind : ToolMotion.Drive.values()) {
            var motion = new ToolMotion(kind);
            if (kind == ToolMotion.Drive.DRILL) {
                helper.assertValueEqual(motion.cuePeriod(false), 10, "two strikes in 500 ms");
                helper.assertValueEqual(motion.cuePeriod(true), 6, "two strikes in 300 ms");
            }
            helper.assertFalse(motion.workCue(8), "silent at rest");
            for (int tick = 0; tick <= 12; ++tick) {
                motion.tick(tick != 2 && tick != 3 && tick < 9, false);
                helper.assertValueEqual(motion.workCue(8), tick == 0 || tick == 8, "contact " + tick);
                helper.assertFalse(motion.workCue(8), "no duplicate");
            }
            motion.tick(true, true);
            helper.assertTrue(motion.workCue(16), "restart");
            for (int tick = 1; tick <= 16; ++tick) {
                motion.tick(true, true);
                helper.assertValueEqual(motion.workCue(16), tick == 16, "reduced cadence " + tick);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "power_tools")
    public static void changingWearOrPowerDoesNotDropTheHeldTool(GameTestHelper helper) {
        for (var tool : List.of(COIItems.IMPACT_DRILL.asStack(), COIItems.FLYWHEEL_SAW.asStack())) {
            var next = tool.copy();
            next.setDamageValue(5);
            helper.assertFalse(tool.getItem().shouldCauseReequipAnimation(tool, next, false), "wear");
            next.set(COIDataComponents.OVERDRIVE.get(), Unit.INSTANCE);
            helper.assertFalse(tool.getItem().shouldCauseReequipAnimation(tool, next, false), "toggle");
            helper.assertTrue(tool.getItem().shouldCauseReequipAnimation(tool, next, true), "real slot change");
        }
        helper.succeed();
    }

    private static void shift(Player player) {
        player.setShiftKeyDown(true);
        player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        player.setShiftKeyDown(false);
    }

    private static double damage(ItemStack stack) {
        return 1 + stack.getAttributeModifiers().modifiers().stream()
                .filter(e -> e.attribute().equals(Attributes.ATTACK_DAMAGE) && e.slot().test(EquipmentSlot.MAINHAND))
                .mapToDouble(e -> e.modifier().amount()).sum();
    }
}
