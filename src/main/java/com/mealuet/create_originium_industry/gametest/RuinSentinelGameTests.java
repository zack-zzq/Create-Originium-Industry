package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.entity.BellWarden;
import com.mealuet.create_originium_industry.entity.RuinSentinel;
import com.mealuet.create_originium_industry.entity.AegirSentinel;
import com.mealuet.create_originium_industry.index.COIEntityTypes;
import com.mealuet.create_originium_industry.index.COITags;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class RuinSentinelGameTests {
    private RuinSentinelGameTests() {}

    @GameTest(template = "test_workshop", batch = "coastal_sentries")
    public static void guardPostsPersistButAttackPhasesReset(GameTestHelper h) {
        var home = h.absolutePos(new BlockPos(4, 2, 4));
        for (var type : List.of(COIEntityTypes.TIDE_SKIMMER.get(), COIEntityTypes.BELL_WARDEN.get(),
                COIEntityTypes.BELL_MEDUSA.get(), COIEntityTypes.RIVET_PINCER.get(),
                COIEntityTypes.FOG_LANTERN.get(), COIEntityTypes.WINCH_HOUND.get())) {
            var sentry = type.create(h.getLevel());
            sentry.moveTo(home, 0, 0);
            sentry.guard(home);
            var tag = sentry.saveWithoutId(new CompoundTag());
            var copy = type.create(h.getLevel());
            copy.load(tag);
            h.assertTrue(copy.isPersistenceRequired(), "structure defenders persist");
            h.assertValueEqual(copy.getRestrictCenter(), home, "retains station");
            h.assertTrue(copy.isWithinRestriction(home.east(8)), "local patrol");
            h.assertFalse(copy.isWithinRestriction(home.east(16)), "limited pursuit");
            h.assertValueEqual(copy.action(), RuinSentinel.Pose.IDLE, "fresh encounter");
            h.assertTrue(type.is(COITags.EntityTypes.RUIN_SENTINELS), "lantern tag");
            h.assertFalse(type.is(COITags.EntityTypes.INFECTED), "no infected dust");
            h.assertTrue(SpawnEggItem.byId(type) != null, "spawn egg");
        }
        for (var type : List.of(COIEntityTypes.TIDE_SKIMMER.get(), COIEntityTypes.BELL_MEDUSA.get(),
                COIEntityTypes.RIVET_PINCER.get())) {
            h.assertTrue(type.is(EntityTypeTags.CAN_BREATHE_UNDER_WATER), "water breathing");
            h.assertTrue(type.is(EntityTypeTags.AQUATIC), "impaling applies");
        }
        for (String id : List.of("aegir_tide_skimmer", "iberian_bell_warden",
                "aegir_bell_medusa", "aegir_rivet_pincer", "iberian_fog_lantern", "iberian_winch_hound")) {
            String prefix = TestResources.ASSETS + "textures/entity/" + id;
            var size = TestResources.pngSize(prefix + ".png");
            h.assertValueEqual(size, new TestResources.PngSize(128, id.endsWith("skimmer") ? 64 : 128), id + " mesh");
            h.assertValueEqual(TestResources.pngSize(prefix + "_lights.png"), size, id + " lights");
        }
        h.succeed();
    }

    private static BellWarden warden(GameTestHelper h) {
        for (int x = 1; x < 8; ++x)
            for (int z = 1; z < 8; ++z)
                h.setBlock(x, 1, z, Blocks.STONE);
        var guard = h.spawn(COIEntityTypes.BELL_WARDEN.get(), 4, 2, 3);
        guard.guard(guard.blockPosition());
        var dummy = h.spawnWithNoFreeWill(EntityType.COW, 4, 2, 5);
        dummy.setNoAi(true);
        guard.setTarget(dummy);
        h.runAtTickTime(10, () -> {
            h.assertValueEqual(guard.action(), RuinSentinel.Pose.WINDUP, "hammer raised");
            h.assertValueEqual(dummy.getHealth(), dummy.getMaxHealth(), "no early hit");
        });
        return guard;
    }

    @GameTest(template = "test_workshop", batch = "coastal_sentries")
    public static void hammerStrikesOnceAfterWarning(GameTestHelper h) {
        var guard = warden(h);
        var dummy = guard.getTarget();
        h.runAtTickTime(46, () -> {
            h.assertValueEqual(dummy.getHealth(), dummy.getMaxHealth() - 8, "one hammer strike");
            h.assertValueEqual(guard.action(), RuinSentinel.Pose.RECOVER, "no instant second attack");
            var player = h.makeMockPlayer(GameType.CREATIVE);
            player.setPos(guard.position());
            player.getAbilities().invulnerable = true;
            h.assertFalse(guard.canAttack(player), "no creative targets");
            h.succeed();
        });
    }

    @GameTest(template = "test_workshop", batch = "coastal_sentries")
    public static void shelterBlocksAnAlreadyWoundUpStrike(GameTestHelper h) {
        var guard = warden(h);
        var dummy = guard.getTarget();
        h.runAtTickTime(15, () -> {
            for (int y = 2; y <= 4; y++) h.setBlock(4, y, 4, Blocks.STONE);
        });
        h.runAtTickTime(40, () -> {
            h.assertValueEqual(dummy.getHealth(), dummy.getMaxHealth(), "no strikes through a wall");
            h.succeed();
        });
    }

    @GameTest(template = "test_workshop", batch = "bell_signal", timeoutTicks = 112)
    public static void aPoweredVanillaBellInterruptsWithoutStunLock(GameTestHelper h) {
        var guard = warden(h);
        var dummy = guard.getTarget();
        h.setBlock(2, 2, 3, Blocks.BELL);
        h.runAtTickTime(14, () -> h.setBlock(2, 2, 2, Blocks.REDSTONE_BLOCK));
        h.runAtTickTime(22, () -> {
            h.assertValueEqual(guard.action(), RuinSentinel.Pose.STUNNED, "heard the bell");
            h.assertTrue(guard.hasEffect(MobEffects.GLOWING), "rapier opening");
            h.setBlock(2, 2, 2, Blocks.AIR);
        });
        h.runAtTickTime(48, () -> {
            h.assertValueEqual(dummy.getHealth(), dummy.getMaxHealth(), "canceled attack");
            h.setBlock(2, 2, 2, Blocks.REDSTONE_BLOCK);
        });
        h.runAtTickTime(82, () -> {
            h.assertFalse(guard.action() == RuinSentinel.Pose.STUNNED, "a second pulse cannot extend the stun");
            h.succeed();
        });
    }

    static Mob pool(GameTestHelper h, AegirSentinel guard) {
        for (int x = 3; x <= 10; ++x)
            for (int z = 3; z <= 14; ++z)
                for (int y = 1; y <= 6; ++y)
                    h.setBlock(x, y, z, x == 3 || x == 10 || z == 3 || z == 14 || y == 1
                            ? Blocks.STONE : Blocks.WATER);
        var dummy = h.spawnWithNoFreeWill(EntityType.DROWNED, 6, 3, 10);
        dummy.setNoAi(true);
        dummy.setNoGravity(true);
        h.runAtTickTime(3, () -> {
            h.assertTrue(guard.isInWater() && dummy.isInWater(), "submerged");
            guard.setTarget(dummy);
        });
        h.runAtTickTime(12, () -> {
            h.assertValueEqual(guard.action(), RuinSentinel.Pose.WINDUP, "underwater telegraph");
            h.assertValueEqual(dummy.getHealth(), dummy.getMaxHealth(), "still safe");
        });
        return dummy;
    }

    @GameTest(template = "test_geode", batch = "coastal_sentries")
    public static void skimmerChargesInWaterAndRecovers(GameTestHelper h) {
        var ray = h.spawn(COIEntityTypes.TIDE_SKIMMER.get(), 6, 3, 5);
        var dummy = pool(h, ray);
        h.runAtTickTime(49, () -> {
            h.assertTrue(dummy.getHealth() < dummy.getMaxHealth(), "straight charge connected");
            h.assertValueEqual(ray.action(), RuinSentinel.Pose.RECOVER, "opens fins");
            h.assertValueEqual(ray.getAirSupply(), ray.getMaxAirSupply(), "submerged breathing");
            h.succeed();
        });
    }

    @GameTest(template = "test_geode", batch = "coastal_sentries")
    public static void aSidestepBeatsTheLockedHeading(GameTestHelper h) {
        var ray = h.spawn(COIEntityTypes.TIDE_SKIMMER.get(), 6, 3, 5);
        var dummy = pool(h, ray);
        h.runAtTickTime(16, () -> dummy.setPos(dummy.position().add(2.3, 0, 0)));
        h.runAtTickTime(49, () -> {
            h.assertValueEqual(dummy.getHealth(), dummy.getMaxHealth(), "no homing");
            h.assertTrue(ray.getZ() > h.absolutePos(new BlockPos(6, 3, 9)).getZ(), "completed the dive");
            h.assertValueEqual(ray.action(), RuinSentinel.Pose.RECOVER, "stopped by the pool wall");
            h.succeed();
        });
    }
}
