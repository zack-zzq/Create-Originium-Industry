package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.oridust.PlayerExposure;
import com.mealuet.create_originium_industry.index.COIEntityTypes;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.index.COITags;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class InfectedMobGameTests {
    private static final BlockPos HERE = new BlockPos(1, 1, 1);

    private record Host(EntityType<? extends Monster> base, EntityType<? extends Monster> infected, int health) {}

    private static List<Host> hosts() {
        return List.of(new Host(EntityType.ZOMBIE, COIEntityTypes.INFECTED_ZOMBIE.get(), 28),
                new Host(EntityType.SKELETON, COIEntityTypes.INFECTED_SKELETON.get(), 26),
                new Host(EntityType.STRAY, COIEntityTypes.INFECTED_STRAY.get(), 26),
                new Host(EntityType.CREEPER, COIEntityTypes.INFECTED_CREEPER.get(), 26),
                new Host(EntityType.SPIDER, COIEntityTypes.INFECTED_SPIDER.get(), 22));
    }

    @GameTest(template = "empty", batch = "infected")
    public static void hostsKeepAnatomyTagsAndIdentity(GameTestHelper helper) {
        var world = helper.getLevel();
        for (var host : hosts()) {
            var type = host.infected;
            var mob = type.create(world);
            var base = host.base.create(world);
            helper.assertTrue(type.is(COITags.EntityTypes.INFECTED), "infected type");
            helper.assertFalse(host.base.is(COITags.EntityTypes.INFECTED), "unaffected host");
            helper.assertValueEqual(type.getCategory(), MobCategory.MONSTER, "monster cap");
            helper.assertValueEqual(SpawnPlacements.getPlacementType(type), SpawnPlacementTypes.ON_GROUND, "ground");
            helper.assertValueEqual(mob.getBbWidth(), base.getBbWidth(), "width");
            helper.assertValueEqual(mob.getBbHeight(), base.getBbHeight(), "height");
            helper.assertValueEqual(mob.getEyeHeight(), base.getEyeHeight(), "eye level");
            helper.assertValueEqual(mob.getMaxHealth(), (float) host.health, "health");
            helper.assertTrue(mob.getMaxHealth() > base.getMaxHealth(), "extra health");
            for (var tag : List.of(EntityTypeTags.UNDEAD, EntityTypeTags.ARTHROPOD, EntityTypeTags.SKELETONS,
                    EntityTypeTags.ZOMBIES, EntityTypeTags.FREEZE_IMMUNE_ENTITY_TYPES)) {
                helper.assertValueEqual(type.is(tag), host.base.is(tag), tag.toString());
            }
            var egg = SpawnEggItem.byId(type);
            helper.assertTrue(egg != null && egg.getType(egg.getDefaultInstance()) == type, "spawn egg");
            var data = new CompoundTag();
            mob.setHealth(12);
            helper.assertTrue(mob.save(data), "save mob");
            var saved = EntityType.create(data, world).orElseThrow();
            helper.assertTrue(saved.getType() == type && saved instanceof Monster m && m.getHealth() == 12, "reload");
            for (String locale : List.of("en_us", "zh_cn")) {
                var lang = TestResources.readJson(TestResources.ASSETS + "lang/" + locale + ".json");
                helper.assertTrue(lang.has(type.getDescriptionId()) && lang.has(egg.getDescriptionId()), locale);
            }
        }
        helper.assertValueEqual(TestResources.pngSize(TestResources.ASSETS + "textures/entity/originium_infection.png"),
                new TestResources.PngSize(64, 32), "shale and crystal atlas");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "infected")
    public static void variantsFollowLocalSpawnListsAndPollution(GameTestHelper helper) {
        var world = helper.getLevel();
        var pos = helper.absolutePos(HERE);
        int before = OriginiumDustManager.getDustAt(world, pos);
        try {
            for (var host : hosts()) {
                var base = new SpawnerData(host.base, 100, 4, 4);
                var pool = WeightedRandomList.create(base);
                OriginiumDustManager.setDustAt(world, pos, 0, DustReason.DEBUG);
                var clean = EventHooks.getPotentialSpawns(world, MobCategory.MONSTER, pos, pool);
                helper.assertTrue(clean.unwrap().size() == 2 && clean.unwrap().contains(base), "no extra species");
                var rare = clean.unwrap().stream().filter(s -> s.type == host.infected).findFirst().orElseThrow();
                helper.assertTrue(EventHooks.getPotentialSpawns(world, MobCategory.MONSTER, pos, pool)
                        .unwrap().contains(rare), "second spawn pass accepts the chosen entry");
                helper.assertValueEqual(EventHooks.getPotentialSpawns(world, MobCategory.MONSTER, pos, clean)
                        .unwrap().size(), 2, "respect preexisting entries");
                OriginiumDustManager.setDustAt(world, pos, COIConfig.DUST_LEVEL_MEDIUM.get(), DustReason.DEBUG);
                var increased = EventHooks.getPotentialSpawns(world, MobCategory.MONSTER, pos, pool).unwrap()
                        .stream().filter(s -> s.type == host.infected).findFirst().orElseThrow();
                helper.assertTrue(increased.getWeight().asInt() > rare.getWeight().asInt(), "higher weight");
                helper.assertValueEqual(increased.maxCount, 2, "small groups");
            }
            var other = WeightedRandomList.create(new SpawnerData(EntityType.SLIME, 40, 1, 2));
            helper.assertValueEqual(EventHooks.getPotentialSpawns(world, MobCategory.MONSTER, pos, other)
                    .unwrap(), other.unwrap(), "no host, no infection");
        } finally {
            OriginiumDustManager.setDustAt(world, pos, before, DustReason.DEBUG);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "infected")
    public static void regenerationIsSmallAndPeriodic(GameTestHelper helper) {
        for (var host : hosts()) {
            var mob = host.infected.create(helper.getLevel());
            mob.setHealth(10);
            mob.tickCount = 99;
            NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(mob));
            helper.assertValueEqual(mob.getHealth(), 10f, "wait for the next pulse");
            mob.tickCount++;
            NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(mob));
            helper.assertValueEqual(mob.getHealth(), 11f, "half a heart per pulse");
            mob.tickCount += 100;
            mob.hurtTime = 4;
            NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(mob));
            helper.assertValueEqual(mob.getHealth(), 11f, "no healing during hurt animation");
            var base = host.base.create(helper.getLevel());
            base.setHealth(10);
            base.tickCount = 100;
            NeoForge.EVENT_BUS.post(new EntityTickEvent.Post(base));
            helper.assertValueEqual(base.getHealth(), 10f, "normal host unaffected");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "infected")
    public static void onlyDamagingHitsRaiseExposureAndProtectionWorks(GameTestHelper helper) {
        var world = helper.getLevel();
        var sources = world.damageSources();
        for (var host : hosts()) {
            var attacker = host.infected.create(world);
            var hit = sources.mobAttack(attacker);
            if (host.base == EntityType.SKELETON || host.base == EntityType.STRAY) {
                var arrow = new Arrow(world, attacker, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
                hit = sources.arrow(arrow, attacker);
            } else if (host.base == EntityType.CREEPER) {
                hit = sources.explosion(attacker, attacker);
            }
            var victim = helper.makeMockPlayer(GameType.SURVIVAL);
            victim.hurt(hit, 3);
            helper.assertValueEqual(PlayerExposure.getExposure(victim), 40, "one hit");
            victim.hurt(hit, 3);
            helper.assertValueEqual(PlayerExposure.getExposure(victim), 40, "invulnerable frames");
            var protectedPlayer = helper.makeMockPlayer(GameType.SURVIVAL);
            protectedPlayer.setItemSlot(EquipmentSlot.HEAD, COIItems.ORIGINIUM_RESPIRATOR.asStack());
            protectedPlayer.setItemSlot(EquipmentSlot.CHEST, COIItems.ORIGINIUM_SEALED_CANISTER.asStack());
            protectedPlayer.hurt(hit, 3);
            helper.assertValueEqual(PlayerExposure.getExposure(protectedPlayer), 18, "55% reduction");
            var creative = helper.makeMockPlayer(GameType.CREATIVE);
            creative.hurt(hit, 3);
            helper.assertValueEqual(PlayerExposure.getExposure(creative), 0, "creative");
            var uninfected = helper.makeMockPlayer(GameType.SURVIVAL);
            uninfected.hurt(sources.mobAttack(host.base.create(world)), 3);
            helper.assertValueEqual(PlayerExposure.getExposure(uninfected), 0, "ordinary attack");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "infected")
    public static void blockedAndAbsorbedHitsAreSafe(GameTestHelper helper) {
        var level = helper.getLevel();
        var zombie = COIEntityTypes.INFECTED_ZOMBIE.get().create(level);
        var victim = helper.makeMockPlayer(GameType.SURVIVAL);
        var pos = helper.absolutePos(HERE);
        victim.moveTo(pos.getX(), pos.getY(), pos.getZ(), 0, 0);
        victim.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        victim.startUsingItem(InteractionHand.OFF_HAND);
        for (int i = 0; i < 6; ++i) victim.tick();
        zombie.setPos(victim.position().add(victim.getLookAngle().scale(1.5)));
        var hit = level.damageSources().mobAttack(zombie);
        helper.assertTrue(victim.isDamageSourceBlocked(hit), "raised shield faces the attack");
        victim.hurt(hit, 4);
        helper.assertValueEqual(PlayerExposure.getExposure(victim), 0, "shield block");
        var absorbed = helper.makeMockPlayer(GameType.SURVIVAL);
        absorbed.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(12);
        absorbed.setAbsorptionAmount(12);
        absorbed.hurt(hit, 4);
        helper.assertTrue(absorbed.getAbsorptionAmount() < 12, "absorption consumed");
        helper.assertValueEqual(PlayerExposure.getExposure(absorbed), 0, "no health lost");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "infected")
    public static void killedHostsScatterOnceAndYieldBothMaterials(GameTestHelper helper) {
        var world = helper.getLevel();
        var pos = helper.absolutePos(HERE);
        int before = OriginiumDustManager.getDustAt(world, pos);
        try {
            for (var host : hosts()) {
                OriginiumDustManager.setDustAt(world, pos, 0, DustReason.DEBUG);
                var mob = helper.spawnWithNoFreeWill(host.infected, HERE);
                mob.kill();
                helper.assertValueEqual(OriginiumDustManager.getDustAt(world, pos), 80, "one death burst");
                var drops = world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(.5));
                for (var material : List.of(COIItems.ORIGINIUM_SHARD, COIItems.ORIGINIUM_DUST)) {
                    int total = drops.stream().map(ItemEntity::getItem).filter(stack -> stack.is(material.get()))
                            .mapToInt(ItemStack::getCount).sum();
                    helper.assertValueEqual(total, 1, material.getId().toString());
                }
                drops.forEach(ItemEntity::discard);
                mob.discard();
            }
            OriginiumDustManager.setDustAt(world, pos, 0, DustReason.DEBUG);
            var ordinary = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, HERE);
            ordinary.kill();
            helper.assertValueEqual(OriginiumDustManager.getDustAt(world, pos), 0, "ordinary mob");
            helper.assertTrue(world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(.5)).stream()
                    .noneMatch(e -> e.getItem().is(COITags.Items.ORIGINIUM_MATERIALS)), "no bonus drops");
        } finally {
            OriginiumDustManager.setDustAt(world, pos, before, DustReason.DEBUG);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "infected")
    public static void creeperDetonationSpreadsDustWithoutFarmingLoot(GameTestHelper helper) {
        var world = helper.getLevel();
        var pos = helper.absolutePos(HERE);
        int before = OriginiumDustManager.getDustAt(world, pos);
        try {
            OriginiumDustManager.setDustAt(world, pos, 0, DustReason.DEBUG);
            var mob = helper.spawnWithNoFreeWill(COIEntityTypes.INFECTED_CREEPER.get(), HERE);
            world.explode(mob, mob.getX(), mob.getY(), mob.getZ(), 1, Level.ExplosionInteraction.NONE);
            mob.discard();
            helper.assertValueEqual(OriginiumDustManager.getDustAt(world, pos), 80, "infected explosion");
            helper.assertTrue(world.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1)).isEmpty(),
                    "no drops for an explosion");
        } finally {
            OriginiumDustManager.setDustAt(world, pos, before, DustReason.DEBUG);
        }
        helper.succeed();
    }
}
