package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.index.COIAttachments;
import com.mealuet.create_originium_industry.network.RelicCastPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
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

    public static RelicCast active(Player player) {
        return player.getExistingData(COIAttachments.RELIC_CAST).orElse(null);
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
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(server, new RelicCastPayload(player, art, 0));
    }

    public static void observe(Player player, RelicArt art, int elapsed) {
        if (!player.level().isClientSide || elapsed < 0 || elapsed >= art.duration) return;
        var cast = player.getData(COIAttachments.RELIC_CAST);
        cast.origin = player.level();
        cast.art = art;
        cast.elapsed = elapsed;
    }

    @SubscribeEvent
    public static void track(PlayerEvent.StartTracking event) {
        if (!(event.getEntity() instanceof ServerPlayer observer) || !(event.getTarget() instanceof ServerPlayer target)) return;
        var cast = active(target);
        if (cast != null) PacketDistributor.sendToPlayer(observer, new RelicCastPayload(target, cast.art, cast.elapsed));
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
        var cast = active(player);
        if (cast != null && !cast.advance(player)) player.removeData(COIAttachments.RELIC_CAST);
    }

    private boolean advance(Player player) {
        if (art == null || !RelicWeaponItem.ready(player) || origin != player.level() || ++elapsed >= art.duration)
            return false;
        var held = player.getMainHandItem();
        if (!(held.getItem() instanceof RelicWeaponItem weapon) || !weapon.owns(art))
            return origin.isClientSide && elapsed < 3; // An observer's equipment packet can arrive one tick later.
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
