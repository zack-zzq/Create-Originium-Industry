package com.mealuet.create_originium_industry.client;

import com.google.common.collect.MapMaker;
import com.mealuet.create_originium_industry.index.COISounds;
import com.mealuet.create_originium_industry.item.InquisitionLanternItem;
import com.mealuet.create_originium_industry.item.RapierItem;
import com.mealuet.create_originium_industry.item.RelicCast;
import com.mealuet.create_originium_industry.item.RelicWeaponItem;
import com.mealuet.create_originium_industry.item.TidesplitterItem;
import com.mealuet.create_originium_industry.item.WatchlightItem;
import com.mealuet.create_originium_industry.item.OrdnanceItem;
import com.mealuet.create_originium_industry.item.animation.WeaponGrip;
import com.mealuet.create_originium_industry.network.WatchlightCyclePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;

/** Render clocks belong to a hand. Durability synchronization can replace its ItemStack at any time. */
final class WeaponActor {
    // Re-tracking the same entity id creates a new client player with a fresh tick clock.
    private static final Map<AbstractClientPlayer, WeaponActor> PLAYERS = new MapMaker().weakKeys().makeMap();
    private static final int STOW_TICKS = 3;
    private final Hand main = new Hand();
    private final Hand off = new Hand();

    record Motion(ItemStack stack, float draw, float recovery, float swing, boolean backhand, WatchlightClock gun) {}

    private static final class Hand {
        ItemStack held = ItemStack.EMPTY;
        ItemStack stowing = ItemStack.EMPTY;
        int changed, deploy, swingStart = -100;
        float lastRecovery, recovery;
        boolean backhand;
        WatchlightClock gun, holster;
        WatchlightCyclePayload pending, aim;
        int pendingAt, aimAt;

        void tick(AbstractClientPlayer player, InteractionHand hand) {
            int tick = player.tickCount;
            ItemStack next = player.getItemInHand(hand);
            if (!weapon(next)) next = ItemStack.EMPTY;
            if (!ItemStack.isSameItem(next, held)) {
                stowing = held;
                holster = gun;
                gun = next.getItem() instanceof WatchlightItem ? new WatchlightClock() : null;
                changed = tick;
                deploy = tick + (stowing.isEmpty() ? 0 : STOW_TICKS);
                swingStart = tick - 100;
                recovery = 0;
            }
            held = next;
            // Equipment, use flags and the server pose can arrive on different ticks.
            // Keep the aim snapshot separate so an immediate shot cannot overwrite it.
            boolean resume = false;
            if (aim != null) {
                if (tick - aimAt > 5) aim = null;
                else if (gun != null && held.is(aim.receiver())) {
                    gun.resumeAim(tick - aimAt + aim.elapsed(), held);
                    aim = null;
                    resume = true;
                }
            }
            if (pending != null) {
                if (tick - pendingAt > 5) pending = null;
                else if (gun != null && held.is(pending.receiver())) {
                    gun.signal(pendingAt, pending);
                    resume |= pending.elapsed() > 0 && pending.elapsed() < WatchlightItem.RELOAD_TICKS;
                    pending = null;
                }
            }
            // Don't replay the draw or its sound over a gesture already in progress.
            if (player != Minecraft.getInstance().player && tick - deploy < 6) {
                if (hand == InteractionHand.MAIN_HAND && held.getItem() instanceof RelicWeaponItem relic) {
                    var cast = RelicCast.active(player);
                    resume = cast != null && relic.owns(cast.art()) || RelicCast.charge(player, relic, 0) > 0;
                }
                if (resume) {
                    deploy = tick - 6;
                    changed = tick - STOW_TICKS;
                    recovery = 1;
                }
            }
            if (tick - changed >= STOW_TICKS) {
                stowing = ItemStack.EMPTY;
                holster = null;
            }
            if (gun != null) gun.tick(player, hand, held);
            if (held.isEmpty()) return;
            // The observer gets the vanilla swing packet, but no local attack clock reset.
            if (player.swinging && hand == player.swingingArm && player.swingTime <= 1 && tick - swingStart > 7) {
                backhand = tick - swingStart < 36 && !backhand;
                swingStart = tick;
                if (hand == InteractionHand.MAIN_HAND) recovery = 0;
            }
            if (tick == deploy || tick == swingStart) sound(player, hand, tick == swingStart);
            lastRecovery = recovery;
            recovery = hand == InteractionHand.OFF_HAND ? 1 : player == Minecraft.getInstance().player
                    ? player.getAttackStrengthScale(.5f)
                    : Math.min(1, recovery + 1 / player.getCurrentItemAttackStrengthDelay());
        }

        // One cue per real transition on each observing client. Neither a render pass nor
        // a durability update can replay it. Impacts and ammunition changes are server cues.
        private void sound(AbstractClientPlayer player, InteractionHand hand, boolean swing) {
            if (player.isSilent() || player.isInvisible() || player.isSpectator() || player.isSleeping()) return;
            if (hand == InteractionHand.OFF_HAND && RelicWeaponItem.occupiesBothHands(player.getMainHandItem()))
                return;
            if (held.getItem() instanceof OrdnanceItem item) {
                if (!swing) player.level().playLocalSound(player.getX(), player.getY(), player.getZ(),
                        COISounds.arm(item.arm.sound("draw")), SoundSource.PLAYERS, .36f, 1, false);
                return;
            }
            if (held.getItem() instanceof RelicWeaponItem relic) {
                player.level().playLocalSound(player.getX(), player.getY(), player.getZ(),
                        swing ? relic.swingSound() : relic.drawSound(), SoundSource.PLAYERS, swing ? .46f : .34f, 1, false);
                return;
            }
            var cue = switch (held.getItem()) {
                case TidesplitterItem ignored -> swing ? COISounds.TIDE_SWING : COISounds.TIDE_DRAW;
                case RapierItem ignored -> swing ? COISounds.RAPIER_THRUST : COISounds.RAPIER_DRAW;
                case InquisitionLanternItem ignored -> COISounds.LANTERN_CHAIN;
                case WatchlightItem ignored -> swing ? null : COISounds.WATCHLIGHT_DRAW;
                default -> null;
            };
            if (cue == null) return;
            float gain = held.getItem() instanceof InquisitionLanternItem ? .23f : swing ? .43f : .31f;
            player.level().playLocalSound(player.getX(), player.getY(), player.getZ(),
                    cue.get(), SoundSource.PLAYERS, gain, 1, false);
        }

        Motion sample(int tick, float t) {
            float elapsed = tick - changed + t;
            if (!stowing.isEmpty() && elapsed < STOW_TICKS) {
                return new Motion(stowing, 1 - WeaponGrip.ease(elapsed / STOW_TICKS), lastRecovery, 100, false, holster);
            }
            if (held.isEmpty()) return null;
            return new Motion(held, WeaponGrip.ease((tick - deploy + t) / 6), Mth.lerp(t, lastRecovery, recovery), tick - swingStart + t, backhand, gun);
        }

        boolean idle() {
            return stowing.isEmpty() && held.isEmpty() && pending == null && aim == null;
        }
    }

    static boolean weapon(ItemStack stack) {
        return stack.getItem() instanceof TidesplitterItem || stack.getItem() instanceof WatchlightItem
                || stack.getItem() instanceof RapierItem || stack.getItem() instanceof InquisitionLanternItem
                || stack.getItem() instanceof RelicWeaponItem;
    }

    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player)) return;
        WeaponActor actor = of(player);
        if (actor == null) {
            if (!weapon(player.getMainHandItem()) && !weapon(player.getOffhandItem())) return;
            actor = new WeaponActor();
            PLAYERS.put(player, actor);
        }
        actor.main.tick(player, InteractionHand.MAIN_HAND);
        actor.off.tick(player, InteractionHand.OFF_HAND);
        if (actor.main.idle() && actor.off.idle()) PLAYERS.remove(player);
    }

    static WeaponActor of(AbstractClientPlayer player) {
        return PLAYERS.get(player);
    }

    static void signal(AbstractClientPlayer player, WatchlightCyclePayload packet) {
        var actor = PLAYERS.computeIfAbsent(player, ignored -> new WeaponActor());
        var hand = packet.offhand() ? actor.off : actor.main;
        if (packet.phase() == WatchlightCyclePayload.Phase.AIM) {
            hand.aim = packet;
            hand.aimAt = player.tickCount;
        } else {
            hand.pending = packet;
            hand.pendingAt = player.tickCount;
        }
    }

    Motion motion(AbstractClientPlayer player, InteractionHand hand, float t) {
        return (hand == InteractionHand.MAIN_HAND ? main : off).sample(player.tickCount, t);
    }
}
