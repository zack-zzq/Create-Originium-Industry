package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.config.COIClientOptions;
import com.mealuet.create_originium_industry.item.WatchlightCylinder;
import com.mealuet.create_originium_industry.item.WatchlightItem;
import com.mealuet.create_originium_industry.item.OrdnanceItem;
import com.mealuet.create_originium_industry.item.RelicArt;
import com.mealuet.create_originium_industry.item.animation.WatchlightStroke;
import com.mealuet.create_originium_industry.network.WatchlightCyclePayload;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** Raising the sights, reloading and firing have independent clocks. */
final class WatchlightClock {
    private RelicArt art;
    RelicArt shotArt() { return art; }

    private int firedAt = -100;
    private int plannedAt = -100;
    private int incoming;
    private WatchlightCylinder confirmed = WatchlightCylinder.EMPTY;
    private float lastFocus, focus, lastLoad, load;
    private float lastLatch, latch;

    void signal(int tick, WatchlightCyclePayload packet) {
        if (packet.firing()) {
            firedAt = tick;
            art = packet.shotArt();
            confirmed = packet.cylinder();
            plannedAt = -100;
        } else {
            plannedAt = packet.elapsed() < WatchlightItem.RELOAD_TICKS ? tick - packet.elapsed() : -100;
            if (packet.cylinder().loaded() > 0) incoming = packet.cylinder().loaded();
        }
    }

    void tick(AbstractClientPlayer player, InteractionHand hand, ItemStack stack) {
        lastFocus = focus;
        lastLoad = load;
        lastLatch = latch;
        boolean using = player.isUsingItem() && player.getUsedItemHand() == hand && player.getUseItem().is(stack.getItem());
        int elapsed = player.tickCount - plannedAt;
        boolean loading = elapsed >= 0 && elapsed < WatchlightItem.RELOAD_TICKS;
        if (loading) {
            // Restarting during a canceled return must not replay the old stroke backwards.
            if (latch < 1 || elapsed < lastLoad) lastLoad = 0;
            lastLatch = latch = 1;
            load = elapsed;
        } else {
            // Ease a canceled reload shut without playing the remainder of the cycle.
            latch = Math.max(0, latch - .25f);
            if (lastLatch == 0 || load >= WatchlightItem.RELOAD_TICKS - 1) lastLoad = load = 0;
        }
        int ticks = stack.getItem() instanceof OrdnanceItem gun ? gun.arm.windup : WatchlightItem.FOCUS_TICKS;
        float step = (float) WatchlightItem.FOCUS_TICKS / ticks;
        focus = using && !loading && load == 0 ? Math.min(focus + step, WatchlightItem.FOCUS_TICKS) : Math.max(0, focus - 2);
    }

    WatchlightStroke sample(AbstractClientPlayer player, WeaponActor.Motion motion, float t) {
        float shot = player.tickCount - firedAt + t;
        return WatchlightStroke.at(player.tickCount + t, player.walkAnimation.position(t), player.walkAnimation.speed(t),
                motion.draw(), Mth.lerp(t, lastFocus, focus), Mth.lerp(t, lastLoad, load),
                Mth.lerp(t, lastLatch, latch), shot, motion.swing(),
                shot < 6 ? confirmed : WatchlightCylinder.of(motion.stack()), incoming, COIClientOptions.reduceFlicker());
    }
}
