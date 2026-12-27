package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.core.oridust.CrystalCoverage;
import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.InfectionStage;
import com.mealuet.create_originium_industry.core.oridust.OriginiumDustManager;
import com.mealuet.create_originium_industry.core.oridust.PlayerExposure;
import com.mealuet.create_originium_industry.core.oridust.internal.PlayerExposureHandler;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.network.CrystalCoveragePayload;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class PlayerCrystalGameTests {
    private static final BlockPos HERE = new BlockPos(1, 1, 1);

    private static Player survivor(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(Vec3.atBottomCenterOf(helper.absolutePos(HERE)));
        return player;
    }

    @GameTest(template = "empty", batch = "player_crystals")
    public static void prolongedExposureStartsDiseaseAndSymptomsPersistInCleanAir(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(HERE);
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "coi-course"));
        player.setPos(Vec3.atBottomCenterOf(pos));
        var check = new PlayerTickEvent.Post(player);
        int before = OriginiumDustManager.getDustAt(level, pos);
        int interval = COIConfig.EFFECT_CHECK_INTERVAL.get();
        try {
            OriginiumDustManager.setDustAt(level, pos, 8000, DustReason.DEBUG);
            for (int i = 1; i <= 125; ++i) {
                player.tickCount = i * interval;
                PlayerExposureHandler.onPlayerTick(check);
            }
            helper.assertValueEqual(PlayerExposure.getExposure(player), 500, "two minutes of critical air");
            helper.assertValueEqual(PlayerExposure.getInfection(player), 0, "threshold is exclusive");
            for (int i = 0; i < 67; i++) {
                player.tickCount += interval;
                PlayerExposureHandler.onPlayerTick(check);
            }
            helper.assertValueEqual(PlayerExposure.getInfection(player), 201, "three per check");
            helper.assertTrue(player.hasEffect(MobEffects.WEAKNESS), "stage one");
            OriginiumDustManager.setDustAt(level, pos, 4000, DustReason.DEBUG);
            PlayerExposureHandler.onPlayerTick(check);
            helper.assertValueEqual(PlayerExposure.getInfection(player), 203, "two at high");
            player.setItemSlot(EquipmentSlot.HEAD, COIItems.ORIGINIUM_RESPIRATOR.asStack());
            player.setItemSlot(EquipmentSlot.CHEST, COIItems.ORIGINIUM_FILTER_CANISTER.asStack());
            PlayerExposureHandler.onPlayerTick(check);
            helper.assertValueEqual(PlayerExposure.getInfection(player), 204, "gear slows progression");
            OriginiumDustManager.setDustAt(level, pos, 0, DustReason.DEBUG);
            PlayerExposure.setExposure(player, 5);
            player.removeAllEffects();
            PlayerExposureHandler.onPlayerTick(check);
            helper.assertValueEqual(PlayerExposure.getExposure(player), 0, "air clears");
            helper.assertValueEqual(PlayerExposure.getInfection(player), 204, "lasting illness");
            helper.assertTrue(player.hasEffect(MobEffects.WEAKNESS), "symptoms return even in clear air");
        } finally {
            OriginiumDustManager.setDustAt(level, pos, before, DustReason.DEBUG);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "player_crystals")
    public static void onlyLostHealthAcceleratesDiseaseAndGearReducesGains(GameTestHelper helper) {
        var level = helper.getLevel();
        var pos = helper.absolutePos(HERE);
        int before = OriginiumDustManager.getDustAt(level, pos);
        var hit = level.damageSources().generic();
        try {
            OriginiumDustManager.setDustAt(level, pos, 0, DustReason.DEBUG);
            var clean = survivor(helper);
            clean.hurt(hit, 4);
            helper.assertValueEqual(PlayerExposure.getExposure(clean), 0, "healthy in clean air");
            helper.assertValueEqual(PlayerExposure.getInfection(clean), 0, "no spontaneous disease");
            var ill = survivor(helper);
            PlayerExposure.setInfection(ill, 799);
            ill.hurt(hit, 4);
            helper.assertValueEqual(PlayerExposure.getInfection(ill), 807, "illness advances from wounds");
            helper.assertValueEqual(PlayerExposure.getStage(ill), InfectionStage.RESTRICTED, "next stage");
            OriginiumDustManager.setDustAt(level, pos, 4000, DustReason.DEBUG);
            var fresh = survivor(helper);
            fresh.hurt(hit, 4);
            helper.assertValueEqual(PlayerExposure.getExposure(fresh), 20, "open wound");
            helper.assertValueEqual(PlayerExposure.getInfection(fresh), 0, "exposure precedes disease");
            fresh.hurt(hit, 4);
            helper.assertValueEqual(PlayerExposure.getExposure(fresh), 20, "invulnerable frames");
            var protectedPlayer = survivor(helper);
            protectedPlayer.setItemSlot(EquipmentSlot.HEAD, COIItems.ORIGINIUM_RESPIRATOR.asStack());
            protectedPlayer.setItemSlot(EquipmentSlot.CHEST, COIItems.ORIGINIUM_FILTER_CANISTER.asStack());
            PlayerExposure.setExposure(protectedPlayer, 500);
            protectedPlayer.hurt(hit, 4);
            helper.assertValueEqual(PlayerExposure.getExposure(protectedPlayer), 510, "protected exposure");
            helper.assertValueEqual(PlayerExposure.getInfection(protectedPlayer), 5, "protected infection");
            var absorbed = survivor(helper);
            absorbed.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(6);
            absorbed.setAbsorptionAmount(6);
            PlayerExposure.setInfection(absorbed, 600);
            absorbed.hurt(hit, 4);
            helper.assertValueEqual(PlayerExposure.getExposure(absorbed), 0, "yellow hearts");
            helper.assertValueEqual(PlayerExposure.getInfection(absorbed), 600, "no wound");
            var partial = survivor(helper);
            partial.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(2);
            partial.setAbsorptionAmount(2);
            partial.hurt(hit, 4);
            helper.assertValueEqual(PlayerExposure.getExposure(partial), 10, "half absorbed");
            var heavy = survivor(helper);
            PlayerExposure.setInfection(heavy, 200);
            heavy.hurt(hit, 15);
            helper.assertValueEqual(PlayerExposure.getInfection(heavy), 220, "cap per hit");
        } finally {
            OriginiumDustManager.setDustAt(level, pos, before, DustReason.DEBUG);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "player_crystals")
    public static void onlyAttributedMagicBenefitsFromEachStage(GameTestHelper helper) {
        var level = helper.getLevel();
        var caster = survivor(helper);
        var sources = level.damageSources();
        var arrow = new Arrow(level, caster, new ItemStack(Items.ARROW), new ItemStack(Items.BOW));
        var potion = EntityType.POTION.create(level);
        int[] thresholds = {199, 200, 800, 2500, 6000};
        for (int stage = 0; stage < thresholds.length; stage++) {
            PlayerExposure.setInfection(caster, thresholds[stage]);
            helper.assertValueEqual(PlayerExposure.getStage(caster).magicBonusPercent(), 10 * stage, "percentage");
            for (var source : java.util.List.of(sources.source(DamageTypes.MAGIC, caster),
                    sources.indirectMagic(potion, caster))) {
                var target = EntityType.COW.create(level);
                target.hurt(source, 5);
                helper.assertTrue(Math.abs(target.getHealth() - (5 - .5f * stage)) < .0001f,
                        "magic damage for stage " + stage + " from " + source);
            }
        }
        for (var source : java.util.List.of(sources.playerAttack(caster), sources.arrow(arrow, caster), sources.magic())) {
            var target = EntityType.COW.create(level);
            target.hurt(source, 5);
            helper.assertValueEqual(target.getHealth(), 5f, "physical and unowned damage unchanged");
        }
        caster.hurt(sources.indirectMagic(potion, caster), 5);
        helper.assertValueEqual(caster.getHealth(), 15f, "self damage unchanged");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "player_crystals")
    public static void stagePacketsRevealOnlyAppearanceAndReversalsStayContinuous(GameTestHelper helper) {
        var player = survivor(helper);
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess());
        try {
            for (int i = 0; i <= 4; ++i) {
                var snapshot = new CrystalCoveragePayload(player.getUUID(), i, true);
                CrystalCoveragePayload.STREAM_CODEC.encode(buffer, snapshot);
                helper.assertValueEqual(buffer.readableBytes(), 18, "UUID, public stage and animation flag");
                helper.assertValueEqual(CrystalCoveragePayload.STREAM_CODEC.decode(buffer), snapshot, "stage packet");
            }
        } finally {
            buffer.release();
        }
        CrystalCoverage.show(player, 2, false);
        helper.assertValueEqual(CrystalCoverage.of(player).at(player.tickCount, 0), 2f, "late tracking");
        CrystalCoverage.show(player, 4, true);
        var growing = CrystalCoverage.of(player);
        float last = 2;
        for (int i = 1; i <= 96; ++i) {
            float value = growing.at(player.tickCount + i / 4, i % 4 / 4f);
            helper.assertTrue(value > last && value <= 3, "smooth intermediate frames");
            last = value;
        }
        player.tickCount += 24;
        CrystalCoverage.show(player, 1, true);
        var shrinking = CrystalCoverage.of(player);
        helper.assertValueEqual(shrinking.at(player.tickCount, 0), last, "no pop on reversal");
        helper.assertValueEqual(shrinking.at(player.tickCount + 48, 0), 1f, "receded");
        helper.assertValueEqual(PlayerExposure.getInfection(player), 0, "appearance cannot set disease");
        helper.succeed();
    }
}
