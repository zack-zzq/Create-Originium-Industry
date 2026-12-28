package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.core.oridust.PlayerExposure;
import com.mealuet.create_originium_industry.entity.WatchlightBolt;
import com.mealuet.create_originium_industry.index.COIAttachments;
import com.mealuet.create_originium_industry.index.COIEntityTypes;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.item.WatchlightCylinder;
import com.mealuet.create_originium_industry.item.WatchlightItem;
import com.mealuet.create_originium_industry.item.WatchlightLoading;
import com.mealuet.create_originium_industry.item.animation.WatchlightStroke;
import com.mealuet.create_originium_industry.network.WatchlightInputPayload;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingInput;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import com.simibubi.create.content.kinetics.crafter.RecipeGridHandler;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.Consumer;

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

    @GameTest(template = "empty", batch = "field_weapons")
    public static void mechanicalCraftersCombineLampBreechAndStock(GameTestHelper helper) {
        var e = ItemStack.EMPTY;
        var alloy = COIItems.ORIGINIUM_ALLOY_INGOT;
        var brass = AllItems.BRASS_INGOT;
        var gun = craft(helper, "iberian_watchlight", 5, List.of(
                e, new ItemStack(Items.SEA_LANTERN), e, e, brass.asStack(),
                AllItems.PRECISION_MECHANISM.asStack(), COIItems.PUREST_ORIGINIUM.asStack(),
                alloy.asStack(), alloy.asStack(), brass.asStack(),
                new ItemStack(Items.DARK_OAK_PLANKS), e, e, e, e));
        helper.assertTrue(gun.is(COIItems.WATCHLIGHT.get()) && gun.is(ItemTags.DURABILITY_ENCHANTABLE), "watchlight");
        helper.assertValueEqual(gun.getMaxDamage(), 480, "durability");
        helper.assertTrue(gun.getItem().isValidRepairItem(gun, alloy.asStack()), "anvil repair");
        helper.succeed();
    }

    private static void ticks(Player player, int count) {
        for (int i = 0; i < count; ++i) player.tick();
    }

    private static void trigger(Player player) {
        new WatchlightInputPayload(player.getInventory().selected, false, false).apply(player);
    }

    private static void reload(Player player) {
        new WatchlightInputPayload(player.getInventory().selected, false, true).apply(player);
    }

    private static void aim(GameTestHelper helper, Player player) {
        var result = player.getMainHandItem().use(player.level(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(result.getResult().consumesAction(), "raise sights");
        ticks(player, WatchlightItem.FOCUS_TICKS);
        helper.assertTrue(player.isUsingItem(), "still aiming");
    }

    @GameTest(template = "empty", batch = "field_weapons")
    public static void automaticLoadingAndTriggerCommitOnce(GameTestHelper helper) {
        var gun = COIItems.WATCHLIGHT.asStack();
        var player = wielder(helper, gun);
        var spare = COIItems.ORIGINIUM_SHARD.asStack(7);
        player.setItemInHand(InteractionHand.OFF_HAND, COIItems.ORIGINIUM_SHARD.asStack());
        player.getInventory().setItem(5, spare);
        try (var air = new TestAir(helper.getLevel(), player.blockPosition())) {
            ticks(player, WatchlightItem.RELOAD_TICKS);
            helper.assertFalse(player.isUsingItem(), "no button needed");
            helper.assertValueEqual(WatchlightCylinder.of(gun), new WatchlightCylinder(6, 0), "automatic first load");
            helper.assertTrue(player.getOffhandItem().isEmpty(), "offhand first");
            helper.assertValueEqual(spare.getCount(), 2, "reserve kept in the inventory");
            helper.assertValueEqual(air.dust(), 0, "no exhaust while loading");
            reload(player);
            helper.assertFalse(WatchlightLoading.active(player), "full cylinder stays shut");
            aim(helper, player);
            for (int shot = 1; shot <= 6; ++shot) {
                trigger(player);
                trigger(player);
                helper.assertTrue(player.isUsingItem(), "keep aiming between presses");
                helper.assertValueEqual(gun.getDamageValue(), shot, "one point of wear");
                helper.assertValueEqual(air.dust(), 12 * shot, "one exhaust pulse");
                helper.assertValueEqual(clearBolts(player), 1, "one bolt");
                helper.assertValueEqual(WatchlightCylinder.of(gun), new WatchlightCylinder(6, shot), "next chamber");
                var copy = ItemStack.parseOptional(helper.getLevel().registryAccess(),
                        (CompoundTag) gun.save(helper.getLevel().registryAccess()));
                helper.assertValueEqual(WatchlightCylinder.of(copy), WatchlightCylinder.of(gun), "save rounds and cases");
                ticks(player, WatchlightItem.RECOVERY_TICKS - 1);
                trigger(player);
                helper.assertValueEqual(clearBolts(player), 0, "still cooling");
                player.tick();
            }
            helper.assertValueEqual(spare.getCount(), 2, "no double billing");
            helper.assertTrue(WatchlightLoading.active(player), "automatic reload after the last shot");
            player.releaseUsingItem();
            gun.setDamageValue(gun.getMaxDamage() - 1);
            ticks(player, WatchlightItem.RELOAD_TICKS);
            helper.assertValueEqual(spare.getCount(), 1, "room for the last shot only");
            trigger(player);
            helper.assertTrue(gun.isEmpty(), "last use breaks the gun");
            helper.assertValueEqual(clearBolts(player), 1, "last bolt");
            helper.assertValueEqual(air.dust(), 84, "last exhaust pulse");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "field_weapons")
    public static void interruptionAndMissingRoundsDoNotCompleteReload(GameTestHelper helper) {
        var gun = COIItems.WATCHLIGHT.asStack();
        var player = wielder(helper, gun);
        var reserve = COIItems.ORIGINIUM_SHARD.asStack(2);
        player.getInventory().setItem(5, reserve);
        ticks(player, WatchlightItem.RELOAD_TICKS - 1);
        trigger(player);
        helper.assertValueEqual(reserve.getCount(), 2, "nothing reserved before the latch");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STICK));
        player.tick();
        helper.assertFalse(WatchlightLoading.active(player), "switch cancels");
        helper.assertValueEqual(reserve.getCount(), 2, "no spend on switch");
        player.setItemInHand(InteractionHand.MAIN_HAND, gun);
        ticks(player, 9);
        var other = COIItems.WATCHLIGHT.asStack();
        new WatchlightCylinder(2, 0).store(other);
        player.setItemInHand(InteractionHand.MAIN_HAND, other);
        player.tick();
        helper.assertFalse(WatchlightLoading.active(player), "another gun cannot inherit a reload");
        helper.assertValueEqual(WatchlightCylinder.of(other).remaining(), 2, "no accidental discharge");
        player.setItemInHand(InteractionHand.MAIN_HAND, gun);
        ticks(player, WatchlightItem.RELOAD_TICKS - 1);
        player.getInventory().setItem(5, ItemStack.EMPTY);
        player.tick();
        helper.assertValueEqual(WatchlightCylinder.of(gun), WatchlightCylinder.EMPTY, "nothing conjured");
        player.getInventory().setItem(5, reserve);
        ticks(player, WatchlightItem.RELOAD_TICKS);
        helper.assertTrue(reserve.isEmpty(), "partial cylinder");
        helper.assertValueEqual(WatchlightCylinder.of(gun).remaining(), 2, "use what is available");
        helper.assertValueEqual(clearBolts(player), 0, "no accidental shot while loading");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "field_weapons")
    public static void manualTopUpKeepsLiveRoundsAndWaitsForRecoil(GameTestHelper helper) {
        var gun = COIItems.WATCHLIGHT.asStack();
        var player = wielder(helper, gun);
        new WatchlightCylinder(5, 1).store(gun);
        var spare = COIItems.ORIGINIUM_SHARD.asStack(4);
        player.getInventory().setItem(4, spare);
        ticks(player, WatchlightItem.RELOAD_TICKS);
        helper.assertFalse(WatchlightLoading.active(player), "partial cylinder waits for R");
        try (var air = new TestAir(helper.getLevel(), player.blockPosition())) {
            trigger(player);
            helper.assertValueEqual(clearBolts(player), 1, "hip fire needs no use ticks");
            reload(player);
            ticks(player, WatchlightItem.RECOVERY_TICKS + 15);
            reload(player);
            trigger(player);
            helper.assertValueEqual(clearBolts(player), 0, "no fire through an open cylinder");
            helper.assertValueEqual(WatchlightCylinder.of(gun), new WatchlightCylinder(5, 2), "three live rounds stay");
            helper.assertValueEqual(spare.getCount(), 4, "no early debit");
            ticks(player, WatchlightItem.RELOAD_TICKS - 16);
            helper.assertValueEqual(WatchlightCylinder.of(gun), new WatchlightCylinder(6, 0), "fill the three vacancies");
            helper.assertValueEqual(spare.getCount(), 1, "a second R cannot double bill or restart");
            helper.assertValueEqual(air.dust(), 12, "no exhaust on reload");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "field_weapons")
    public static void cancelingTopUpDoesNotLoseTheLiveRounds(GameTestHelper helper) {
        var player = wielder(helper, COIItems.WATCHLIGHT.asStack());
        var gun = player.getMainHandItem();
        var old = new WatchlightCylinder(6, 4);
        old.store(gun);
        var spare = COIItems.ORIGINIUM_SHARD.asStack(3);
        player.getInventory().setItem(5, spare);
        aim(helper, player);
        reload(player);
        ticks(player, 19);
        player.releaseUsingItem();
        helper.assertTrue(WatchlightLoading.active(player), "lowering the sights is independent");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.tick();
        helper.assertValueEqual(WatchlightCylinder.of(gun), old, "switch cancels without discarding any rounds");
        helper.assertValueEqual(spare.getCount(), 3, "nothing paid before latch");
        player.setItemInHand(InteractionHand.MAIN_HAND, gun);
        reload(player);
        ticks(player, 24);
        spare.shrink(2);
        ticks(player, 12);
        helper.assertValueEqual(WatchlightCylinder.of(gun), new WatchlightCylinder(3, 0), "only one round left to add");
        helper.assertTrue(spare.isEmpty(), "recount at commit");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "field_weapons")
    public static void dryStaleAndVetoedShotsAreFree(GameTestHelper helper) {
        var gun = COIItems.WATCHLIGHT.asStack();
        var player = wielder(helper, gun);
        try (var air = new TestAir(helper.getLevel(), player.blockPosition())) {
            trigger(player);
            reload(player);
            ticks(player, 4);
            helper.assertFalse(WatchlightLoading.active(player), "dry with no reserve");
            player.getInventory().setItem(2, COIItems.ORIGINIUM_SHARD.asStack());
            ticks(player, WatchlightItem.RELOAD_TICKS);
            aim(helper, player);
            player.releaseUsingItem();
            new WatchlightInputPayload(player.getInventory().selected + 1, false, false).apply(player);
            new WatchlightInputPayload(player.getInventory().selected, true, false).apply(player);
            helper.assertValueEqual(clearBolts(player), 0, "releasing use, stale slots and wrong hands never fire");
            aim(helper, player);
            int[] attempts = {0};
            Consumer<EntityJoinLevelEvent> veto = event -> {
                if (event.getEntity() instanceof WatchlightBolt bolt && bolt.getOwner() == player) {
                    attempts[0]++;
                    event.setCanceled(true);
                }
            };
            NeoForge.EVENT_BUS.addListener(veto);
            try {
                trigger(player);
            } finally {
                NeoForge.EVENT_BUS.unregister(veto);
            }
            helper.assertValueEqual(attempts[0], 1, "spawn attempted and cancelled");
            helper.assertValueEqual(WatchlightCylinder.of(gun).remaining(), 1, "no lost ammunition");
            helper.assertValueEqual(gun.getDamageValue(), 0, "no wear");
            helper.assertFalse(player.getCooldowns().isOnCooldown(gun.getItem()), "no lockout");
            helper.assertValueEqual(clearBolts(player), 0, "no bolt");
            helper.assertValueEqual(air.dust(), 0, "no exhaust");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "field_weapons")
    public static void creativeCanFireWithoutShardsButMustReload(GameTestHelper helper) {
        var gun = COIItems.WATCHLIGHT.asStack();
        var player = helper.makeMockPlayer(GameType.CREATIVE);
        player.setPos(helper.absoluteVec(new Vec3(1.5, 1, 1.5)));
        player.setNoGravity(true);
        player.setItemInHand(InteractionHand.OFF_HAND, gun);
        try (var air = new TestAir(helper.getLevel(), player.blockPosition())) {
            ticks(player, WatchlightItem.RELOAD_TICKS);
            helper.assertValueEqual(WatchlightCylinder.of(gun).remaining(), 6, "creative automatic loading");
            var press = new WatchlightInputPayload(player.getInventory().selected, true, false);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
            press.apply(player);
            helper.assertValueEqual(clearBolts(player), 0, "main weapon retains controls");
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            press.apply(player);
            helper.assertValueEqual(clearBolts(player), 1, "offhand launch");
            helper.assertValueEqual(gun.getDamageValue(), 0, "no wear");
            var raised = gun.use(player.level(), player, InteractionHand.OFF_HAND);
            helper.assertTrue(raised.getResult().consumesAction(), "can raise sights during recoil");
            ticks(player, WatchlightItem.FOCUS_TICKS);
            press.apply(player);
            helper.assertValueEqual(clearBolts(player), 0, "cannot shoot again during recoil");
            player.releaseUsingItem();
            helper.assertValueEqual(clearBolts(player), 0, "release never fires");
            helper.assertValueEqual(air.dust(), 0, "no exhaust");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "field_weapons")
    public static void lanternInMainHandLeavesOffhandTriggerAndTopUpAvailable(GameTestHelper helper) {
        var player = wielder(helper, COIItems.LANTERN.asStack());
        var gun = COIItems.WATCHLIGHT.asStack();
        player.setItemInHand(InteractionHand.OFF_HAND, gun);
        var reserve = COIItems.ORIGINIUM_SHARD.asStack(3);
        player.getInventory().setItem(5, reserve);
        new WatchlightCylinder(6, 1).store(gun);
        int slot = player.getInventory().selected;
        try (var air = new TestAir(helper.getLevel(), player.blockPosition())) {
            var result = gun.use(player.level(), player, InteractionHand.OFF_HAND);
            helper.assertTrue(result.getResult().consumesAction(), "aim over the other wrist");
            ticks(player, WatchlightItem.FOCUS_TICKS);
            new WatchlightInputPayload(slot, true, false).apply(player);
            helper.assertValueEqual(clearBolts(player), 1, "one offhand shot");
            new WatchlightInputPayload(slot, true, true).apply(player);
            ticks(player, WatchlightItem.RECOVERY_TICKS + WatchlightItem.RELOAD_TICKS);
            helper.assertTrue(player.isUsingItem(), "resume sights without a new press");
            helper.assertValueEqual(WatchlightCylinder.of(gun), new WatchlightCylinder(6, 0), "remains topped up");
            helper.assertValueEqual(reserve.getCount(), 1, "two cases replaced");
            helper.assertValueEqual(air.dust(), 12, "exhaust emitted only once");
            player.releaseUsingItem();
            helper.assertValueEqual(clearBolts(player), 0, "no release shot");
        }
        helper.succeed();
    }

    private static int clearBolts(Player player) {
        var bolts = player.level().getEntitiesOfClass(WatchlightBolt.class,
                player.getBoundingBox().inflate(1), b -> b.getOwner() == player);
        bolts.forEach(WatchlightBolt::discard);
        return bolts.size();
    }

    @GameTest(template = "empty", batch = "field_weapons")
    public static void boltCarriesTheShootersArtsButOnlyMarksEnemies(GameTestHelper helper) {
        var shooter = wielder(helper, COIItems.WATCHLIGHT.asStack());
        var target = helper.spawnWithNoFreeWill(EntityType.CREEPER, 1, 1, 2);
        var bolt = shot(helper, shooter);
        var hit = bolt.damageSources().source(WatchlightBolt.DAMAGE, bolt, shooter);
        helper.assertTrue(hit.getEntity() == shooter && hit.getDirectEntity() == bolt, "owner and projectile");
        helper.assertTrue(hit.is(DamageTypeTags.IS_PROJECTILE) && !hit.is(DamageTypeTags.BYPASSES_ARMOR),
                "projectile protections still apply");
        bolt.tick();
        helper.assertTrue(bolt.isRemoved(), "spent on impact");
        helper.assertValueEqual(target.getHealth(), 12f, "base hit");
        helper.assertValueEqual(target.getEffect(MobEffects.LEVITATION).getDuration(), 10, "brief lift");
        helper.assertValueEqual(target.getEffect(MobEffects.GLOWING).getDuration(), 60, "three seconds of light");
        target.discard();
        var cow = helper.spawnWithNoFreeWill(EntityType.COW, 1, 1, 2);
        shot(helper, shooter).tick();
        helper.assertValueEqual(cow.getHealth(), 2f, "passive hit");
        helper.assertFalse(cow.hasEffect(MobEffects.GLOWING) || cow.hasEffect(MobEffects.LEVITATION), "no mark");
        cow.discard();
        var next = helper.spawnWithNoFreeWill(EntityType.CREEPER, 1, 1, 2);
        PlayerExposure.setInfection(shooter, 6000);
        shot(helper, shooter).tick();
        helper.assertTrue(Math.abs(next.getHealth() - 8.8f) < .001f, "40% magic bonus applied once");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "field_weapons")
    public static void boltCannotPierceWallsShieldsOrHurtAllies(GameTestHelper helper) {
        var shooter = wielder(helper, COIItems.WATCHLIGHT.asStack());
        var target = helper.spawnWithNoFreeWill(EntityType.HUSK, 1, 1, 2);
        helper.setBlock(1, 1, 1, Blocks.STONE);
        var wall = shot(helper, shooter);
        wall.tick();
        helper.assertTrue(wall.isRemoved() && target.getHealth() == target.getMaxHealth(), "stopped by stone");
        helper.setBlock(1, 1, 1, Blocks.AIR);
        var teams = helper.getLevel().getScoreboard();
        var team = teams.addPlayerTeam("coi_bolt_test");
        try {
            teams.addPlayerToTeam(shooter.getScoreboardName(), team);
            teams.addPlayerToTeam(target.getScoreboardName(), team);
            var ally = shot(helper, shooter);
            ally.tick();
            helper.assertTrue(!ally.isRemoved() && target.getHealth() == target.getMaxHealth(), "skips allies");
        } finally {
            teams.removePlayerTeam(team);
        }
        target.setNoGravity(true);
        target.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        target.startUsingItem(InteractionHand.OFF_HAND);
        for (int i = 0; i < 6; ++i) target.tick();
        target.setYHeadRot(180);
        helper.assertTrue(target.isBlocking(), "raised shield");
        var blocked = shot(helper, shooter);
        blocked.tick();
        helper.assertTrue(blocked.isRemoved() && target.getHealth() == target.getMaxHealth(), "shield");
        helper.assertFalse(target.hasEffect(MobEffects.GLOWING) || target.hasEffect(MobEffects.LEVITATION),
                "no effects through a shield");
        helper.succeed();
    }

    private static WatchlightBolt shot(GameTestHelper helper, Player shooter) {
        var bolt = new WatchlightBolt(helper.getLevel(), shooter);
        var origin = helper.absoluteVec(new Vec3(1.5, 1.8, .5));
        bolt.setPos(origin);
        bolt.setDeltaMovement(helper.absoluteVec(new Vec3(1.5, 1.8, 2.85)).subtract(origin));
        return bolt;
    }

    @GameTest(template = "empty", batch = "field_weapons")
    public static void spindleAndHammerFollowTheCommittedRound(GameTestHelper helper) {
        for (int i = 1; i <= 6; ++i) {
            var cylinder = new WatchlightCylinder(6, i);
            var discharge = motion(cylinder, 0, 0);
            var middle = motion(cylinder, 0, 2.75f);
            var ready = motion(cylinder, 0, 12);
            helper.assertValueEqual(discharge.degrees(), -60f * (i - 1), "start on the firing chamber");
            helper.assertValueEqual(ready.degrees(), -60f * i, "advance one sixth");
            helper.assertValueEqual(middle.degrees(), ready.degrees() + 30f, "half step");
            helper.assertTrue(middle.recoil() > 0 && middle.cock() == 0, "hammer falls before recoil ends");
            helper.assertTrue(ready.recoil() == 0 && ready.lift() == 0 && ready.open() == 0, "settled");
        }
        var aimed = WatchlightStroke.at(4, 7, .5f, 1, WatchlightItem.FOCUS_TICKS, 0, 0,
                30, 30, new WatchlightCylinder(6, 0), 0, false);
        for (int side : new int[] { -1, 1 }) {
            var grip = aimed.camera(side);
            var bead = grip.attitude().transform(new org.joml.Vector3f(12.25f, 5.125f, 0)).add(grip.center());
            helper.assertTrue(Math.abs(bead.x) < .001f && bead.y < 0 && bead.y > -.75f, "front sight just below reticle");
        }
        var partial = new WatchlightCylinder(5, 2);
        var removing = motion(partial, 12, 100);
        var seating = motion(partial, 21, 100);
        for (int slot = 0; slot < 6; slot++) {
            helper.assertTrue(removing.ejecting(slot) == (slot < 2), "only spent brass ejects");
            helper.assertTrue(seating.inLoader(slot) == (slot >= 3), "three live rounds stay behind");
        }
        var spent = new WatchlightCylinder(2, 2);
        var open = motion(spent, 11, 100);
        var out = motion(spent, 16, 100);
        var in = motion(spent, 24, 100);
        var closed = motion(spent, 36, 100);
        helper.assertTrue(open.open() == 1 && open.extractor() == 1 && open.insert() == 0, "push cases clear");
        helper.assertTrue(out.eject() == 1 && out.insert() == 0 && out.open() == 1, "empty cylinder");
        helper.assertTrue(in.insert() == 1 && in.degrees() == 0 && in.open() == 1, "seat rounds while open");
        helper.assertTrue(closed.open() == 0 && closed.tip() == 0, "return to battery");
        helper.succeed();
    }

    private static WatchlightStroke motion(WatchlightCylinder cylinder, float reload, float shot) {
        return WatchlightStroke.at(0, 0, 0, 1, 0, reload, 1, shot, 100, cylinder, 6, false);
    }

    @GameTest(template = "empty", batch = "field_weapons")
    public static void rapierUsesSheetFinsAndKeepsAPlainEdge(GameTestHelper helper) {
        var empty = ItemStack.EMPTY;
        var alloy = COIItems.ORIGINIUM_ALLOY_INGOT;
        var foil = craft(helper, "inquisition_rapier", 3, List.of(
                empty, COIItems.PUREST_ORIGINIUM.asStack(), empty,
                empty, alloy.asStack(), empty,
                empty, alloy.asStack(), empty,
                AllItems.IRON_SHEET.asStack(), AllItems.PRECISION_MECHANISM.asStack(), AllItems.IRON_SHEET.asStack(),
                empty, new ItemStack(Items.LEATHER), empty));
        helper.assertTrue(foil.is(COIItems.RAPIER.get()) && foil.is(ItemTags.SWORDS), "rapier");
        helper.assertValueEqual(foil.getMaxDamage(), 900, "alloy tier");
        helper.assertTrue(foil.getItem().isValidRepairItem(foil, alloy.asStack()), "alloy repair");
        var enchants = helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        helper.assertTrue(foil.supportsEnchantment(enchants.getOrThrow(Enchantments.SHARPNESS)), "sharpness");
        helper.assertFalse(foil.supportsEnchantment(enchants.getOrThrow(Enchantments.SWEEPING_EDGE)), "no sweep upgrade");
        helper.assertFalse(foil.canPerformAction(ItemAbilities.SWORD_SWEEP), "single target");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "field_weapons")
    public static void recoveredThrustFindsAMarkedEnemy(GameTestHelper helper) {
        var level = helper.getLevel();
        var foil = COIItems.RAPIER.asStack();
        var player = wielder(helper, foil);
        var mob = EntityType.CREEPER.create(level);
        mob.setPos(player.position().add(0, 0, 2));
        recover(player);
        helper.assertValueEqual(player.getAttributeValue(Attributes.ATTACK_DAMAGE), 5.0, "point damage");
        helper.assertValueEqual(player.getAttributeValue(Attributes.ATTACK_SPEED), 2.0, "two thrusts per second");
        player.attack(mob);
        helper.assertValueEqual(mob.getHealth(), 15f, "unmarked");
        mob.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
        var source = level.damageSources().playerAttack(player);
        helper.assertValueEqual(foil.getItem().getAttackDamageBonus(mob, 5, source), 0f, "early attack");
        for (int i = 0; i < 10; ++i) player.tick();
        var animal = EntityType.PIG.create(level);
        animal.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0));
        helper.assertValueEqual(foil.getItem().getAttackDamageBonus(animal, 5, source), 0f, "lit bystander");
        mob.invulnerableTime = 0;
        player.attack(mob);
        helper.assertValueEqual(mob.getHealth(), 8f, "two extra points against lit enemies");
        helper.assertValueEqual(foil.getDamageValue(), 2, "one wear each");
        helper.assertTrue(mob.hasEffect(MobEffects.GLOWING), "does not consume other players' marks");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "field_weapons")
    public static void mechanicalCraftersMountTheRoseGlass(GameTestHelper helper) {
        var empty = ItemStack.EMPTY;
        var sheet = AllItems.IRON_SHEET;
        var lamp = craft(helper, "inquisition_lantern", 3, List.of(
                empty, new ItemStack(Items.CHAIN), empty,
                sheet.asStack(), COIItems.PUREST_ORIGINIUM.asStack(), sheet.asStack(),
                new ItemStack(Items.PINK_STAINED_GLASS), new ItemStack(Items.SEA_LANTERN),
                new ItemStack(Items.PINK_STAINED_GLASS),
                empty, COIItems.ORIGINIUM_ALLOY_INGOT.asStack(), empty));
        helper.assertTrue(lamp.is(COIItems.LANTERN.get()) && lamp.getMaxStackSize() == 1, "one lantern");
        helper.succeed();
    }

    // The out-of-range control needs a loaded cell more than ten blocks from the player.
    @GameTest(template = "test_geode", batch = "field_weapons")
    public static void handLightRevealsNearbyCrystalsAndSentinels(GameTestHelper helper) {
        var player = wielder(helper, COIItems.RAPIER.asStack());
        player.setPos(helper.absoluteVec(new Vec3(16.5, 2, 16.5)));
        var lamp = COIItems.LANTERN.asStack();
        var visible = COIEntityTypes.INFECTED_SPIDER.get().create(helper.getLevel());
        var hidden = COIEntityTypes.INFECTED_STRAY.get().create(helper.getLevel());
        var growing = EntityType.ZOMBIE.create(helper.getLevel());
        var normal = EntityType.CREEPER.create(helper.getLevel());
        growing.setData(COIAttachments.CRYSTAL_GROWTH, 48);
        var ray = COIEntityTypes.TIDE_SKIMMER.get().create(helper.getLevel());
        var warden = COIEntityTypes.BELL_WARDEN.get().create(helper.getLevel());
        var mobs = List.of(visible, hidden, growing, normal, ray, warden);
        try {
            for (var mob : mobs) {
                mob.setPos(player.position().add(0, 0, mob == hidden ? 10.25 : 2));
                helper.assertTrue(helper.getLevel().addFreshEntity(mob), "lantern test entity added");
            }
            player.getInventory().setItem(2, lamp);
            player.tickCount = 40;
            player.getInventory().tick();
            helper.assertFalse(visible.hasEffect(MobEffects.GLOWING), "packed lights stay dark");
            player.getInventory().setItem(2, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.OFF_HAND, lamp);
            player.tickCount = 41;
            player.getInventory().tick();
            helper.assertFalse(visible.hasEffect(MobEffects.GLOWING), "wait for pulse");
            player.tickCount = 80;
            player.getInventory().tick();
            helper.assertTrue(visible.hasEffect(MobEffects.GLOWING) && growing.hasEffect(MobEffects.GLOWING),
                    "the off hand outlines infected and changing hosts");
            helper.assertTrue(ray.hasEffect(MobEffects.GLOWING) && warden.hasEffect(MobEffects.GLOWING),
                    "both ruin sentinels respond to the lantern");
            helper.assertFalse(hidden.hasEffect(MobEffects.GLOWING) || normal.hasEffect(MobEffects.GLOWING),
                    "range and species filter");
            visible.removeEffect(MobEffects.GLOWING);
            growing.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300));
            player.setItemInHand(InteractionHand.MAIN_HAND, COIItems.TIDESPLITTER.asStack());
            player.getInventory().tick();
            helper.assertFalse(visible.hasEffect(MobEffects.GLOWING), "a sheathed lamp leaves two hands free");
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            player.setItemInHand(InteractionHand.MAIN_HAND, lamp);
            player.getInventory().tick();
            helper.assertTrue(visible.hasEffect(MobEffects.GLOWING), "main hand");
            helper.assertValueEqual(growing.getEffect(MobEffects.GLOWING).getDuration(), 300, "long glow preserved");
        } finally {
            for (var mob : mobs) mob.discard();
        }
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
