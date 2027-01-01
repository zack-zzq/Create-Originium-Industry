package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.index.COIAttachments;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.index.COISounds;
import com.mealuet.create_originium_industry.item.Armament;
import com.mealuet.create_originium_industry.item.OrdnanceItem;
import com.mealuet.create_originium_industry.item.RelicWeaponItem;
import com.mealuet.create_originium_industry.item.WatchlightCylinder;
import com.mealuet.create_originium_industry.item.WatchlightItem;
import com.mealuet.create_originium_industry.item.WatchlightLoading;
import com.mealuet.create_originium_industry.item.animation.OrdnanceStroke;
import com.mealuet.create_originium_industry.item.animation.WatchlightStroke;
import com.mealuet.create_originium_industry.item.animation.WeaponGrip;
import com.mealuet.create_originium_industry.network.WatchlightCyclePayload;
import com.mealuet.create_originium_industry.network.WatchlightInputPayload;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static com.mealuet.create_originium_industry.item.Armament.*;
import static com.mealuet.create_originium_industry.item.WatchlightItem.RELOAD_TICKS;
import static net.minecraft.world.InteractionHand.MAIN_HAND;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class OrdnanceGameTests {
    private OrdnanceGameTests() {}

    private static void tick(Player p, int n) {
        // ServerLevel normally advances this clock before ticking a player.
        // These detached players must also accumulate time since the latch closed.
        for (int i = 0; i < n; ++i) {
            p.tickCount++;
            p.tick();
        }
    }

    private static Player shooter(GameTestHelper h, Armament arm, int count) {
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setPos(h.absoluteVec(new Vec3(16.5, 3, 10.5)));
        p.setNoGravity(true);
        p.setYRot(0);
        p.setXRot(0);
        var stack = COIItems.ORDNANCE.get(arm).asStack();
        new WatchlightCylinder(count, 0).store(stack);
        p.setItemInHand(MAIN_HAND, stack);
        tick(p, 3);
        return p;
    }

    private static Mob target(Player p, EntityType<? extends Mob> type, double x, double z) {
        var mob = type.create(p.level());
        mob.setNoAi(true);
        mob.setNoGravity(true);
        mob.setPos(p.position().add(x, 0, z));
        mob.setOnGround(true);
        if (!p.level().addFreshEntity(mob)) throw new IllegalStateException("missing target");
        return mob;
    }

    private static void aim(Player p, boolean crouch) {
        ItemStack stack = p.getMainHandItem();
        p.setShiftKeyDown(crouch);
        stack.use(p.level(), p, MAIN_HAND);
        tick(p, ((OrdnanceItem) stack.getItem()).arm.windup);
    }

    private static void trigger(Player p) {
        new WatchlightInputPayload(p.getInventory().selected, false, false).apply(p);
    }

    private static void reload(Player p) {
        new WatchlightInputPayload(p.getInventory().selected, false, true).apply(p);
    }

    @GameTest(template = "test_geode", batch = "ordnance")
    public static void twelveTriggersShareOneServerGate(GameTestHelper h) {
        h.assertValueEqual(COIItems.ORDNANCE.size(), 4, "all receivers");
        for (var arm : COIItems.ORDNANCE.keySet()) {
            for (var art : List.of(arm.tap, arm.charged, arm.alternate)) {
                var p = shooter(h, arm, 6);
                var stack = p.getMainHandItem();
                h.assertValueEqual(RelicWeaponItem.occupiesBothHands(stack), arm.twoHanded, "forward grip");
                var gun = (OrdnanceItem) stack.getItem();
                h.assertTrue(gun.select(arm.windup - 1, true) == arm.tap, "early trigger");
                h.assertTrue(gun.select(arm.windup, false) == arm.charged, "focused trigger");
                h.assertTrue(gun.select(arm.windup, true) == arm.alternate, "braced trigger");
                var foe = target(p, EntityType.CREEPER, 0, 5);
                var animal = target(p, EntityType.COW, 0, 3);
                float before = animal.getHealth();
                try (var air = new TestAir(h.getLevel(), p.blockPosition())) {
                    aim(p, false);
                    p.releaseUsingItem();
                    h.assertTrue(foe.getHealth() == 20 && WatchlightCylinder.of(stack).remaining() == 6, "no bow release");
                    if (art != arm.tap) aim(p, art == arm.alternate);
                    new WatchlightInputPayload(4, false, false).apply(p);
                    new WatchlightInputPayload(0, true, false).apply(p);
                    h.assertValueEqual(air.dust(), 0, "invalid input cannot spend a round");
                    trigger(p);
                    trigger(p);
                    h.assertTrue(foe.getHealth() < 20, "contact " + art);
                    h.assertValueEqual(animal.getHealth(), before, "no damage to bystanders " + art);
                    h.assertValueEqual(WatchlightCylinder.of(stack).remaining(), 5, "single payment " + art);
                    h.assertValueEqual(stack.getDamageValue(), art.wear, "wear " + art);
                    h.assertValueEqual(air.dust(), 12, "single exhaust " + art);
                    tick(p, art.cooldown - 1);
                    trigger(p);
                    h.assertValueEqual(WatchlightCylinder.of(stack).remaining(), 5, "recovery " + art);
                    tick(p, 1);
                    trigger(p);
                    h.assertValueEqual(WatchlightCylinder.of(stack).remaining(), 4, "next cycle " + art);
                } finally {
                    animal.discard();
                    foe.discard();
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ordnance")
    public static void cassettesAbortCleanlyAndNeverChargeWhileOpen(GameTestHelper h) {
        for (var arm : COIItems.ORDNANCE.keySet()) {
            var p = shooter(h, arm, 0);
            var stack = p.getMainHandItem();
            var supply = COIItems.ORIGINIUM_SHARD.asStack(9);
            p.getInventory().setItem(5, supply);
            tick(p, RELOAD_TICKS);
            h.assertTrue(WatchlightCylinder.of(stack).remaining() == 6 && supply.getCount() == 3, "automatic");
            try (var air = new TestAir(h.getLevel(), p.blockPosition())) {
                trigger(p);
                reload(p);
                tick(p, arm.tap.cooldown + 16);
                trigger(p);
                h.assertTrue(WatchlightLoading.active(p) && supply.getCount() == 3 && air.dust() == 12, "open receiver");
                p.setItemInHand(MAIN_HAND, stack.copy());
                tick(p, 1);
                h.assertFalse(WatchlightLoading.active(p), "same model cannot finish old reload");
                stack = p.getMainHandItem();
                h.assertTrue(WatchlightCylinder.of(stack).remaining() == 5 && supply.getCount() == 3, "no early debit");
                aim(p, true);
                reload(p);
                tick(p, RELOAD_TICKS - 1);
                reload(p);
                tick(p, 1);
                h.assertTrue(WatchlightCylinder.of(stack).remaining() == 6 && supply.getCount() == 2, "one reserved vacancy");
                trigger(p);
                h.assertValueEqual(stack.getDamageValue(), 2 * arm.tap.wear, "no instant focus after reload");
            }
            p.stopUsingItem();
            p.setItemInHand(MAIN_HAND, ItemStack.EMPTY);
            p.setItemInHand(InteractionHand.OFF_HAND, stack);
            h.assertTrue(WatchlightItem.activeHand(p) == null, "no offhand receiver");
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "ordnance")
    public static void inkHasThreePiercesButNoRouteAroundAWall(GameTestHelper h) {
        var p = shooter(h, INKFALL, 6);
        var line = List.of(target(p, EntityType.CREEPER, 0, 3), target(p, EntityType.CREEPER, 0, 5),
                target(p, EntityType.CREEPER, 0, 7), target(p, EntityType.CREEPER, 0, 9));
        var wall = BlockPos.containing(p.position().add(0, 1, 2));
        var old = h.getLevel().getBlockState(wall);
        try {
            aim(p, true);
            trigger(p);
            for (var foe : line.subList(0, 3))
                h.assertTrue(foe.getHealth() == 11 && foe.hasEffect(MobEffects.WEAKNESS)
                        && foe.hasEffect(MobEffects.GLOWING), "ink at contact");
            h.assertValueEqual(line.getLast().getHealth(), 20f, "fourth out of reach");
            h.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            tick(p, INKFALL.alternate.cooldown);
            line.getFirst().invulnerableTime = 0;
            trigger(p);
            h.assertValueEqual(line.getFirst().getHealth(), 11f, "cover");
            h.getLevel().setBlockAndUpdate(wall, old);
            line.getFirst().discard();
            line.get(1).discard();
            line.get(2).discard();
            p.setShiftKeyDown(false);
            tick(p, INKFALL.alternate.cooldown);
            trigger(p);
            h.assertValueEqual(line.getLast().getHealth(), 5f, "opening shot bonus");
        } finally {
            h.getLevel().setBlockAndUpdate(wall, old);
            line.forEach(Mob::discard);
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "ordnance")
    public static void nacreAnswersOnlyOneFrontalHit(GameTestHelper h) {
        var p = shooter(h, LIONFISH, 6);
        var front = target(p, EntityType.CREEPER, 2.1, 4);
        var back = target(p, EntityType.CREEPER, 0, -2);
        try {
            aim(p, true);
            trigger(p);
            var hits = h.getLevel().damageSources();
            p.hurt(hits.mobAttack(back), 2);
            h.assertValueEqual(p.getHealth(), 18f, "back exposed");
            p.invulnerableTime = 0;
            p.hurt(hits.mobAttack(front), 3);
            h.assertValueEqual(p.getHealth(), 18f, "frontal hit caught");
            h.assertValueEqual(front.getHealth(), 13f, "riposte paid once");
            h.assertFalse(p.hasData(COIAttachments.ART_ECHO), "guard spent");
            p.invulnerableTime = 0;
            p.hurt(hits.mobAttack(front), 3);
            h.assertValueEqual(p.getHealth(), 15f, "second hit passes");
        } finally {
            front.discard();
            back.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "ordnance")
    public static void venomSpreadsButOnlyOneDartCanStrikeEachFoe(GameTestHelper h) {
        var p = shooter(h, DARTFROG, 6);
        var first = target(p, EntityType.CREEPER, 0, 4);
        var second = target(p, EntityType.ZOMBIE, 2, 4);
        var far = target(p, EntityType.CREEPER, -5, 4);
        try {
            aim(p, false);
            trigger(p);
            h.assertTrue(first.hasEffect(MobEffects.POISON), "venom");
            h.assertTrue(second.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "undead alternative");
            h.assertValueEqual(far.getHealth(), 20f, "no endless spread");
            tick(p, DARTFROG.charged.cooldown);
            p.setShiftKeyDown(true);
            first.invulnerableTime = 0;
            first.setPos(p.position().add(0, 0, 1.7));
            trigger(p);
            h.assertValueEqual(first.getHealth(), 9f, "overlapping lanes cannot triple hit");
        } finally {
            first.discard();
            second.discard();
            far.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "ordnance")
    public static void fieldGroundsFliersAndEndsOnIdenticalSwap(GameTestHelper h) {
        var p = shooter(h, FULGUR, 6);
        var ground = target(p, EntityType.CREEPER, 0, 4);
        var air = target(p, EntityType.CREEPER, 2, 4);
        air.setOnGround(false);
        try {
            aim(p, true);
            trigger(p);
            h.assertValueEqual(ground.getHealth(), 17f, "surface");
            h.assertTrue(air.getHealth() == 14 && air.getDeltaMovement().y <= -.45, "airborne bonus and downforce");
            ground.invulnerableTime = 0;
            tick(p, 11);
            h.assertValueEqual(ground.getHealth(), 14f, "second pulse");
            p.setItemInHand(MAIN_HAND, p.getMainHandItem().copy());
            ground.invulnerableTime = 0;
            tick(p, 11);
            h.assertValueEqual(ground.getHealth(), 14f, "caster disconnected");
        } finally {
            ground.discard();
            air.discard();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ordnance")
    public static void sightClicksOnceOnTheFirstAccurateTick(GameTestHelper h) {
        var guns = new ArrayList<ItemStack>();
        guns.add(COIItems.WATCHLIGHT.asStack());
        COIItems.ORDNANCE.values().forEach(item -> guns.add(item.asStack()));
        for (var gun : guns) {
            Player p = h.makeMockPlayer(GameType.SURVIVAL);
            p.setNoGravity(true);
            p.setPos(h.absoluteVec(new Vec3(1.5, 2, 1.5)));
            new WatchlightCylinder(2, 0).store(gun);
            p.setItemInHand(MAIN_HAND, gun);
            p.getInventory().setItem(3, COIItems.ORIGINIUM_SHARD.asStack(4));
            tick(p, 3);
            var arm = gun.getItem() instanceof OrdnanceItem item ? item.arm : null;
            var cue = arm == null ? COISounds.WATCHLIGHT_FOCUS.get() : COISounds.arm(arm.sound("latch"));
            int windup = arm == null ? WatchlightItem.FOCUS_TICKS : arm.windup;
            List<Integer> clicks = new ArrayList<>();
            Consumer<PlayLevelSoundEvent.AtPosition> record = event -> {
                // The four advanced receivers also play the latch at a lower pitch during reload.
                if (event.getLevel() == p.level() && event.getSound() != null && event.getSound().value() == cue
                        && (arm == null || event.getOriginalPitch() > 1)) clicks.add(p.tickCount);
            };
            NeoForge.EVENT_BUS.addListener(record);
            try {
                gun.use(p.level(), p, MAIN_HAND);
                int sight = p.tickCount + windup;
                tick(p, windup + 3);
                h.assertValueEqual(clicks, List.of(sight), "one initial click " + gun);
                reload(p);
                tick(p, RELOAD_TICKS);
                int closed = p.tickCount;
                tick(p, windup - 1);
                h.assertValueEqual(WatchlightLoading.snapshot(p).elapsed(), windup - 1, "almost ready " + gun);
                h.assertValueEqual(clicks, List.of(sight), "no premature click " + gun);
                tick(p, 1);
                h.assertValueEqual(WatchlightLoading.snapshot(p).elapsed(), windup, "ready " + gun);
                tick(p, windup);
                h.assertValueEqual(clicks, List.of(sight, closed + windup), "single refocus " + gun);
            } finally {
                NeoForge.EVENT_BUS.unregister(record);
                p.stopUsingItem();
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ordnance")
    public static void lateObserverGetsCurrentGunAndPhase(GameTestHelper h) {
        for (var arm : COIItems.ORDNANCE.keySet()) {
            Player p = shooter(h, arm, 2);
            var gun = p.getMainHandItem();
            h.assertTrue(WatchlightLoading.snapshot(p) == null, "no idle packet");
            gun.use(p.level(), p, MAIN_HAND);
            tick(p, 3);
            var pose = WatchlightLoading.snapshot(p);
            h.assertTrue(pose != null && pose.phase() == WatchlightCyclePayload.Phase.AIM, "tracking aim");
            h.assertTrue(pose.receiver() == gun.getItem() && !pose.offhand(), "matching receiver");
            h.assertValueEqual(pose.elapsed(), 3, "partial aim");
            h.assertTrue(pose.shotArt() == null && pose.cylinder().empty(), "no predicted shot");
            tick(p, 34);
            h.assertValueEqual(WatchlightLoading.snapshot(p).elapsed(), arm.windup, "clamped aim");
            var supply = COIItems.ORIGINIUM_SHARD.asStack(7);
            p.getInventory().setItem(5, supply);
            reload(p);
            tick(p, 15);
            var open = WatchlightLoading.snapshot(p);
            h.assertTrue(open != null && open.phase() == WatchlightCyclePayload.Phase.RELOAD, "reload takes priority");
            h.assertTrue(open.receiver() == gun.getItem() && open.elapsed() == 15, "reload progress");
            h.assertValueEqual(open.cylinder().remaining(), 6, "observer sees planned load");
            h.assertValueEqual(supply.getCount(), 7, "snapshot spends no ammunition");
            tick(p, RELOAD_TICKS - 15);
            h.assertValueEqual(supply.getCount(), 3, "single payment");
            var shut = WatchlightLoading.snapshot(p);
            h.assertTrue(shut != null && shut.phase() == WatchlightCyclePayload.Phase.AIM
                    && shut.elapsed() == 0, "no residual aim at latch");
            tick(p, 2);
            var fresh = WatchlightLoading.snapshot(p);
            h.assertTrue(fresh != null && fresh.phase() == WatchlightCyclePayload.Phase.AIM, "raise after reload");
            h.assertValueEqual(fresh.elapsed(), 2, "previous aim discarded");
            tick(p, arm.windup - 2);
            h.assertValueEqual(WatchlightLoading.snapshot(p).elapsed(), arm.windup, "new sight fully raised");
            p.stopUsingItem();
            h.assertTrue(WatchlightLoading.snapshot(p) == null, "stop aiming");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ordnance")
    public static void offhandSightAndStaleReloadSnapshots(GameTestHelper h) {
        Player p = shooter(h, INKFALL, 3);
        var gun = p.getMainHandItem();
        p.getInventory().setItem(4, COIItems.ORIGINIUM_SHARD.asStack(4));
        reload(p);
        tick(p, 10);
        h.assertTrue(WatchlightLoading.snapshot(p) != null, "open");
        p.setItemInHand(MAIN_HAND, gun.copy());
        h.assertTrue(WatchlightLoading.snapshot(p) == null, "same type but no longer the reloading stack");
        tick(p, 1);
        var gunInOffhand = COIItems.WATCHLIGHT.asStack();
        new WatchlightCylinder(5, 0).store(gunInOffhand);
        p.setItemInHand(MAIN_HAND, COIItems.LANTERN.asStack());
        p.setItemInHand(InteractionHand.OFF_HAND, gunInOffhand);
        gunInOffhand.use(p.level(), p, InteractionHand.OFF_HAND);
        tick(p, 12);
        var pose = WatchlightLoading.snapshot(p);
        h.assertTrue(pose != null && pose.phase() == WatchlightCyclePayload.Phase.AIM, "offhand aim");
        h.assertTrue(pose.offhand() && pose.receiver() == gunInOffhand.getItem(), "original Watchlight");
        h.assertValueEqual(pose.elapsed(), WatchlightItem.FOCUS_TICKS, "offhand detent");
        p.stopUsingItem();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ordnance")
    public static void observerKnowsWhichStrokeFired(GameTestHelper h) {
        var bytes = new RegistryFriendlyByteBuf(Unpooled.buffer(), h.getLevel().registryAccess());
        var p = shooter(h, FULGUR, 6);
        try {
            for (var arm : COIItems.ORDNANCE.keySet()) {
                for (var art : List.of(arm.tap, arm.charged, arm.alternate)) {
                    var cycle = new WatchlightCyclePayload(p.getId(), p.getUUID(), false, COIItems.ORDNANCE.get(arm).get(),
                            WatchlightCyclePayload.Phase.SHOT, 0, new WatchlightCylinder(6, 2), art);
                    for (var data : List.of(cycle, WatchlightCyclePayload.aiming(p, MAIN_HAND, 5),
                            WatchlightCyclePayload.loading(p, MAIN_HAND, cycle.receiver(), 6, 14),
                            WatchlightCyclePayload.loading(p, MAIN_HAND, cycle.receiver(), 0, RELOAD_TICKS))) {
                        WatchlightCyclePayload.STREAM_CODEC.encode(bytes, data);
                        h.assertValueEqual(WatchlightCyclePayload.STREAM_CODEC.decode(bytes), data, "observer clock");
                        h.assertFalse(bytes.isReadable(), "end of cycle");
                    }
                }
            }
        } finally {
            bytes.release();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ordnance")
    public static void carriedReceiverNeverTakesThePrimaryWrist(GameTestHelper h) {
        for (var arm : COIItems.ORDNANCE.keySet()) {
            for (int side : new int[]{-1, 1}) {
                var shoulder = new Vector3f(side * 5, 0, 0);
                // Stowing an aimed weapon or swapping halfway through a reload
                // must leave the active hand free in both player views.
                for (float load : new float[]{0, 12, 18, 25, 35}) {
                    var clock = WatchlightStroke.at(15, 1, .6f, 1, 6, load, load > 0 ? 1 : 0,
                            100, 100, new WatchlightCylinder(6, 3), 6, false);
                    var motion = new OrdnanceStroke(arm, clock, null, side, true, false);
                    var camera = motion.camera(null);
                    var body = motion.body(shoulder, .7f, -.9f, null);
                    h.assertTrue(camera.trailing() == null && body.trailing() == null, "free main hand " + arm);
                    h.assertTrue(camera.leading().x * side > 0 && body.leading().x * side > 0, "carry side " + arm);
                    h.assertTrue(Math.abs(body.leading().distance(shoulder) - WeaponGrip.REACH) < .005, "reach " + arm);
                    h.assertTrue(motion.shoulderTurn() == 0, "neutral shoulders " + arm);
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "ordnance")
    public static void wristsFollowTheCellInBothViews(GameTestHelper h) {
        for (var arm : COIItems.ORDNANCE.keySet()) {
            for (int side : new int[]{-1, 1}) {
                for (int i = 0; i <= RELOAD_TICKS * 2; ++i) {
                    for (boolean loading : new boolean[]{true, false}) {
                        float t = i * .5f;
                        var clock = WatchlightStroke.at(0, 0, 0, 1, loading ? 0 : 6,
                                loading ? t : 0, loading ? 1 : 0, loading ? 100 : t, 100,
                                new WatchlightCylinder(6, 3), 6, false);
                        var motion = new OrdnanceStroke(arm, clock, loading ? null : arm.alternate, side, true, true);
                        var shoulder = new Vector3f(side * 5, 0, 0).rotateY(-motion.shoulderTurn());
                        var first = motion.camera(null);
                        for (float yaw : new float[]{-.91f, 0, .91f}) {
                            for (float pitch : new float[]{-.8f, 0, .8f}) {
                                var third = motion.body(shoulder, yaw, pitch, null);
                                h.assertTrue(Math.abs(third.leading().distance(shoulder) - WeaponGrip.REACH) < .005,
                                        "trigger wrist reach " + arm);
                                if (!arm.twoHanded && motion.assist() == 0) {
                                    h.assertTrue(first.trailing() == null && third.trailing() == null, "one-handed bow");
                                    continue;
                                }
                                h.assertTrue(Math.abs(third.trailing().distance(new Vector3f(shoulder).negate())
                                        - WeaponGrip.REACH) < .005, "support wrist reach " + arm);
                                if (!arm.twoHanded && motion.assist() < 1) continue;
                                for (var grip : List.of(first, third)) {
                                    var support = grip.attitude().transform(motion.palm()).mul(grip == third ? motion.scale() : 1);
                                    h.assertTrue(support.add(grip.leading()).distance(grip.trailing()) < .002, "contact " + arm);
                                }
                            }
                        }
                    }
                }
            }
        }
        h.succeed();
    }
}
