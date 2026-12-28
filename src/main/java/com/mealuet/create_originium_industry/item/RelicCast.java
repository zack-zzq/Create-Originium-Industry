package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.index.COIAttachments;
import com.mealuet.create_originium_industry.network.RelicCastPayload;
import com.mealuet.create_originium_industry.network.RelicCastPayload.Phase;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Transient per-player state. The weapon must remain equipped until contact. */
public final class RelicCast {
    private ItemStack source;
    private Level origin;
    private RelicArt art;
    private int elapsed;

    // Only used on an observer that entered tracking range during a hold. Equipment
    // can arrive after the using-item flag, so vanilla's remote use timer may stay at zero.
    private boolean holding;
    private int receivedAt;

    private static RelicCast state(Player player) {
        return player.getExistingData(COIAttachments.RELIC_CAST).orElse(null);
    }

    public static RelicCast active(Player player) {
        var cast = state(player);
        return cast != null && !cast.holding ? cast : null;
    }

    public static float charge(Player player, RelicWeaponItem weapon, float partial) {
        if (!usingMainHand(player) || !player.getMainHandItem().is(weapon)) return 0;
        var cast = state(player);
        if (cast != null && cast.holding && weapon.owns(cast.art)) return (cast.elapsed + partial) / weapon.windup;
        return player.getUseItem().is(weapon) ? (player.getTicksUsingItem() + partial) / weapon.windup : 0;
    }

    private static boolean usingMainHand(Player player) {
        return player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND;
    }

    public RelicArt art() { return art; }
    public int elapsed() { return elapsed; }

    static void begin(Player player, ItemStack held, RelicArt art) {
        var cast = player.getData(COIAttachments.RELIC_CAST);
        cast.source = held;
        cast.origin = player.level();
        cast.art = art;
        cast.elapsed = 0;
        player.getCooldowns().addCooldown(held.getItem(), art.cooldown);
        player.resetAttackStrengthTicker();
        if (player instanceof ServerPlayer server)
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(server, new RelicCastPayload(player, art, Phase.STROKE, 0));
    }

    public static void observe(Player player, RelicCastPayload cue) {
        if (!player.level().isClientSide || cue.elapsed() < 0) return;
        if (cue.phase() == Phase.CANCEL) {
            var cast = active(player);
            if (cast != null && cast.art == cue.art()) player.removeData(COIAttachments.RELIC_CAST);
            return;
        }
        if (cue.phase() == Phase.STROKE && cue.elapsed() >= cue.art().duration) return;
        var cast = player.getData(COIAttachments.RELIC_CAST);
        cast.origin = player.level();
        cast.art = cue.art();
        cast.holding = cue.phase() == Phase.HOLD;
        cast.elapsed = cue.elapsed();
        cast.receivedAt = player.tickCount;
    }

    public static RelicCastPayload snapshot(Player player) {
        var cast = active(player);
        if (cast != null) return new RelicCastPayload(player, cast.art, Phase.STROKE, cast.elapsed);
        var held = player.getMainHandItem();
        if (!usingMainHand(player) || player.getUseItem() != held
                || !(held.getItem() instanceof RelicWeaponItem weapon)) return null;
        int ticks = Math.clamp(player.getTicksUsingItem(), 0, weapon.windup);
        return new RelicCastPayload(player, weapon.select(ticks, player.isShiftKeyDown()), Phase.HOLD, ticks);
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking event) {
        if (!(event.getEntity() instanceof ServerPlayer observer) || !(event.getTarget() instanceof ServerPlayer target)) return;
        var cue = snapshot(target);
        if (cue != null) PacketDistributor.sendToPlayer(observer, cue);
    }

    @SubscribeEvent
    public static void attack(AttackEntityEvent event) {
        var player = event.getEntity();
        var cast = active(player);
        if (cast != null && cast.elapsed < cast.art.contact + 3
                || player.isUsingItem() && player.getUseItem().getItem() instanceof RelicWeaponItem) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post event) {
        var player = event.getEntity();
        var cast = state(player);
        if (cast == null || cast.advance(player)) return;
        player.removeData(COIAttachments.RELIC_CAST);
        // Replacing an item with an identical copy doesn't produce an equipment packet.
        if (player instanceof ServerPlayer server && server.level() == cast.origin && cast.art != null
                && cast.elapsed < cast.art.duration && !server.isRemoved())
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(server,
                    new RelicCastPayload(server, cast.art, Phase.CANCEL, cast.elapsed));
    }

    private boolean advance(Player player) {
        if (art == null || !RelicWeaponItem.ready(player) || origin != player.level()) return false;
        if (holding && !usingMainHand(player)) return false;
        if (++elapsed >= art.duration && !holding) return false;
        var held = player.getMainHandItem();
        if (!(held.getItem() instanceof RelicWeaponItem weapon) || !weapon.owns(art))
            return origin.isClientSide && player.tickCount - receivedAt < 3;
        if (holding) {
            elapsed = Math.min(elapsed, weapon.windup);
            return true;
        }
        if (origin instanceof ServerLevel server) {
            if (held != source) return false;
            if (elapsed == art.contact) {
                weapon.strike(server, player, art);
                player.awardStat(Stats.ITEM_USED.get(weapon));
                source.hurtAndBreak(art.wear, player, EquipmentSlot.MAINHAND);
            }
        }
        return true;
    }
}
