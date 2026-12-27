package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.core.oridust.DustLevel;
import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.oridust.internal.MobCrystallization;
import com.mealuet.create_originium_industry.index.COIAttachments;
import com.mealuet.create_originium_industry.index.COIEntityTypes;
import com.mealuet.create_originium_industry.network.CrystalGrowthPayload;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.function.Consumer;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class CrystalConversionGameTests {
    private static final BlockPos HERE = new BlockPos(1, 1, 1);

    private static void tick(Monster mob) {
        MobCrystallization.tick(new EntityTickEvent.Post(mob));
        mob.tickCount++;
    }

    @GameTest(template = "empty", batch = "crystallization")
    public static void highRiskStartsVisibleGrowthAndCleanAirReversesIt(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(HERE);
        int before = OriginiumDustManager.getDustAt(level, pos);
        helper.assertValueEqual(MobCrystallization.chance(DustLevel.MEDIUM, 1), 0.0, "medium is safe");
        helper.assertValueEqual(MobCrystallization.chance(DustLevel.HIGH, .06), .06, "high");
        helper.assertValueEqual(MobCrystallization.chance(DustLevel.CRITICAL, .06), .18, "critical");
        helper.assertValueEqual(MobCrystallization.chance(DustLevel.CRITICAL, 1), 1.0, "capped");
        try {
            var mob = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, HERE);
            // Select a deterministic winning roll while retaining the real chance and risk checks.
            long seed = 0;
            while (RandomSource.create(seed).nextDouble() >= .06) seed++;
            mob.getRandom().setSeed(seed);
            mob.tickCount = Math.floorMod(-mob.getId(), 200);
            OriginiumDustManager.setDustAt(level, pos, 3999, DustReason.DEBUG);
            tick(mob);
            helper.assertFalse(mob.hasData(COIAttachments.CRYSTAL_GROWTH), "no growth below high");
            mob.tickCount += 199;
            OriginiumDustManager.setDustAt(level, pos, 4000, DustReason.DEBUG);
            for (int i = 0; i < 120; i++) {
                tick(mob);
                float start = MobCrystallization.fraction(mob, 0);
                float middle = MobCrystallization.fraction(mob, .5f);
                helper.assertTrue(start > 0 && start < middle && middle < 1, "smooth growth");
            }
            helper.assertValueEqual(MobCrystallization.fraction(mob, 0), .5f, "half way");
            helper.assertValueEqual(mob.getMaxHealth(), 20f, "host until completion");
            mob.tickCount = 200;
            OriginiumDustManager.setDustAt(level, pos, 1000, DustReason.DEBUG);
            tick(mob);
            helper.assertTrue(MobCrystallization.fraction(mob, .5f) < MobCrystallization.fraction(mob, 0), "recede");
            for (int i = 1; i < 60; i++) tick(mob);
            helper.assertFalse(mob.hasData(COIAttachments.CRYSTAL_GROWTH), "rescued without lingering state");
            helper.assertTrue(mob.isAlive(), "original survives");
        } finally {
            OriginiumDustManager.setDustAt(level, pos, before, DustReason.DEBUG);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystallization")
    public static void growthSurvivesUnloadingAndTracking(GameTestHelper helper) {
        var mob = EntityType.STRAY.create(helper.getLevel());
        for (int signed : List.of(137, -57)) {
            MobCrystallization.setClock(mob, signed);
            var data = new CompoundTag();
            helper.assertTrue(mob.save(data), "saved stray");
            var loaded = EntityType.create(data, helper.getLevel()).orElseThrow();
            helper.assertValueEqual(loaded.getData(COIAttachments.CRYSTAL_GROWTH), signed, "clock");
            var snapshot = new CrystalGrowthPayload(mob, signed);
            var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
            try {
                CrystalGrowthPayload.STREAM_CODEC.encode(buffer, snapshot);
                helper.assertValueEqual(CrystalGrowthPayload.STREAM_CODEC.decode(buffer), snapshot, "tracking packet");
            } finally {
                buffer.release();
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystallization")
    public static void conversionSetsYawBeforeTrackingAndKeepsHostWhenVetoed(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(HERE);
        int before = OriginiumDustManager.getDustAt(level, pos);
        var host = helper.spawn(EntityType.SKELETON, HERE);
        host.setYHeadRot(173f);
        host.setYBodyRot(179f);
        host.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        float[] angles = {0, 0};
        Consumer<EntityJoinLevelEvent> veto = event -> {
            if (event.getEntity() instanceof Monster m && m.getType() == COIEntityTypes.INFECTED_SKELETON.get()
                    && m.blockPosition().equals(host.blockPosition())) {
                angles[0] = m.getYHeadRot();
                angles[1] = m.yBodyRot;
                event.setCanceled(true);
            }
        };
        NeoForge.EVENT_BUS.addListener(veto);
        try {
            OriginiumDustManager.setDustAt(level, pos, 8000, DustReason.DEBUG);
            MobCrystallization.setClock(host, MobCrystallization.DURATION - 1);
            tick(host);
            helper.assertValueEqual(angles[0], 173f, "head at spawn");
            helper.assertValueEqual(angles[1], 179f, "body at spawn");
            helper.assertTrue(host.isAlive() && host.getMainHandItem().is(Items.BOW), "intact after veto");
            helper.assertFalse(host.hasData(COIAttachments.CRYSTAL_GROWTH), "growth cleared on veto");
        } finally {
            NeoForge.EVENT_BUS.unregister(veto);
            OriginiumDustManager.setDustAt(level, pos, before, DustReason.DEBUG);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "crystallization")
    public static void conversionPreservesMobAndDoesNotPayDeathLoot(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(HERE);
        int before = OriginiumDustManager.getDustAt(level, pos);
        var around = new AABB(pos).inflate(.4);
        var originals = List.of(EntityType.ZOMBIE, EntityType.SKELETON, EntityType.CREEPER, EntityType.SPIDER, EntityType.STRAY);
        var variants = List.of(COIEntityTypes.INFECTED_ZOMBIE.get(), COIEntityTypes.INFECTED_SKELETON.get(),
                COIEntityTypes.INFECTED_CREEPER.get(), COIEntityTypes.INFECTED_SPIDER.get(), COIEntityTypes.INFECTED_STRAY.get());
        try {
            OriginiumDustManager.setDustAt(level, pos, 8000, DustReason.DEBUG);
            for (int i = 0; i < originals.size(); ++i) {
                var expected = variants.get(i);
                var host = helper.spawn(originals.get(i), HERE);
                boolean disabled = i % 2 == 0;
                host.setNoAi(disabled);
                var name = Component.literal("specimen " + i);
                host.setCustomName(name);
                host.setPersistenceRequired();
                if (host instanceof Zombie zombie) zombie.setBaby(true);
                if (host instanceof Creeper creeper) {
                    var charge = new CompoundTag();
                    creeper.addAdditionalSaveData(charge);
                    charge.putBoolean("powered", true);
                    creeper.readAdditionalSaveData(charge);
                    creeper.setSwellDir(1);
                    MobCrystallization.setClock(host, MobCrystallization.DURATION - 1);
                    tick(host);
                    helper.assertTrue(host.isAlive(), "a running fuse cannot be reset by conversion");
                    creeper.setSwellDir(-1);
                }
                host.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                host.setHealth(host.getMaxHealth() / 2);
                host.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200));
                MobCrystallization.setClock(host, MobCrystallization.DURATION - 1);
                tick(host);
                var alive = level.getEntitiesOfClass(Monster.class, around, m -> name.equals(m.getCustomName()));
                helper.assertValueEqual(alive.size(), 1, "one replacement");
                var result = alive.getFirst();
                helper.assertTrue(host.isRemoved() && result.getType() == expected, "right type");
                helper.assertValueEqual(result.getHealth(), result.getMaxHealth() / 2, "relative health");
                helper.assertTrue(result.isNoAi() == disabled && result.isPersistenceRequired(), "AI and persistence");
                helper.assertTrue(result.getMainHandItem().is(Items.BOW), "equipment");
                helper.assertTrue(result.hasEffect(MobEffects.GLOWING), "effects");
                if (result instanceof Zombie z) helper.assertTrue(z.isBaby(), "baby");
                if (result instanceof Creeper c) helper.assertTrue(c.isPowered(), "charged");
                helper.assertFalse(result.hasData(COIAttachments.CRYSTAL_GROWTH), "no reinfection");
                result.discard();
            }
            helper.assertValueEqual(OriginiumDustManager.getDustAt(level, pos), 8000, "no death burst");
            helper.assertTrue(level.getEntitiesOfClass(ItemEntity.class, around).isEmpty(), "no loot or copied gear");
        } finally {
            OriginiumDustManager.setDustAt(level, pos, before, DustReason.DEBUG);
        }
        helper.succeed();
    }
}
