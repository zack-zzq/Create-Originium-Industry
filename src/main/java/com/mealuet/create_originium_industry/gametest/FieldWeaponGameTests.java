package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIItems;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingInput;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import com.simibubi.create.content.kinetics.crafter.RecipeGridHandler;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class FieldWeaponGameTests {
    private FieldWeaponGameTests() {}

    @GameTest(template = "empty", batch = "field_weapons")
    public static void tidesplitterTakesAnOceanCoreAndAnAlloyEdge(GameTestHelper helper) {
        var empty = ItemStack.EMPTY;
        var alloy = COIItems.ORIGINIUM_ALLOY_INGOT;
        var brass = AllItems.BRASS_INGOT;
        var sword = craft(helper, "aegir_tidesplitter", 3, List.of(
                empty, alloy.asStack(), empty,
                alloy.asStack(), new ItemStack(Items.PRISMARINE_CRYSTALS), alloy.asStack(),
                empty, new ItemStack(Items.DIAMOND_SWORD), empty,
                brass.asStack(), COIItems.PUREST_ORIGINIUM.asStack(), brass.asStack(),
                empty, new ItemStack(Items.LEATHER), empty));
        helper.assertTrue(sword.is(COIItems.TIDESPLITTER.get()) && sword.is(ItemTags.SWORDS), "sword");
        helper.assertValueEqual(sword.getMaxDamage(), 900, "alloy tier");
        helper.assertTrue(sword.getItem().isValidRepairItem(sword, alloy.asStack()), "anvil repair");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "field_weapons")
    public static void openingCutAndFinisherUseRealAttackRecovery(GameTestHelper helper) {
        var sword = COIItems.TIDESPLITTER.asStack();
        var player = wielder(helper, sword);
        var target = EntityType.CREEPER.create(helper.getLevel());
        target.setPos(player.position().add(0, 0, 2));
        recover(player);
        helper.assertValueEqual(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 9.0, "base damage");
        helper.assertValueEqual(player.getAttributeValue(Attributes.ATTACK_SPEED), 1.0, "one strike per second");
        player.attack(target);
        helper.assertValueEqual(target.getHealth(), 7f, "full health hostile takes the opening cut");
        helper.assertFalse(player.hasEffect(MobEffects.DAMAGE_RESISTANCE), "surviving foe");
        helper.assertValueEqual(sword.getDamageValue(), 1, "one point of wear");
        target.invulnerableTime = 0;
        recover(player);
        player.attack(target);
        helper.assertTrue(target.isDeadOrDying(), "second blow");
        var buff = player.getEffect(MobEffects.DAMAGE_RESISTANCE);
        helper.assertTrue(buff != null && buff.getAmplifier() == 0 && buff.getDuration() == 60, "3s resistance I");
        helper.assertValueEqual(sword.getDamageValue(), 2, "finishing stroke");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "field_weapons")
    public static void noFirstStrikeOnWoundedFriendlyOrHurriedTargets(GameTestHelper helper) {
        var level = helper.getLevel();
        var sword = COIItems.TIDESPLITTER.asStack();
        var player = wielder(helper, sword);
        var attack = level.damageSources().playerAttack(player);
        var target = EntityType.CREEPER.create(level);
        target.setPos(player.position().add(0, 0, 2));
        var weapon = sword.getItem();
        recover(player);
        helper.assertValueEqual(weapon.getAttackDamageBonus(target, 9, level.damageSources().magic()), 0f, "melee only");
        helper.assertValueEqual(weapon.getAttackDamageBonus(EntityType.COW.create(level), 9, attack), 0f, "passive");
        helper.assertValueEqual(weapon.getAttackDamageBonus(helper.makeMockPlayer(GameType.SURVIVAL), 9, attack), 0f, "PvP");
        target.setHealth(19);
        player.attack(target);
        helper.assertValueEqual(target.getHealth(), 10f, "damaged hostile takes normal damage");
        target.setHealth(20);
        helper.assertValueEqual(weapon.getAttackDamageBonus(target, 9, attack), 0f, "spent charge");
        target.setHealth(1);
        target.invulnerableTime = 0;
        player.attack(target);
        helper.assertTrue(target.isDeadOrDying(), "quick kill");
        helper.assertFalse(player.hasEffect(MobEffects.DAMAGE_RESISTANCE), "quick kill cannot grant resistance");
        helper.succeed();
    }

    private static Player wielder(GameTestHelper helper, ItemStack stack) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(helper.absoluteVec(new Vec3(1.5, 1, 1.5)));
        player.setNoGravity(true);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        return player;
    }

    private static void recover(Player player) {
        for (int i = 0; i < 22; ++i) player.tick();
    }

    private static ItemStack craft(GameTestHelper helper, String name, int width, List<ItemStack> items) {
        var level = helper.getLevel();
        var data = new CompoundTag();
        var entries = new ListTag();
        int height = items.size() / width;
        for (int i = 0; i < items.size(); ++i) {
            var entry = new CompoundTag();
            entry.putInt("x", i % width);
            entry.putInt("y", height - i / width - 1);
            entry.put("item", items.get(i).saveOptional(level.registryAccess()));
            entries.add(entry);
        }
        data.put("Grid", entries);
        var grid = RecipeGridHandler.GroupedItems.read(data, level.registryAccess());
        grid.calcStats();
        var key = ResourceLocation.fromNamespaceAndPath(CreateOriginiumIndustry.MODID, "mechanical_crafting/" + name);
        var recipe = (MechanicalCraftingRecipe) level.getRecipeManager().byKey(key).orElseThrow().value();
        helper.assertTrue(recipe.acceptsMirrored(), "either orientation");
        helper.assertFalse(recipe.matches(CraftingInput.of(width, height, items), level), "requires crafters");
        helper.assertTrue(recipe.matches(MechanicalCraftingInput.of(grid), level), "correct pattern");
        return RecipeGridHandler.tryToApplyRecipe(level, grid);
    }
}
