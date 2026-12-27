package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.DustMeterBlockEntity;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.InfectionStage;
import com.mealuet.create_originium_industry.core.oridust.PlayerExposureData;
import com.mealuet.create_originium_industry.core.oridust.ProtectionHooks;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.index.COITags;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Optional;

/**
 * Coverage for issue #16: protection gear, infection stages, death retain,
 * and dust-meter protection readout.
 */
@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class PlayerProtectionGameTests {

    private PlayerProtectionGameTests() {}

    @GameTest(template = "empty", batch = "player_protection")
    public static void gearIsTaggedAndCraftable(GameTestHelper helper) {
        ItemStack mask = new ItemStack(COIItems.ORIGINIUM_RESPIRATOR.get());
        ItemStack canister = new ItemStack(COIItems.ORIGINIUM_FILTER_CANISTER.get());
        helper.assertTrue(mask.is(COITags.Items.ORIGINIUM_PROTECTION), "respirator tagged");
        helper.assertTrue(canister.is(COITags.Items.ORIGINIUM_PROTECTION), "canister tagged");
        helper.assertTrue(ProtectionHooks.isProtectionItem(mask), "respirator hook");
        helper.assertTrue(ProtectionHooks.isProtectionItem(canister), "canister hook");
        helper.assertFalse(
                ProtectionHooks.isProtectionItem(new ItemStack(COIItems.ORIGINIUM_DUST.get())),
                "dust is not protection"
        );
        helper.assertTrue(recipePresent(helper, "crafting/originium_respirator"), "respirator recipe");
        helper.assertTrue(recipePresent(helper, "crafting/originium_filter_canister"), "canister recipe");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "player_protection")
    public static void respiratorContainsAndBehavesLikeEngineersGoggles(GameTestHelper helper) {
        var recipe = helper.getLevel().getRecipeManager().byKey(
                ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "crafting/originium_respirator"))
                .orElseThrow().value();
        helper.assertValueEqual(recipe.getIngredients().stream().filter(i -> i.test(AllItems.GOGGLES.asStack())).count(),
                1L, "one pair of working goggles");
        helper.assertTrue(recipe.getIngredients().stream().anyMatch(i -> i.test(COIBlocks.DUST_SIEVE.asStack())),
                "still needs filter media");
        Player wearer = helper.makeMockPlayer(GameType.SURVIVAL);
        wearer.setItemSlot(EquipmentSlot.MAINHAND, COIItems.ORIGINIUM_RESPIRATOR.asStack());
        helper.assertFalse(GogglesItem.isWearingGoggles(wearer), "holding a mask grants no overlay");
        helper.assertValueEqual(ProtectionHooks.countProtectionPieces(wearer), 0, "no held-mask exploit");
        wearer.setItemSlot(EquipmentSlot.HEAD, AllItems.GOGGLES.asStack());
        helper.assertTrue(GogglesItem.isWearingGoggles(wearer), "Create goggles still work");
        helper.assertValueEqual(ProtectionHooks.countProtectionPieces(wearer), 0, "plain goggles are not a mask");
        wearer.setItemSlot(EquipmentSlot.HEAD, COIItems.ORIGINIUM_RESPIRATOR.asStack());
        helper.assertTrue(GogglesItem.isWearingGoggles(wearer), "Create overlay available");
        helper.assertValueEqual(ProtectionHooks.countProtectionPieces(wearer), 1, "only the worn mask counts");
        ProtectionHooks.wearProtectionInDust(wearer);
        helper.assertValueEqual(wearer.getMainHandItem().getDamageValue(), 0, "held spare kept intact");
        helper.assertValueEqual(wearer.getItemBySlot(EquipmentSlot.HEAD).getDamageValue(),
                COIConfig.PROTECTION_DURABILITY_LOSS.get(), "worn mask absorbs dust");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "player_protection")
    public static void spareCanistersDoNotFilterOrWear(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var ordinary = COIItems.ORIGINIUM_FILTER_CANISTER.asStack();
        var sealed = COIItems.ORIGINIUM_SEALED_CANISTER.asStack();
        player.setItemSlot(EquipmentSlot.MAINHAND, ordinary);
        player.setItemSlot(EquipmentSlot.OFFHAND, sealed);
        helper.assertValueEqual(ProtectionHooks.countProtectionPieces(player), 0, "no filters in hand");
        helper.assertFalse(ProtectionHooks.wearsReinforcedProtection(player), "held seal gives no bonus");
        player.setItemSlot(EquipmentSlot.HEAD, COIItems.ORIGINIUM_RESPIRATOR.asStack());
        helper.assertValueEqual(ProtectionHooks.exposureReductionPercent(player), 25, "mask only");
        var worn = ordinary.copy();
        player.setItemSlot(EquipmentSlot.CHEST, worn);
        helper.assertValueEqual(ProtectionHooks.exposureReductionPercent(player), 50, "held seal cannot boost ordinary harness");
        ProtectionHooks.wearProtectionInDust(player);
        helper.assertValueEqual(worn.getDamageValue(), COIConfig.PROTECTION_DURABILITY_LOSS.get(), "worn filter used");
        helper.assertValueEqual(ordinary.getDamageValue(), 0, "spare filter intact");
        helper.assertValueEqual(sealed.getDamageValue(), 0, "spare sealed filter intact");
        player.setItemSlot(EquipmentSlot.CHEST, sealed.copy());
        helper.assertValueEqual(ProtectionHooks.exposureReductionPercent(player), 55, "worn seal now active");
        helper.assertValueEqual(ProtectionHooks.countProtectionPieces(player), 2, "spares never add coverage");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "player_protection")
    public static void optionalHeadSlotWithAHelmet(GameTestHelper helper) {
        Player wearer = helper.makeMockPlayer(GameType.SURVIVAL);
        if (ModList.get().isLoaded("curios")) CurioChecks.test(helper, wearer);
        else helper.assertFalse(ProtectionHooks.wearsRespirator(wearer), "no optional mod required");
        helper.succeed();
    }

    private static final class CurioChecks {
        static void test(GameTestHelper helper, Player wearer) {
            var inventory = wearer.getCapability(top.theillusivec4.curios.api.CuriosCapability.INVENTORY);
            helper.assertTrue(inventory != null, "real Curios inventory");
            var head = inventory.getStacksHandler("head").orElseThrow();
            var mask = COIItems.ORIGINIUM_RESPIRATOR.asStack();
            helper.assertTrue(head.getStacks().isItemValid(0, mask), "Curios accepts a respirator in the head slot");
            if (head.getCosmeticStacks().getSlots() > 0) {
                head.getCosmeticStacks().setStackInSlot(0, mask.copy());
                helper.assertFalse(GogglesItem.isWearingGoggles(wearer), "cosmetics grant no overlay");
                helper.assertValueEqual(ProtectionHooks.countProtectionPieces(wearer), 0, "cosmetics give no protection");
            }
            var helmet = new ItemStack(net.minecraft.world.item.Items.IRON_HELMET);
            wearer.setItemSlot(EquipmentSlot.HEAD, helmet);
            head.getStacks().setStackInSlot(0, mask);
            helper.assertTrue(GogglesItem.isWearingGoggles(wearer), "accessory enables Create");
            helper.assertValueEqual(ProtectionHooks.countProtectionPieces(wearer), 1, "one active mask");
            inventory.setSlotActive("head", 0, false);
            helper.assertFalse(ProtectionHooks.wearsRespirator(wearer), "inactive slot");
            inventory.setSlotActive("head", 0, true);
            wearer.setItemSlot(EquipmentSlot.HEAD, mask.copy());
            helper.assertValueEqual(ProtectionHooks.countProtectionPieces(wearer), 1, "no double masks");
            wearer.setItemSlot(EquipmentSlot.HEAD, helmet);
            wearer.setItemSlot(EquipmentSlot.CHEST, COIItems.ORIGINIUM_FILTER_CANISTER.asStack());
            wearer.setItemSlot(EquipmentSlot.OFFHAND, COIItems.ORIGINIUM_SEALED_CANISTER.asStack());
            helper.assertValueEqual(ProtectionHooks.countProtectionPieces(wearer), 2, "canister completes the set");
            helper.assertValueEqual(ProtectionHooks.exposureReductionPercent(wearer), 50, "seal in reserve");
            ProtectionHooks.wearProtectionInDust(wearer);
            helper.assertValueEqual(head.getStacks().getStackInSlot(0).getDamageValue(),
                    COIConfig.PROTECTION_DURABILITY_LOSS.get(), "wear the curio");
            helper.assertValueEqual(helmet.getDamageValue(), 0, "vanilla armour unaffected");
            mask.setDamageValue(mask.getMaxDamage() - 1);
            ProtectionHooks.wearProtectionInDust(wearer);
            helper.assertFalse(GogglesItem.isWearingGoggles(wearer), "broken accessory grants no overlay");
        }
    }

    @GameTest(template = "empty", batch = "player_protection")
    public static void wornGearReducesExposureGain(GameTestHelper helper) {
        helper.assertValueEqual(COIConfig.PROTECTION_FULL_SET_PIECES.get(), 2, "full set is two pieces");
        helper.assertValueEqual(COIConfig.PROTECTION_EXPOSURE_REDUCTION.get(), 0.5, "half gain at full set");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertValueEqual(ProtectionHooks.countProtectionPieces(player), 0, "bare");
        helper.assertValueEqual(ProtectionHooks.incomingExposureFactor(player), 1.0, "unprotected full gain");
        helper.assertValueEqual(ProtectionHooks.exposureReductionPercent(player), 0, "no reduction");

        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(COIItems.ORIGINIUM_RESPIRATOR.get()));
        helper.assertValueEqual(ProtectionHooks.countProtectionPieces(player), 1, "mask only");
        helper.assertValueEqual(ProtectionHooks.incomingExposureFactor(player), 0.75, "half coverage");
        helper.assertValueEqual(ProtectionHooks.exposureReductionPercent(player), 25, "25% less exposure");

        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(COIItems.ORIGINIUM_FILTER_CANISTER.get()));
        helper.assertValueEqual(ProtectionHooks.countProtectionPieces(player), 2, "full set");
        helper.assertValueEqual(ProtectionHooks.incomingExposureFactor(player), 0.5, "full set halves gain");
        helper.assertValueEqual(ProtectionHooks.exposureReductionPercent(player), 50, "50% less exposure");
        helper.assertTrue(
                ProtectionHooks.incomingExposureFactor(player) < 1.0,
                "same dust zone gains slower with gear"
        );
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "player_protection")
    public static void infectionStagesMatchConfiguredTable(GameTestHelper helper) {
        helper.assertTrue(COIConfig.ENABLE_INFECTION_STAGES.get(), "stages on");
        helper.assertValueEqual(COIConfig.INFECTION_STAGE_WEAKNESS.get(), 200, "weakness");
        helper.assertValueEqual(COIConfig.INFECTION_STAGE_RESTRICTED.get(), 800, "restricted");
        helper.assertValueEqual(COIConfig.INFECTION_STAGE_GROWTH.get(), 2500, "growth");
        helper.assertValueEqual(COIConfig.INFECTION_STAGE_BARGAIN.get(), 6000, "bargain");

        helper.assertValueEqual(InfectionStage.fromInfection(0), InfectionStage.NONE, "clean");
        helper.assertValueEqual(InfectionStage.fromInfection(199), InfectionStage.NONE, "below weakness");
        helper.assertValueEqual(InfectionStage.fromInfection(200), InfectionStage.WEAKNESS, "weakness floor");
        helper.assertValueEqual(InfectionStage.fromInfection(799), InfectionStage.WEAKNESS, "still weakness");
        helper.assertValueEqual(InfectionStage.fromInfection(800), InfectionStage.RESTRICTED, "restricted");
        helper.assertValueEqual(InfectionStage.fromInfection(2499), InfectionStage.RESTRICTED, "still restricted");
        helper.assertValueEqual(InfectionStage.fromInfection(2500), InfectionStage.GROWTH, "growth");
        helper.assertValueEqual(InfectionStage.fromInfection(5999), InfectionStage.GROWTH, "still growth");
        helper.assertValueEqual(InfectionStage.fromInfection(6000), InfectionStage.BARGAIN, "bargain");
        helper.assertValueEqual(InfectionStage.fromInfection(10000), InfectionStage.BARGAIN, "capped bargain");

        PlayerExposureData data = new PlayerExposureData();
        data.setInfection(2500);
        helper.assertValueEqual(data.getInfectionStage(), InfectionStage.GROWTH, "data helper");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "player_protection")
    public static void infectionStagesApplyVanillaEffects(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        InfectionStage.WEAKNESS.apply(player, 40);
        helper.assertTrue(player.hasEffect(MobEffects.WEAKNESS), "weakness: weakness");

        player.removeAllEffects();
        InfectionStage.RESTRICTED.apply(player, 40);
        helper.assertTrue(player.hasEffect(MobEffects.WEAKNESS), "restricted: weakness");
        helper.assertTrue(player.hasEffect(MobEffects.DIG_SLOWDOWN), "restricted: mining fatigue");

        player.removeAllEffects();
        InfectionStage.GROWTH.apply(player, 40);
        helper.assertTrue(player.hasEffect(MobEffects.DIG_SLOWDOWN), "growth: mining fatigue");
        helper.assertTrue(player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "growth: slowness");
        helper.assertTrue(player.hasEffect(MobEffects.HUNGER), "growth: hunger");

        player.removeAllEffects();
        InfectionStage.BARGAIN.apply(player, 40);
        helper.assertTrue(player.hasEffect(MobEffects.DIG_SPEED), "bargain benefit: haste");
        helper.assertTrue(player.hasEffect(MobEffects.DAMAGE_BOOST), "bargain benefit: strength");
        helper.assertTrue(player.hasEffect(MobEffects.HUNGER), "bargain cost: hunger");
        helper.assertFalse(player.hasEffect(MobEffects.WITHER), "no wither");

        player.removeAllEffects();
        InfectionStage.NONE.apply(player, 40);
        helper.assertFalse(player.hasEffect(MobEffects.WEAKNESS), "none applies nothing");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "player_protection")
    public static void deathRetainDefaultsAreSingleplayerFriendly(GameTestHelper helper) {
        helper.assertValueEqual(COIConfig.DEATH_EXPOSURE_RETAIN.get(), 0.0, "clear exposure");
        helper.assertValueEqual(COIConfig.DEATH_INFECTION_RETAIN.get(), 0.25, "keep a quarter infection");

        helper.assertValueEqual(PlayerExposureData.retain(1000, 0.0), 0, "clear");
        helper.assertValueEqual(PlayerExposureData.retain(1000, 0.25), 250, "partial");
        helper.assertValueEqual(PlayerExposureData.retain(1000, 1.0), 1000, "keep");
        helper.assertValueEqual(PlayerExposureData.retain(0, 1.0), 0, "zero stays zero");

        PlayerExposureData data = new PlayerExposureData();
        data.setExposure(800);
        data.setInfection(400);
        data.applyDeathRetention();
        helper.assertValueEqual(data.getExposure(), 0, "SP default clears exposure");
        helper.assertValueEqual(data.getInfection(), 100, "SP default keeps 25% infection");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "player_protection")
    public static void dustMeterProtectionHintUsesRealGear(GameTestHelper helper) {
        helper.setBlock(new BlockPos(1, 1, 1), COIBlocks.DUST_METER.getDefaultState());
        DustMeterBlockEntity meter = helper.getBlockEntity(new BlockPos(1, 1, 1));
        helper.assertTrue(meter != null, "meter BE");

        meter.refreshFromServer();
        helper.assertValueEqual(meter.protectionPercent(), 0, "no player nearby");

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertValueEqual(ProtectionHooks.exposureReductionPercent(player), 0, "bare mock");

        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(COIItems.ORIGINIUM_RESPIRATOR.get()));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(COIItems.ORIGINIUM_FILTER_CANISTER.get()));
        helper.assertValueEqual(
                ProtectionHooks.exposureReductionPercent(player),
                50,
                "meter formula sees full set"
        );
        helper.succeed();
    }

    private static boolean recipePresent(GameTestHelper helper, String path) {
        Optional<RecipeHolder<?>> holder = helper.getLevel().getRecipeManager().byKey(
                ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, path));
        return holder.isPresent();
    }
}
