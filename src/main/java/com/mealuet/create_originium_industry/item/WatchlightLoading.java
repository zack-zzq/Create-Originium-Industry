package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.index.COIAttachments;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.index.COISounds;
import com.mealuet.create_originium_industry.network.WatchlightCyclePayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import static com.mealuet.create_originium_industry.item.WatchlightItem.RELOAD_TICKS;

/** One transient action per player. No rounds are reserved, dropped or paid for until the latch closes. */
public final class WatchlightLoading {
    private int recovery;
    private int loweredAt = -72000;

    // Time spent looking down a sight before a reload cannot prime the next cartridge.
    static int aimTicks(Player player) {
        return aimTicks(player, player.getTicksUsingItem());
    }

    static boolean reachesFocus(Player player, int windup) {
        // onUseTick precedes the item's countdown, but ServerLevel already
        // advanced tickCount. Only the former needs the upcoming tick.
        return aimTicks(player, player.getTicksUsingItem() + 1) == windup;
    }

    private static int aimTicks(Player player, int heldTicks) {
        if (!player.isUsingItem()) return 0;
        var action = player.getExistingData(COIAttachments.WATCHLIGHT_LOADING).orElse(null);
        if (action == null) return heldTicks;
        return action.hand != null ? 0 :
                Math.min(heldTicks, Math.max(0, player.tickCount - action.loweredAt));
    }

    private InteractionHand hand;
    private ItemStack gun = ItemStack.EMPTY;
    private WatchlightCylinder initial = WatchlightCylinder.EMPTY;
    private int elapsed;
    private int incoming;

    public static boolean active(Player player) {
        var action = player.getExistingData(COIAttachments.WATCHLIGHT_LOADING).orElse(null);
        return action != null && action.hand != null;
    }

    // A vanilla item cooldown would also block raising the sights after a shot from the hip.
    static void fired(Player player) {
        fired(player, WatchlightItem.RECOVERY_TICKS);
    }

    static void fired(Player player, int ticks) {
        player.getData(COIAttachments.WATCHLIGHT_LOADING).recovery = ticks;
    }

    static boolean recovering(Player player) {
        var action = player.getExistingData(COIAttachments.WATCHLIGHT_LOADING).orElse(null);
        return action != null && action.recovery > 0;
    }

    /** Accept an R press during recoil, but never restart a cycle or open a full cylinder. */
    public static void request(Player player, InteractionHand hand) {
        if (player.level().isClientSide || !WatchlightItem.ready(player, hand)
                || player.getCooldowns().isOnCooldown(player.getItemInHand(hand).getItem())) return;
        var action = player.getData(COIAttachments.WATCHLIGHT_LOADING);
        if (action.hand != null) return;
        var stack = player.getItemInHand(hand);
        var cylinder = WatchlightCylinder.of(stack);
        if (rounds(player, stack, cylinder, false) == 0) return;
        action.hand = hand;
        action.gun = stack;
        action.initial = cylinder;
    }

    private static int rounds(Player player, ItemStack gun, WatchlightCylinder initial, boolean consume) {
        int capacity = WatchlightCylinder.CAPACITY;
        if (!player.isCreative()) capacity = Math.min(capacity, gun.getMaxDamage() - gun.getDamageValue());
        int needed = Math.max(0, capacity - initial.remaining());
        if (player.isCreative() || needed == 0) return needed;
        var slots = player.getInventory().items;
        int count = 0;
        for (int i = -1; i < slots.size() && count < needed; i++) {
            var stack = i == -1 ? player.getOffhandItem() : slots.get(i);
            if (!stack.is(COIItems.ORIGINIUM_SHARD.get())) continue;
            int take = Math.min(stack.getCount(), needed - count);
            if (consume) stack.shrink(take);
            count += take;
        }
        return count;
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;
        var action = player.getExistingData(COIAttachments.WATCHLIGHT_LOADING).orElse(null);
        if (action != null && action.recovery > 0) --action.recovery;
        if (action == null || action.hand == null) {
            var hand = WatchlightItem.activeHand(player);
            if (hand == null || !WatchlightCylinder.of(player.getItemInHand(hand)).empty()) return;
            request(player, hand);
            action = player.getData(COIAttachments.WATCHLIGHT_LOADING);
        }
        if (action.hand != null) action.advance(player);
    }

    private void advance(Player player) {
        if (!WatchlightItem.ready(player, hand) || player.getItemInHand(hand) != gun
                || !initial.equals(WatchlightCylinder.of(gun))) {
            stop(player);
            return;
        }
        if (recovery > 0) return;
        if (player.getCooldowns().isOnCooldown(gun.getItem())) {
            stop(player);
            return;
        }
        int available = rounds(player, gun, initial, false);
        if (available == 0) {
            stop(player);
            return;
        }
        if (incoming != available) {
            incoming = available;
            WatchlightCyclePayload.loading(player, hand, gun.getItem(), initial.remaining() + incoming, elapsed).broadcast(player);
        }
        Armament arm = gun.getItem() instanceof OrdnanceItem item ? item.arm : null;
        switch (++elapsed) {
            case 5 -> click(player, arm == null ? COISounds.WATCHLIGHT_OPEN.get() : COISounds.arm(arm.sound("open")), .45f);
            case 12 -> {
                if (arm != null) break;
                if (initial.spent() == 1) click(player, COISounds.WATCHLIGHT_EJECT_ONE.get(), .45f);
                else if (initial.spent() > 1) click(player, COISounds.WATCHLIGHT_EJECT.get(), .5f);
            }
            case 23 -> click(player, arm == null ? COISounds.WATCHLIGHT_SEAT.get() : COISounds.arm(arm.sound("seat")), .52f);
            case 31 -> click(player, arm == null ? COISounds.WATCHLIGHT_CLOSE.get() : COISounds.arm(arm.sound("latch")), .53f);
            case RELOAD_TICKS -> {
                int total = initial.remaining() + rounds(player, gun, initial, true);
                new WatchlightCylinder(total, 0).store(gun);
                stop(player);
            }
        }
    }

    private void stop(Player player) {
        if (elapsed > 0) {
            loweredAt = player.tickCount;
            WatchlightCyclePayload.loading(player, hand, gun.getItem(), 0, RELOAD_TICKS).broadcast(player);
        }
        hand = null;
        gun = ItemStack.EMPTY;
        initial = WatchlightCylinder.EMPTY;
        incoming = elapsed = 0;
    }

    private static void click(Player player, SoundEvent sound, float gain) {
        player.level().playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, gain, 1);
    }

    /** Only the new observer needs the initial pose. No prediction of the next shot. */
    public static @Nullable WatchlightCyclePayload snapshot(Player target) {
        var hand = WatchlightItem.activeHand(target);
        if (hand == null || !WatchlightItem.ready(target, hand)) return null;
        var held = target.getItemInHand(hand);
        var action = target.getExistingData(COIAttachments.WATCHLIGHT_LOADING).orElse(null);
        if (action != null && action.hand != null) {
            if (action.elapsed == 0 || action.hand != hand || action.gun != held
                    || !action.initial.equals(WatchlightCylinder.of(held))) return null;
            return WatchlightCyclePayload.loading(target, hand, held.getItem(),
                    action.initial.remaining() + action.incoming, action.elapsed);
        }
        if (!target.isUsingItem()) return null;
        int windup = held.getItem() instanceof OrdnanceItem item ? item.arm.windup : WatchlightItem.FOCUS_TICKS;
        return WatchlightCyclePayload.aiming(target, hand, Math.clamp(aimTicks(target), 0, windup));
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking event) {
        if (!(event.getEntity() instanceof ServerPlayer observer) || !(event.getTarget() instanceof ServerPlayer target)) return;
        var pose = snapshot(target);
        if (pose != null) PacketDistributor.sendToPlayer(observer, pose);
    }
}
