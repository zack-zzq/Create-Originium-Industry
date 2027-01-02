package com.mealuet.create_originium_industry.gametest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.core.oridust.PlayerExposure;
import com.mealuet.create_originium_industry.index.COIAttachments;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.item.Armament;
import com.mealuet.create_originium_industry.item.OrdnanceItem;
import com.mealuet.create_originium_industry.item.ArtEcho;
import com.mealuet.create_originium_industry.item.RelicArt;
import com.mealuet.create_originium_industry.item.RelicCast;
import com.mealuet.create_originium_industry.item.RelicWeaponItem;
import com.mealuet.create_originium_industry.item.animation.ArmStroke;
import com.mealuet.create_originium_industry.item.animation.EquipmentClock;
import com.mealuet.create_originium_industry.item.animation.RelicStroke;
import com.mealuet.create_originium_industry.item.animation.WeaponGrip;
import com.mealuet.create_originium_industry.ponder.ForgePlan;
import com.mealuet.create_originium_industry.network.RelicCastPayload;
import com.mealuet.create_originium_industry.network.RelicCastPayload.Phase;
import com.mealuet.create_originium_industry.network.RelicImpactPayload;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingInput;
import com.simibubi.create.content.kinetics.crafter.MechanicalCraftingRecipe;
import com.simibubi.create.content.kinetics.crafter.RecipeGridHandler;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

@GameTestHolder(CreateOriginiumIndustry.MODID)
@PrefixGameTestTemplate(false)
public final class RelicWeaponGameTests {
    private static final InteractionHand MAIN = InteractionHand.MAIN_HAND;

    private RelicWeaponGameTests() {}

    private static Player equip(GameTestHelper h, ItemStack held) {
        Player p = h.makeMockPlayer(GameType.SURVIVAL);
        p.setPos(h.absoluteVec(new Vec3(16.5, 3, 10.5)));
        p.setNoGravity(true);
        p.setYRot(0);
        p.setXRot(0);
        p.setItemInHand(MAIN, held);
        ticks(p, 24);
        return p;
    }

    private static void ticks(Player player, int n) {
        for (int i = 0; i < n; i++) player.tick();
    }

    private static Mob spawn(Player player, EntityType<? extends Mob> type, double dx, double dz) {
        var target = type.create(player.level());
        target.setNoAi(true);
        target.setNoGravity(true);
        target.setPos(player.position().add(dx, 0, dz));
        if (!player.level().addFreshEntity(target)) throw new IllegalStateException("missing target");
        return target;
    }

    private static void release(GameTestHelper h, Player p, int hold, boolean crouch, RelicArt expected) {
        ItemStack stack = p.getMainHandItem();
        p.setShiftKeyDown(crouch);
        var use = stack.use(p.level(), p, MAIN);
        h.assertTrue(use.getResult().consumesAction() && p.getUseItem() == stack, "wind-up");
        ticks(p, hold);
        p.releaseUsingItem();
        var cast = RelicCast.active(p);
        h.assertTrue(cast != null && cast.art() == expected && cast.elapsed() == 0, "technique chosen at release");
        h.assertTrue(p.getCooldowns().isOnCooldown(stack.getItem()), "vanilla cooldown");
        h.assertFalse(stack.use(p.level(), p, MAIN).getResult().consumesAction(), "no double cast");
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void castCannotFollowAWeaponIntoAnotherSlot(GameTestHelper h) {
        var stack = COIItems.WHALEFALL.asStack();
        var p = equip(h, stack);
        var mob = spawn(p, EntityType.CREEPER, 0, 2.25);
        try {
            release(h, p, 18, false, RelicArt.SOUNDING);
            p.attack(mob);
            h.assertValueEqual(mob.getHealth(), 20f, "melee locked until contact");
            ticks(p, RelicArt.SOUNDING.contact - 1);
            p.setItemInHand(MAIN, COIItems.WHALEFALL.asStack());
            p.setItemInHand(InteractionHand.OFF_HAND, stack);
            ticks(p, 5);
            h.assertTrue(RelicCast.active(p) == null, "replacement of the same type cancels the cast");
            h.assertValueEqual(stack.getDamageValue(), 0, "no wear after cancel");
            h.assertValueEqual(mob.getHealth(), 20f, "no hidden hit after cancel");
            h.assertTrue(p.getCooldowns().isOnCooldown(stack.getItem()), "cannot evade recovery by switching");
            ticks(p, 65);
            h.assertFalse(stack.use(p.level(), p, InteractionHand.OFF_HAND).getResult().consumesAction(), "main hand only");
        } finally {
            mob.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void haulSelectsTheFirstEnemyAndPaysExactlyOnce(GameTestHelper h) {
        var stack = COIItems.WHALEFALL.asStack();
        var p = equip(h, stack);
        var far = spawn(p, EntityType.CREEPER, 0, 7.3);
        var near = spawn(p, EntityType.CREEPER, 0, 4.5);
        var cow = spawn(p, EntityType.COW, 0, 2.5);
        try {
            release(h, p, 17, true, RelicArt.UNDERTOW);
            ticks(p, 3);
            h.assertValueEqual(near.getHealth(), 20f, "attack has a wind-up");
            ticks(p, 1);
            h.assertValueEqual(near.getHealth(), 15f, "point of contact");
            h.assertTrue(near.getDeltaMovement().z < -.35, "pulled toward caster");
            h.assertValueEqual(far.getHealth(), 20f, "no second victim");
            h.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "passive mob unaffected");
            near.invulnerableTime = 0;
            ticks(p, 20);
            h.assertValueEqual(near.getHealth(), 15f, "recovery never strikes twice");
            h.assertValueEqual(stack.getDamageValue(), 1, "one wear");
            h.assertTrue(RelicCast.active(p) == null, "expired");
        } finally {
            near.discard();
            far.discard();
            cow.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void plungeHasAFrontArcWithAHeavyCentre(GameTestHelper h) {
        var stack = COIItems.WHALEFALL.asStack();
        var p = equip(h, stack);
        var primary = spawn(p, EntityType.CREEPER, 0, 2.6);
        var flank = spawn(p, EntityType.CREEPER, 2.35, 2.5);
        var behind = spawn(p, EntityType.CREEPER, 0, -1.5);
        try {
            release(h, p, 18, false, RelicArt.SOUNDING);
            ticks(p, RelicArt.SOUNDING.contact);
            h.assertValueEqual(primary.getHealth(), 6f, "central impact at " + primary.position().subtract(p.position()));
            h.assertValueEqual(flank.getHealth(), 11f, "outer wave");
            h.assertTrue(primary.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "pinned");
            h.assertValueEqual(behind.getHealth(), 20f, "rear dead zone");
            h.assertValueEqual(stack.getDamageValue(), 3, "one cost for the whole area");
        } finally {
            primary.discard();
            flank.discard();
            behind.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void lowAnchorSweepsBehindButNotThroughStone(GameTestHelper h) {
        var stack = COIItems.WHALEFALL.asStack();
        var p = equip(h, stack);
        var behind = spawn(p, EntityType.CREEPER, 0, -3.25);
        var protectedMob = spawn(p, EntityType.CREEPER, 0, 3.25);
        var edge = spawn(p, EntityType.CREEPER, 5.1, 0);
        var wall = BlockPos.containing(p.position().add(0, 0, 2));
        try {
            h.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            h.getLevel().setBlockAndUpdate(wall.above(), Blocks.STONE.defaultBlockState());
            release(h, p, 21, true, RelicArt.MAELSTROM);
            ticks(p, RelicArt.MAELSTROM.contact);
            h.assertValueEqual(behind.getHealth(), 12f, "rear swept");
            h.assertTrue(behind.getDeltaMovement().z < -.8, "pushed away");
            h.assertValueEqual(protectedMob.getHealth(), 20f, "stone blocks sweep");
            h.assertValueEqual(edge.getHealth(), 20f, "outside radius");
        } finally {
            h.getLevel().setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
            h.getLevel().setBlockAndUpdate(wall.above(), Blocks.AIR.defaultBlockState());
            behind.discard();
            protectedMob.discard();
            edge.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void lightMarksThenPiercesAndTerminatesAtWalls(GameTestHelper h) {
        var stack = COIItems.DAYBREAK.asStack();
        var p = equip(h, stack);
        var first = spawn(p, EntityType.CREEPER, 0, 4.2);
        var second = spawn(p, EntityType.CREEPER, 0, 7.4);
        var third = spawn(p, EntityType.CREEPER, 0, 11.9);
        var wall = BlockPos.containing(p.position().add(0, 1, 9));
        try {
            h.getLevel().setBlockAndUpdate(wall, Blocks.STONE.defaultBlockState());
            release(h, p, 0, false, RelicArt.FIRST_LIGHT);
            ticks(p, 24);
            h.assertValueEqual(first.getHealth(), 16f, "pilot light");
            h.assertTrue(first.hasEffect(MobEffects.GLOWING), "mark");
            h.assertValueEqual(second.getHealth(), 20f, "tap stops after one");
            first.invulnerableTime = 0;
            release(h, p, 15, false, RelicArt.MERIDIAN);
            ticks(p, RelicArt.MERIDIAN.contact);
            h.assertValueEqual(first.getHealth(), 5f, "illuminated");
            h.assertValueEqual(second.getHealth(), 12f, "unmarked");
            h.assertValueEqual(third.getHealth(), 20f, "stone stops the ray");
            h.assertValueEqual(stack.getDamageValue(), 3, "tap and one focus");
        } finally {
            h.getLevel().setBlockAndUpdate(wall, Blocks.AIR.defaultBlockState());
            first.discard();
            second.discard();
            third.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void vigilProtectsOnlyOnSuccessfulCombat(GameTestHelper h) {
        var stack = COIItems.DAYBREAK.asStack();
        var p = equip(h, stack);
        release(h, p, 15, true, RelicArt.VIGIL);
        ticks(p, 80);
        h.assertFalse(p.hasEffect(MobEffects.DAMAGE_RESISTANCE), "no benefit in an empty room");
        var enemy = spawn(p, EntityType.CREEPER, -1, -1);
        var pet = spawn(p, EntityType.WOLF, 2, 0);
        var ally = spawn(p, EntityType.CREEPER, 1, 3);
        var board = h.getLevel().getScoreboard();
        var team = board.addPlayerTeam("rel" + h.getLevel().random.nextInt(100000));
        try {
            board.addPlayerToTeam(p.getScoreboardName(), team);
            board.addPlayerToTeam(ally.getScoreboardName(), team);
            PlayerExposure.setInfection(p, 800);
            enemy.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300));
            release(h, p, 24, true, RelicArt.VIGIL);
            ticks(p, RelicArt.VIGIL.contact);
            h.assertValueEqual(enemy.getHealth(), 14f, "attributed stage II arts damage");
            h.assertValueEqual(enemy.getEffect(MobEffects.GLOWING).getDuration(), 300, "respect a longer mark");
            h.assertTrue(enemy.hasEffect(MobEffects.WEAKNESS), "weaken nearby threat");
            h.assertTrue(p.hasEffect(MobEffects.DAMAGE_RESISTANCE), "combat guard");
            h.assertValueEqual(ally.getHealth(), 20f, "allied monster");
            h.assertValueEqual(pet.getHealth(), pet.getMaxHealth(), "non-enemy");
        } finally {
            board.removePlayerTeam(team);
            enemy.discard();
            pet.discard();
            ally.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void onlyTheActualMainHandUseCanPrimeARelic(GameTestHelper h) {
        var stack = COIItems.DAYBREAK.asStack();
        var p = equip(h, stack);
        var weapon = COIItems.DAYBREAK.get();
        weapon.releaseUsing(stack, p.level(), p, 0);
        h.assertTrue(RelicCast.active(p) == null, "no phantom cast on a held item");
        stack.use(p.level(), p, MAIN);
        ticks(p, 4);
        weapon.releaseUsing(stack.copy(), p.level(), p, 0);
        h.assertTrue(RelicCast.active(p) == null, "only the original stack");
        weapon.releaseUsing(stack, p.level(), p, 0);
        h.assertTrue(RelicCast.active(p).art() == RelicArt.FIRST_LIGHT, "spoofed duration cannot skip detent");
        p.stopUsingItem();
        ticks(p, RelicArt.FIRST_LIGHT.cooldown + 1);
        h.assertFalse(p.getCooldowns().isOnCooldown(weapon), "cooldown expires");
        stack.use(p.level(), p, MAIN);
        ticks(p, weapon.windup + 1);
        p.setItemInHand(MAIN, COIItems.WHALEFALL.asStack());
        p.releaseUsingItem();
        h.assertTrue(RelicCast.active(p) == null, "switch while aiming cancels use");
        h.assertFalse(p.getCooldowns().isOnCooldown(weapon), "cancelled charge pays no cooldown");
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void meridianStopsAfterTheFirstFourVisibleEnemies(GameTestHelper h) {
        var stack = COIItems.DAYBREAK.asStack();
        var p = equip(h, stack);
        List<Mob> enemies = new ArrayList<>();
        try {
            // Create farthest first to catch implementations that depend on entity order.
            for (int i = 5; i > 0; i--) enemies.addFirst(spawn(p, EntityType.CREEPER, 0, 3 * i));
            var outside = spawn(p, EntityType.CREEPER, 1.75, 2);
            enemies.add(outside);
            release(h, p, 15, false, RelicArt.MERIDIAN);
            ticks(p, RelicArt.MERIDIAN.contact);
            for (int i = 0; i < enemies.size(); i++)
                h.assertValueEqual(enemies.get(i).getHealth(), i < 4 ? 12f : 20f, "beam victim " + i);
            h.assertValueEqual(stack.getDamageValue(), 2, "cost independent of penetration");
        } finally {
            enemies.forEach(Mob::discard);
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void fullyRecoveredMirrorBlowCanSetUpTheRapier(GameTestHelper h) {
        var stack = COIItems.DAYBREAK.asStack();
        var p = equip(h, stack);
        var enemy = spawn(p, EntityType.CREEPER, 0, 2);
        var other = spawn(p, EntityType.CREEPER, 1.1, 2);
        try {
            h.assertValueEqual(p.getAttributeValue(Attributes.ATTACK_DAMAGE), 4.0, "light frame");
            p.attack(enemy);
            h.assertTrue(enemy.hasEffect(MobEffects.GLOWING), "full strike kindles the mirror");
            h.assertValueEqual(enemy.getHealth(), 16f, "ordinary hit");
            p.attack(other);
            h.assertFalse(other.hasEffect(MobEffects.GLOWING), "no mark while recovering");
            p.setItemInHand(MAIN, COIItems.RAPIER.asStack());
            ticks(p, 14);
            enemy.invulnerableTime = 0;
            p.attack(enemy);
            h.assertValueEqual(enemy.getHealth(), 9f, "rapier takes the seven point opening");
            h.assertTrue(enemy.hasEffect(MobEffects.GLOWING), "setup remains available");
        } finally {
            enemy.discard();
            other.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void lastUseBreaksOnlyAfterTheWholeImpact(GameTestHelper h) {
        var stack = COIItems.WHALEFALL.asStack();
        stack.setDamageValue(stack.getMaxDamage() - 1);
        var p = equip(h, stack);
        var a = spawn(p, EntityType.CREEPER, 1.5, 0);
        var b = spawn(p, EntityType.CREEPER, -1.5, 0);
        try {
            h.assertValueEqual(p.getAttributeValue(Attributes.ATTACK_DAMAGE), 10.0, "heavy frame");
            release(h, p, 19, true, RelicArt.MAELSTROM);
            ticks(p, RelicArt.MAELSTROM.contact);
            h.assertValueEqual(a.getHealth(), 12f, "first side");
            h.assertValueEqual(b.getHealth(), 12f, "second side");
            h.assertTrue(p.getMainHandItem().isEmpty(), "broke at contact");
            ticks(p, 2);
            h.assertTrue(RelicCast.active(p) == null, "broken item releases the arms");
        } finally {
            a.discard();
            b.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void lateObserversSeeHoldsStrokesAndInterruptions(GameTestHelper h) {
        for (var item : List.of(COIItems.WHALEFALL.get(), COIItems.DAYBREAK.get())) {
            var stack = item.getDefaultInstance();
            var p = equip(h, stack);
            h.assertTrue(RelicCast.snapshot(p) == null, "idle tracking is silent");
            stack.use(p.level(), p, MAIN);
            ticks(p, 8);
            var hold = RelicCast.snapshot(p);
            h.assertValueEqual(hold.phase(), Phase.HOLD, "no early cast");
            h.assertValueEqual(hold.elapsed(), 8, "held ticks at join");
            h.assertTrue(RelicCast.active(p) == null, "observing does not release");
            ticks(p, 32);
            h.assertValueEqual(RelicCast.snapshot(p).elapsed(), item.windup, "long hold stops at the detent");
            p.setShiftKeyDown(true);
            p.releaseUsingItem();
            ticks(p, 2);
            var swing = RelicCast.snapshot(p);
            h.assertValueEqual(swing.phase(), Phase.STROKE, "release updates pose");
            h.assertValueEqual(swing.art(), item.select(item.windup, true), "actual crouching release");
            h.assertValueEqual(swing.elapsed(), 2, "do not restart the stroke");
            p.setItemInHand(MAIN, stack.copy());
            ticks(p, 1);
            h.assertTrue(RelicCast.snapshot(p) == null, "interruption clears late join state");
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "relic_arms")
    public static void impactWakesAdvanceOnlyOnLiveTicks(GameTestHelper h) {
        var clock = new EquipmentClock();
        long first = clock.now();
        for (int i = 0; i < 10; i++) clock.tick(false, true);
        long second = clock.now();
        for (int i = 0; i < 40; i++) {
            clock.tick(true, true);
            clock.tick(false, false);
        }
        h.assertValueEqual(clock.now(), second, "pause and tick freeze preserve both effects");
        for (int pass = 0; pass < 3; pass++) {
            h.assertValueEqual(clock.age(first, .75f), 10.75f, "render passes do not consume time");
            h.assertValueEqual(clock.age(second, .75f), .75f, "second contact has its own origin");
        }
        clock.tick(false, true);
        h.assertFalse(clock.expired(first), "last visible tick");
        clock.tick(false, true);
        h.assertTrue(clock.expired(first), "exactly twelve ticks");
        h.assertFalse(clock.expired(second), "newer contact still visible");
        for (int i = 12; i < 80; i++) clock.tick(false, true);
        h.assertValueEqual(clock.pulse(.5f), .5f / 80, "tool pulse wraps smoothly");
        h.assertTrue(clock.expired(second), "rolling the pulse does not restart old effects");
        clock.reset();
        h.assertValueEqual(clock.now(), 0L, "logout");
        h.succeed();
    }

    @GameTest(template = "empty", batch = "relic_arms")
    public static void allArtsAndImpactEndpointsRoundTrip(GameTestHelper h) {
        var bytes = new RegistryFriendlyByteBuf(Unpooled.buffer(), h.getLevel().registryAccess());
        try {
            var caster = h.makeMockPlayer(GameType.SURVIVAL);
            var a = new Vec3(-3.15, 86.625, 26.75);
            var b = new Vec3(2.25, 73.5, 44.125);
            for (var art : RelicArt.values()) {
                for (var phase : Phase.values()) {
                    var cue = new RelicCastPayload(caster, art, phase, Math.max(0, art.contact - 1));
                    RelicCastPayload.STREAM_CODEC.encode(bytes, cue);
                    h.assertValueEqual(RelicCastPayload.STREAM_CODEC.decode(bytes), cue, "hand time");
                    RelicCast.observe(caster, cue);
                    h.assertTrue(RelicCast.active(caster) == null, "client clock cannot arm a server player");
                }
                for (var beat : RelicImpactPayload.Beat.values()) {
                    var hit = new RelicImpactPayload(art, a, b, beat);
                    RelicImpactPayload.STREAM_CODEC.encode(bytes, hit);
                    h.assertValueEqual(RelicImpactPayload.STREAM_CODEC.decode(bytes), hit, "confirmed endpoints");
                    h.assertFalse(bytes.isReadable(), "no trailing data");
                }
            }
        } finally {
            bytes.release();
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "relic_arms")
    public static void bothHandsStayOnTheHaftThroughEveryTechnique(GameTestHelper h) {
        for (RelicArt art : RelicArt.values()) {
            var arm = Armament.of(art);
            int owners = (COIItems.WHALEFALL.get().owns(art) ? 1 : 0)
                    + (COIItems.DAYBREAK.get().owns(art) ? 1 : 0)
                    + (int) COIItems.ORDNANCE.values().stream().filter(item -> item.get().arm == arm).count()
                    + (int) COIItems.ARMS.values().stream().filter(item -> item.get().owns(art)).count();
            h.assertValueEqual(owners, 1, "one mechanism for " + art);
            if (arm != null && arm.ranged()) continue;
            boolean two = arm == null ? COIItems.WHALEFALL.get().owns(art) : arm.twoHanded;
            for (int side : new int[]{1, -1}) {
                for (boolean slim : new boolean[]{false, true}) {
                    var shoulder = new Vector3f(side * 5, 0, .8f);
                    var other = new Vector3f(shoulder).mul(-1, 1, -1);
                    WeaponGrip previous = null;
                    for (int frame = 0; frame <= art.duration * 4; frame++) {
                        float t = frame * .25f;
                        var stroke = arm == null ? RelicStroke.at(two, 50, 0, 0, 1, 1, 100, false, 0, art, t, slim)
                                : ArmStroke.at(arm, 50, 0, 0, 1, 1, 100, false, 0, art, t, slim);
                        var body = stroke.body(side, shoulder, .71f, -.43f, two);
                        var camera = arm == null ? stroke.camera(side, two) : ArmStroke.camera(arm, stroke, side, two);
                        for (WeaponGrip pose : List.of(body, camera)) {
                            h.assertTrue(pose.attitude().isFinite() && pose.leading().isFinite(), "finite pose");
                            h.assertTrue((pose.trailing() != null) == two, "offhand clear for light");
                            if (two) {
                                var expected = pose.attitude().transform(new Vector3f(WeaponGrip.SPACING, 0, 0));
                                h.assertTrue(pose.leading().distance(new Vector3f(pose.trailing()).add(expected)) < .001f,
                                        "grip spacing");
                            }
                        }
                        h.assertTrue(WeaponGrip.modelAngles(shoulder, body.leading(), side, slim).isFinite(), "arm angles");
                        h.assertTrue(Math.abs(body.leading().distance(shoulder) - WeaponGrip.REACH) < .001f, "leading arm");
                        if (two) h.assertTrue(Math.abs(body.trailing().distance(other) - WeaponGrip.REACH) < .001f,
                                "supporting arm");
                        if (previous != null)
                            h.assertTrue(Math.abs(previous.attitude().dot(camera.attitude())) > .83f,
                                    "no camera flip in " + art + " at " + frame);
                        previous = camera;
                    }
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "relic_arms")
    public static void prismCastsClearTheForearmAndReticle(GameTestHelper h) {
        for (var art : List.of(RelicArt.FIRST_LIGHT, RelicArt.MERIDIAN)) {
            for (int side : new int[]{1, -1}) {
                var shoulder = new Vector3f(5 * side, 0, 0);
                for (boolean reduced : new boolean[]{false, true}) {
                    // Sample contact and the first three ticks of kickback.
                    for (int i = 0; i <= 12; i++) {
                        var stroke = RelicStroke.at(false, 50, 0, 0, 1, 1, 100, false, 0,
                                art, art.contact + i * .25f, reduced);
                        var first = stroke.camera(side, false);
                        checkPrismGrip(h, first, WeaponGrip.cameraElbow(side), side, true);
                        checkPrismGrip(h, stroke.body(side, shoulder, 0, 0, false), shoulder, side, false);
                    }
                }
            }
        }
        h.succeed();
    }

    private static void checkPrismGrip(GameTestHelper h, WeaponGrip pose, Vector3f pivot, int side, boolean camera) {
        // Local part centres in scripts/art/daybreak.mjs, in model pixels.
        var shaft = pose.attitude().transform(new Vector3f(1, 0, 0));
        var arm = new Vector3f(pose.leading()).sub(pivot).normalize();
        var cap = new Vector3f(shaft).mul(-7.125f);
        float clearance = cap.fma(-cap.dot(arm), arm).length();
        h.assertTrue(clearance > 4, "mirror butt must clear the sleeve");
        var lens = new Vector3f(pose.center()).fma(16.375f, shaft);
        h.assertTrue(lens.x * side > 7.5f && lens.z < (camera ? -25 : -16),
                "extended lens must leave the aim line open");
    }

    @GameTest(template = "empty", batch = "relic_arms")
    public static void craftersRequireBothDifferentLocalTrophies(GameTestHelper h) {
        verifyRecipe(h, COIItems.WHALEFALL.get(), COIItems.AEGIR_PRESSURE_SCUTE.get(),
                COIItems.AEGIR_RESONANT_MARROW.get());
        verifyRecipe(h, COIItems.DAYBREAK.get(), COIItems.IBERIAN_WINCH_SPRING.get(),
                COIItems.IBERIAN_EVERBURNING_WICK.get());
        for (Armament arm : Armament.values()) {
            var plan = ForgePlan.of(arm);
            verifyRecipe(h, COIItems.armament(arm).get(), plan.first.trophy.get(), plan.second.trophy.get());
        }
        h.succeed();
    }

    private static Player cast(GameTestHelper h, Armament arm, RelicArt art) {
        var held = COIItems.ARMS.get(arm).asStack();
        var player = equip(h, held);
        release(h, player, art == arm.tap ? 3 : 28, art == arm.alternate, art);
        return player;
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void relicDetentsBoundTheirCostsAndExcludeBystanders(GameTestHelper h) {
        for (var arm : COIItems.ARMS.keySet()) {
            for (var art : List.of(arm.tap, arm.charged, arm.alternate)) {
                Player player = cast(h, arm, art);
                var held = player.getMainHandItem();
                var cow = spawn(player, EntityType.COW, 0, 2);
                var foe = spawn(player, EntityType.CREEPER, 0, 3.5);
                try {
                    ticks(player, art.contact - 1);
                    h.assertValueEqual(held.getDamageValue(), 0, "wear only on contact " + art);
                    h.assertValueEqual(foe.getHealth(), 20f, "damage only on contact " + art);
                    ticks(player, 1);
                    h.assertValueEqual(held.getDamageValue(), art.wear, "contact cost " + art);
                    h.assertTrue(player.getCooldowns().isOnCooldown(held.getItem()), "recovery " + art);
                    ticks(player, art.duration + 55);
                    h.assertTrue(RelicCast.active(player) == null, "no leaked pose " + art);
                    h.assertFalse(player.hasData(COIAttachments.ART_ECHO), "no leaked aftershock " + art);
                    h.assertValueEqual(held.getDamageValue(), art.wear, "one cost " + art);
                    h.assertValueEqual(cow.getHealth(), cow.getMaxHealth(), "bystander " + art);
                    h.assertTrue(cow.getActiveEffects().isEmpty(), "innocent mob " + art);
                } finally {
                    cow.discard();
                    foe.discard();
                }
            }
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void roseHooksAndLingeringInkRespectGeometry(GameTestHelper h) {
        Player player = cast(h, Armament.MARLIN, RelicArt.SILK_HOOK);
        var a = spawn(player, EntityType.CREEPER, 0, 4);
        var b = spawn(player, EntityType.CREEPER, 1.5, 4);
        var c = spawn(player, EntityType.CREEPER, -1.5, 4);
        var far = spawn(player, EntityType.CREEPER, 0, 6);
        var wall = BlockPos.containing(player.position().add(0, 0, 2));
        try {
            ticks(player, RelicArt.SILK_HOOK.contact);
            for (var foe : List.of(a, b, c)) {
                h.assertValueEqual(foe.getHealth(), 16f, "cone hits three");
                h.assertTrue(foe.getDeltaMovement().z < -.2, "hook returns");
            }
            h.assertValueEqual(far.getHealth(), 20f, "target limit");
            b.discard();
            c.discard();
            a.invulnerableTime = 0;
            player = cast(h, Armament.PALIMPSEST, RelicArt.KRAKEN);
            ticks(player, RelicArt.KRAKEN.contact);
            h.assertTrue(a.getHealth() < 16 && a.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "ink arm snares");
            for (var pos : List.of(wall, wall.above())) h.getLevel().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
            a.invulnerableTime = 0;
            float health = a.getHealth();
            ticks(player, 43);
            h.assertValueEqual(a.getHealth(), health, "new wall stops armed ink");
            h.assertValueEqual(far.getHealth(), 20f, "no damage behind new cover");
        } finally {
            for (var pos : List.of(wall, wall.above())) h.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            for (var foe : List.of(a, b, c, far)) foe.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void chorusHealsOnlyOnContactAndEndsOnIdenticalSwap(GameTestHelper h) {
        var p = cast(h, Armament.THRENODY, RelicArt.REFRAIN);
        p.getFoodData().setFoodLevel(8);
        p.setHealth(10);
        ticks(p, RelicArt.REFRAIN.contact);
        h.assertValueEqual(p.getHealth(), 10f, "no free healing");
        var mob = spawn(p, EntityType.CREEPER, 1, 3);
        try {
            ticks(p, 16);
            h.assertValueEqual(p.getHealth(), 11f, "moving wave heals once");
            h.assertValueEqual(mob.getHealth(), 17.5f, "timed pulse");
            mob.invulnerableTime = 0;
            p.setItemInHand(MAIN, p.getMainHandItem().copy());
            ticks(p, 35);
            h.assertValueEqual(mob.getHealth(), 17.5f, "discarded echo");
            h.assertFalse(p.hasData(COIAttachments.ART_ECHO), "no stack transfer");
            var singer = cast(h, Armament.THRENODY, RelicArt.SWAN_SONG);
            singer.setHealth(4);
            ticks(singer, RelicArt.SWAN_SONG.contact);
            h.assertValueEqual(singer.getHealth(), 4f, "no lethal payment");
            h.assertFalse(singer.hasEffect(MobEffects.DAMAGE_BOOST), "no unpaid boon");
        } finally {
            mob.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void brokenBubbleAndCrosscutHaveSeparateDamageBeats(GameTestHelper h) {
        var p = cast(h, Armament.ASTROLABE, RelicArt.AIRLOCK);
        var mob = spawn(p, EntityType.CREEPER, 0, 4);
        try {
            ticks(p, RelicArt.AIRLOCK.contact);
            h.assertTrue(mob.hasEffect(MobEffects.LEVITATION), "bubble lifts");
            mob.invulnerableTime = 0;
            ticks(p, RelicArt.AIRLOCK.cooldown);
            release(h, p, 28, true, RelicArt.REFRACTION);
            ticks(p, RelicArt.REFRACTION.contact);
            h.assertValueEqual(mob.getHealth(), 5.5f, "charged bubble bursts for ten");
            h.assertFalse(mob.hasEffect(MobEffects.LEVITATION) || mob.hasEffect(MobEffects.WEAKNESS), "seal consumed");
            h.assertTrue(mob.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "slow spreads");
            mob.setHealth(20);
            mob.invulnerableTime = 0;
            p = cast(h, Armament.LUCENT, RelicArt.STARFALL);
            ticks(p, RelicArt.STARFALL.contact);
            h.assertValueEqual(mob.getHealth(), 14f, "crosscut one");
            mob.invulnerableTime = 0;
            ticks(p, 11);
            h.assertValueEqual(mob.getHealth(), 14f, "wait for returning edge");
            ticks(p, 1);
            h.assertValueEqual(mob.getHealth(), 7f, "crosscut two");
        } finally {
            mob.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void lucentParriesOneFrontalMeleeHit(GameTestHelper h) {
        var p = cast(h, Armament.LUCENT, RelicArt.RIPOSTE);
        var mob = spawn(p, EntityType.CREEPER, 0, 3);
        try {
            ticks(p, RelicArt.RIPOSTE.contact);
            var attack = p.damageSources().mobAttack(mob);
            h.assertFalse(p.hurt(attack, 4), "parry");
            h.assertValueEqual(p.getHealth(), 20f, "blocked");
            h.assertValueEqual(mob.getHealth(), 10f, "counter");
            h.assertTrue(p.hurt(attack, 4), "window spent");
            h.assertTrue(p.getHealth() < 20, "second blow lands");
        } finally {
            mob.discard();
        }
        h.succeed();
    }


    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void mercuryVisitsThreeDistinctTargetsAndThornsFireOnlyOnce(GameTestHelper h) {
        Player p = cast(h, Armament.LODESTAR, RelicArt.QUICK_SILVER);
        var line = List.of(spawn(p, EntityType.CREEPER, 0, 4), spawn(p, EntityType.CREEPER, 1.8, 4),
                spawn(p, EntityType.CREEPER, 3.8, 4), spawn(p, EntityType.CREEPER, 6, 4));
        try {
            ticks(p, RelicArt.QUICK_SILVER.contact);
            for (int i = 0; i < line.size(); i++) {
                var mob = line.get(i);
                h.assertValueEqual(mob.getHealth(), i == 3 ? 20f : 15f + i, "unique bounce " + i);
                h.assertValueEqual(mob.hasEffect(MobEffects.GLOWING), i < 3, "mark " + i);
                mob.invulnerableTime = 0;
            }
            p = cast(h, Armament.DESTREZA, RelicArt.BRIAR_CROWN);
            ticks(p, RelicArt.BRIAR_CROWN.contact);
            var mob = line.getFirst();
            p.hurt(p.damageSources().mobAttack(mob), 5);
            h.assertTrue(p.getHealth() > 17 && p.getHealth() < 20, "partial guard");
            h.assertValueEqual(mob.getHealth(), 9f, "retaliation");
            h.assertTrue(mob.hasEffect(MobEffects.POISON), "coat");
            h.assertFalse(p.hasData(COIAttachments.ART_ECHO), "one counter only");
        } finally {
            line.forEach(Mob::discard);
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void petrelTurnsAHostileArrowAndReleasesTheWindow(GameTestHelper h) {
        var p = cast(h, Armament.PETREL, RelicArt.LEEWARD);
        var skeleton = spawn(p, EntityType.SKELETON, 0, 6);
        try {
            ticks(p, RelicArt.LEEWARD.contact);
            var arrow = new Arrow(p.level(), skeleton, new ItemStack(Items.ARROW), null);
            arrow.setDeltaMovement(0, 0, -2);
            var event = new ProjectileImpactEvent(arrow, new EntityHitResult(p));
            ArtEcho.deflect(event);
            h.assertTrue(event.isCanceled() && arrow.getOwner() == p && arrow.getDeltaMovement().z > 0,
                    "reverse and credit the parrying player");
            ticks(p, 30);
            arrow.setOwner(skeleton);
            var late = new ProjectileImpactEvent(arrow, new EntityHitResult(p));
            ArtEcho.deflect(late);
            h.assertFalse(late.isCanceled(), "expired window");
        } finally {
            skeleton.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void aSickleNeedsAHarvestAndTheHourglassDelaysDamage(GameTestHelper h) {
        Player p = cast(h, Armament.UNDERTIDE, RelicArt.SECOND_TIDE);
        p.setHealth(8);
        p.getFoodData().setFoodLevel(8);
        ticks(p, RelicArt.SECOND_TIDE.contact);
        h.assertValueEqual(p.getHealth(), 8f, "empty swing");
        var foe = spawn(p, EntityType.CREEPER, 0, 4);
        try {
            ticks(p, RelicArt.SECOND_TIDE.cooldown);
            release(h, p, 23, false, RelicArt.SECOND_TIDE);
            ticks(p, RelicArt.SECOND_TIDE.contact);
            h.assertValueEqual(p.getHealth(), 12f, "bonus harvest below half");
            h.assertValueEqual(foe.getHealth(), 10f, "desperate cut");
            foe.invulnerableTime = 0;
            p = cast(h, Armament.EVENTIDE, RelicArt.HOURGLASS);
            ticks(p, RelicArt.HOURGLASS.contact + 23);
            h.assertTrue(foe.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "bind first");
            h.assertValueEqual(foe.getHealth(), 10f, "telegraph before burst");
            ticks(p, 1);
            h.assertFalse(foe.isAlive(), "prism breaks at the advertised time");
        } finally {
            foe.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void censerCleansesAndScoutPrioritizesLitFoes(GameTestHelper h) {
        var p = cast(h, Armament.SAFFRON, RelicArt.INCENSE);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 80));
        p.addEffect(new MobEffectInstance(MobEffects.HUNGER, 80));
        p.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 80));
        ticks(p, RelicArt.INCENSE.contact);
        h.assertFalse(p.hasEffect(MobEffects.POISON) || p.hasEffect(MobEffects.HUNGER), "cleansed");
        h.assertTrue(p.hasEffect(MobEffects.DIG_SPEED), "positive effects untouched");
        p = cast(h, Armament.WAYPOINT, RelicArt.TRIANGULATE);
        var near = spawn(p, EntityType.CREEPER, 0, 3);
        var marked = spawn(p, EntityType.CREEPER, 2, 5);
        try {
            marked.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120));
            ticks(p, RelicArt.TRIANGULATE.contact);
            h.assertValueEqual(near.getHealth(), 20f, "unmarked spared");
            h.assertValueEqual(marked.getHealth(), 15f, "marked priority");
            marked.discard();
            ticks(p, 13);
            h.assertValueEqual(near.getHealth(), 17f, "retarget after removal");
            near.invulnerableTime = 0;
            ticks(p, 13);
            h.assertValueEqual(near.getHealth(), 12f, "third beam uses new mark");
        } finally {
            near.discard();
            marked.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void shelterAndSleepAreSingleUse(GameTestHelper h) {
        var p = cast(h, Armament.HAVEN, RelicArt.SAFE_HARBOUR);
        ticks(p, RelicArt.SAFE_HARBOUR.contact);
        p.hurt(p.damageSources().generic(), 80);
        h.assertValueEqual(p.getHealth(), 1f, "survive with half a heart");
        h.assertFalse(p.hasData(COIAttachments.ART_ECHO), "rescue consumed");
        h.assertTrue(p.hasEffect(MobEffects.REGENERATION), "healing starts");

        var singer = cast(h, Armament.LETHE, RelicArt.LULLABY);
        var mob = spawn(singer, EntityType.CREEPER, 0, 4);
        try {
            mob.setTarget(singer);
            ticks(singer, RelicArt.LULLABY.contact);
            h.assertTrue(mob.getTarget() == null, "forget");
            mob.setTarget(singer);
            h.assertTrue(mob.getTarget() == null, "cannot reacquire until woken");
            mob.hurt(singer.damageSources().playerAttack(singer), 3);
            mob.setTarget(singer);
            h.assertTrue(mob.getTarget() == singer, "damage wakes the target");
        } finally {
            mob.discard();
        }
        h.succeed();
    }


    @GameTest(template = "test_geode", batch = "relic_arms")
    public static void damageWakesOneSleeperAndPreservesOtherSlows(GameTestHelper h) {
        var singer = cast(h, Armament.LETHE, RelicArt.LULLABY);
        var first = spawn(singer, EntityType.CREEPER, -1, 3);
        var second = spawn(singer, EntityType.CREEPER, 1, 3);
        try {
            first.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 1));
            double slowed = first.getAttributeValue(Attributes.MOVEMENT_SPEED);
            ticks(singer, RelicArt.LULLABY.contact);
            h.assertValueEqual(first.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.0, "rooted while asleep");
            h.assertTrue(first.hurt(singer.damageSources().playerAttack(singer), 3), "real hit");
            h.assertFalse(first.hasData(COIAttachments.SLEEP_UNTIL), "wake on damage");
            h.assertValueEqual(first.getAttributeValue(Attributes.MOVEMENT_SPEED), slowed, "restore prior pace");
            h.assertValueEqual(first.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getAmplifier(), 1, "original slow");
            h.assertValueEqual(first.getEffect(MobEffects.MOVEMENT_SLOWDOWN).getDuration(), 140, "original timer");
            h.assertTrue(first.hasEffect(MobEffects.WEAKNESS), "separate weakening remains");
            second.setTarget(singer);
            h.assertTrue(second.getTarget() == null, "other sleeper still ignores its attacker");
            h.assertValueEqual(second.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.0, "other sleeper stays put");
        } finally {
            first.discard();
            second.discard();
        }
        h.succeed();
    }

    @GameTest(template = "test_geode", batch = "relic_arms", timeoutTicks = 100)
    public static void lullabyExpiresWithoutANewTarget(GameTestHelper h) {
        var singer = cast(h, Armament.LETHE, RelicArt.LULLABY);
        var foe = spawn(singer, EntityType.CREEPER, 0, 3);
        double pace = foe.getAttributeValue(Attributes.MOVEMENT_SPEED);
        ticks(singer, RelicArt.LULLABY.contact);
        h.assertTrue(foe.hasData(COIAttachments.SLEEP_UNTIL), "sleep applied");
        h.assertFalse(foe.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "no potion conflict");
        h.runAfterDelay(65, () -> {
            h.assertTrue(foe.isAlive(), "target stayed in the loaded test");
            h.assertValueEqual(foe.getAttributeValue(Attributes.MOVEMENT_SPEED), 0.0, "still asleep");
        });
        h.runAfterDelay(74, () -> {
            try {
                h.assertFalse(foe.hasData(COIAttachments.SLEEP_UNTIL), "expiry clears stale attachment");
                h.assertValueEqual(foe.getAttributeValue(Attributes.MOVEMENT_SPEED), pace, "awake without a target");
                foe.setTarget(singer);
                h.assertTrue(foe.getTarget() == singer, "targeting resumes");
            } finally {
                foe.discard();
            }
            h.succeed();
        });
    }

    private static void verifyRecipe(GameTestHelper h, Item weapon, Item a, Item b) {
        var level = h.getLevel();
        var key = BuiltInRegistries.ITEM.getKey(weapon).withPrefix("mechanical_crafting/");
        var recipe = (MechanicalCraftingRecipe) level.getRecipeManager().byKey(key).orElseThrow().value();
        h.assertTrue(recipe.acceptsMirrored() && recipe.getWidth() == 5 && recipe.getHeight() == 5, "5×5 crafters for " + key);
        var ingredients = recipe.getIngredients();
        var stacks = new ArrayList<ItemStack>();
        for (var ingredient : ingredients)
            stacks.add(ingredient.isEmpty() ? ItemStack.EMPTY : ingredient.getItems()[0].copy());
        h.assertValueEqual(stacks.stream().filter(s -> s.is(a)).count(), 1L, "one first trophy");
        h.assertValueEqual(stacks.stream().filter(s -> s.is(b)).count(), 1L, "one second trophy");
        h.assertFalse(recipe.matches(CraftingInput.of(5, 5, stacks), level), "mechanical only");
        var result = RecipeGridHandler.tryToApplyRecipe(level, grid(h, stacks));
        h.assertTrue(result.is(weapon) && result.getCount() == 1 && result.is(weapon instanceof OrdnanceItem
                ? ItemTags.DURABILITY_ENCHANTABLE : ItemTags.SWORDS), "crafts weapon");
        h.assertTrue(weapon.isValidRepairItem(result, COIItems.ORIGINIUM_ALLOY_INGOT.asStack()), "alloy repairs");
        for (int i = 0; i < stacks.size(); i++) {
            var actual = stacks.get(i);
            if (!actual.is(a) && !actual.is(b)) continue;
            for (var substitute : List.of(ItemStack.EMPTY, new ItemStack(Items.DIAMOND),
                    new ItemStack(actual.is(a) ? b : a), COIItems.ORIGINIUM_ALLOY_INGOT.asStack())) {
                stacks.set(i, substitute);
                h.assertFalse(recipe.matches(MechanicalCraftingInput.of(grid(h, stacks)), level),
                        "missing or substituted guard drop");
            }
            stacks.set(i, actual);
        }
    }

    private static RecipeGridHandler.GroupedItems grid(GameTestHelper h, List<ItemStack> stacks) {
        var entries = new ListTag();
        var registry = h.getLevel().registryAccess();
        for (int i = 0; i < stacks.size(); i++) {
            var entry = new CompoundTag();
            entry.putInt("x", i % 5);
            entry.putInt("y", 4 - i / 5);
            entry.put("item", stacks.get(i).saveOptional(registry));
            entries.add(entry);
        }
        var data = new CompoundTag();
        data.put("Grid", entries);
        var grid = RecipeGridHandler.GroupedItems.read(data, registry);
        grid.calcStats();
        return grid;
    }
}
