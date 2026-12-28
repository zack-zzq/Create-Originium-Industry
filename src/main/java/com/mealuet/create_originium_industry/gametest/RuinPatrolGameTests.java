package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.entity.IberianSentinel;
import com.mealuet.create_originium_industry.entity.RuinSentinel.Pose;
import com.mealuet.create_originium_industry.index.COIBlocks;
import com.mealuet.create_originium_industry.index.COIEntityTypes;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class RuinPatrolGameTests {
    private RuinPatrolGameTests() {}

    @GameTest(template = "test_geode", batch = "deep_patrol")
    public static void medusaPulseHitsOnceAndSlows(GameTestHelper h) {
        var medusa = h.spawn(COIEntityTypes.BELL_MEDUSA.get(), 6, 3, 7);
        var target = RuinSentinelGameTests.pool(h, medusa);
        h.runAtTickTime(34, () -> h.assertValueEqual(target.getHealth(), target.getMaxHealth(), "charge is harmless"));
        h.runAtTickTime(57, () -> {
            h.assertTrue(target.getHealth() < target.getMaxHealth(), "live ring");
            h.assertTrue(target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "short shock");
            h.assertValueEqual(medusa.action(), Pose.RECOVER, "pause between pulses");
            h.succeed();
        });
    }

    @GameTest(template = "test_geode", batch = "deep_patrol")
    public static void divingToAnAirGrateGroundsThePulse(GameTestHelper h) {
        var medusa = h.spawn(COIEntityTypes.BELL_MEDUSA.get(), 6, 3, 7);
        var target = RuinSentinelGameTests.pool(h, medusa);
        h.runAtTickTime(18, () -> h.setBlock(6, 2, 10, COIBlocks.AEGIR_AIR_GRATE.get()));
        h.runAtTickTime(56, () -> {
            h.assertValueEqual(medusa.action(), Pose.RECOVER, "completed pulse");
            h.assertValueEqual(target.getHealth(), target.getMaxHealth(), "safe inside the bubble column");
            h.assertFalse(target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "no shock");
            h.succeed();
        });
    }

    @GameTest(template = "test_geode", batch = "deep_patrol")
    public static void pincerSnapsAndReleases(GameTestHelper h) {
        var pincer = h.spawn(COIEntityTypes.RIVET_PINCER.get(), 6, 3, 8);
        var target = RuinSentinelGameTests.pool(h, pincer);
        h.runAtTickTime(45, () -> {
            h.assertTrue(target.getHealth() < target.getMaxHealth(), "lateral pinch");
            h.assertValueEqual(pincer.action(), Pose.RECOVER, "open guard");
            h.succeed();
        });
    }

    @GameTest(template = "test_geode", batch = "deep_patrol")
    public static void pincerCannotTurnWhileClosing(GameTestHelper h) {
        var pincer = h.spawn(COIEntityTypes.RIVET_PINCER.get(), 6, 3, 8);
        var target = RuinSentinelGameTests.pool(h, pincer);
        h.runAtTickTime(15, () -> target.setPos(target.position().add(1.85, 0, -.5)));
        h.runAtTickTime(42, () -> {
            h.assertValueEqual(target.getHealth(), target.getMaxHealth(), "sidestepped within melee range");
            h.assertValueEqual(pincer.action(), Pose.RECOVER, "spent the swing");
            h.succeed();
        });
    }

    @GameTest(template = "test_workshop", batch = "shore_patrol")
    public static void broadsideAvoidsThePincersFrontalPlate(GameTestHelper h) {
        var type = COIEntityTypes.RIVET_PINCER.get();
        var facing = h.spawn(type, 2, 2, 3);
        var turned = h.spawn(type, 6, 2, 3);
        var striker = h.spawnWithNoFreeWill(EntityType.DROWNED, 4, 2, 6);
        facing.setYBodyRot(0);
        turned.setYBodyRot(-90);
        facing.hurt(striker.damageSources().mobAttack(striker), 8);
        turned.hurt(striker.damageSources().mobAttack(striker), 8);
        h.assertTrue(facing.getHealth() > turned.getHealth() + 2.5f, "only the frontal arc blocks");
        h.assertTrue(facing.getHealth() < facing.getMaxHealth(), "mitigation, not immunity");
        h.succeed();
    }

    private static Mob yard(GameTestHelper h, IberianSentinel sentry) {
        for (int x = 1; x < 8; ++x)
            for (int z = 1; z < 8; ++z)
                h.setBlock(x, 1, z, Blocks.STONE);
        var target = h.spawnWithNoFreeWill(EntityType.COW, 4, 2, 7);
        target.setNoAi(true);
        sentry.guard(sentry.blockPosition());
        sentry.setTarget(target);
        h.runAtTickTime(10, () -> {
            h.assertValueEqual(sentry.action(), Pose.WINDUP, "readable anticipation");
            h.assertValueEqual(target.getHealth(), target.getMaxHealth(), "no instant hit");
        });
        return target;
    }

    @GameTest(template = "test_workshop", batch = "shore_patrol")
    public static void houndPouncesFromFiveBlocks(GameTestHelper h) {
        var hound = h.spawn(COIEntityTypes.WINCH_HOUND.get(), 4, 2, 2);
        var target = yard(h, hound);
        h.runAtTickTime(25, () -> h.assertTrue(hound.getY() > target.getY() + .35, "spring lifts the hound"));
        h.runAtTickTime(43, () -> {
            h.assertValueEqual(hound.action(), Pose.RECOVER, "one leap per charge");
            h.assertValueEqual(target.getHealth(), target.getMaxHealth() - 5, "one bite");
            h.succeed();
        });
    }

    @GameTest(template = "test_workshop", batch = "shore_patrol")
    public static void houndCannotFollowALateDodge(GameTestHelper h) {
        var hound = h.spawn(COIEntityTypes.WINCH_HOUND.get(), 4, 2, 2);
        var target = yard(h, hound);
        h.runAtTickTime(17, () -> target.setPos(target.position().add(-2.2, 0, 0)));
        h.runAtTickTime(44, () -> {
            h.assertValueEqual(hound.action(), Pose.RECOVER, "miss forces recovery");
            h.assertValueEqual(target.getHealth(), target.getMaxHealth(), "dodge the cable line");
            h.succeed();
        });
    }

    @GameTest(template = "test_workshop", batch = "shore_patrol")
    public static void lanternFlaresAtTheMarkedPosition(GameTestHelper h) {
        var target = yard(h, h.spawn(COIEntityTypes.FOG_LANTERN.get(), 4, 2, 1));
        h.runAtTickTime(51, () -> {
            h.assertValueEqual(target.getHealth(), target.getMaxHealth() - 5, "one flare");
            h.assertTrue(target.hasEffect(MobEffects.GLOWING), "visible to the patrol");
            h.assertTrue(target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "slowed");
            h.succeed();
        });
    }

    @GameTest(template = "test_workshop", batch = "shore_patrol")
    public static void lanternIsBlockedByACorner(GameTestHelper h) {
        var target = yard(h, h.spawn(COIEntityTypes.FOG_LANTERN.get(), 4, 2, 1));
        h.runAtTickTime(30, () -> {
            for (int y = 2; y <= 4; ++y) h.setBlock(4, y, 4, Blocks.STONE);
        });
        h.runAtTickTime(51, () -> {
            h.assertValueEqual(target.getHealth(), target.getMaxHealth(), "cover blocks the flash");
            h.assertFalse(target.hasEffect(MobEffects.GLOWING), "no mark through walls");
            h.succeed();
        });
    }

    @GameTest(template = "test_workshop", batch = "shore_patrol")
    public static void lanternMarkWillNotChaseAVictim(GameTestHelper h) {
        var target = yard(h, h.spawn(COIEntityTypes.FOG_LANTERN.get(), 4, 2, 1));
        h.runAtTickTime(30, () -> target.setPos(target.position().add(2, 0, 0)));
        h.runAtTickTime(51, () -> {
            h.assertValueEqual(target.getHealth(), target.getMaxHealth(), "left the marked tile");
            h.assertFalse(target.hasEffect(MobEffects.GLOWING), "evaded");
            h.succeed();
        });
    }

    // Keep this pulse in a separate batch. Vanilla bells also reach adjacent test rooms.
    @GameTest(template = "test_workshop", batch = "patrol_signal")
    public static void oneBellInterruptsBothShoreAttackers(GameTestHelper h) {
        var hound = h.spawn(COIEntityTypes.WINCH_HOUND.get(), 4, 2, 2);
        var target = yard(h, hound);
        var lantern = h.spawn(COIEntityTypes.FOG_LANTERN.get(), 1, 2, 1);
        lantern.setTarget(target);
        h.setBlock(2, 2, 3, Blocks.BELL);
        h.runAtTickTime(10, () -> h.assertValueEqual(lantern.action(), Pose.WINDUP, "lamp raised"));
        h.runAtTickTime(13, () -> h.setBlock(2, 2, 2, Blocks.REDSTONE_BLOCK));
        h.runAtTickTime(46, () -> {
            h.assertValueEqual(hound.action(), Pose.STUNNED, "spring stopped");
            h.assertValueEqual(lantern.action(), Pose.STUNNED, "flare stopped");
            h.assertValueEqual(target.getHealth(), target.getMaxHealth(), "no late hit");
            h.succeed();
        });
    }
}
