package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.index.COIAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * At most one short echo per caster. No global level queue, chunk ticket, or
 * persistent reference. Drawing a different stack cuts even an identical copy's song.
 */
public final class ArtEcho {
    private ServerLevel level;
    private ItemStack source;
    private RelicArt art;
    private Vec3 point;
    private int elapsed, period, count;

    static void start(ArtStrike cast, Vec3 point, int period, int count) {
        var echo = cast.player().getData(COIAttachments.ART_ECHO);
        echo.level = cast.level();
        echo.source = cast.player().getMainHandItem();
        echo.art = cast.art();
        echo.point = point;
        echo.elapsed = 0;
        echo.period = period;
        echo.count = count;
    }

    private static ArtEcho current(Player p) {
        var state = p.getExistingData(COIAttachments.ART_ECHO).orElse(null);
        if (state == null) return null;
        if (p.level() == state.level && RelicWeaponItem.ready(p) && p.getMainHandItem() == state.source
                && !state.source.isEmpty() && p.position().distanceToSqr(state.point) <= 32 * 32
                && state.level.hasChunkAt(BlockPos.containing(state.point))) return state;
        p.removeData(COIAttachments.ART_ECHO);
        return null;
    }

    // Advance before RelicCast installs a new echo, so a 12-tick delay is 12 full ticks.
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void tick(PlayerTickEvent.Post event) {
        var player = event.getEntity();
        if (player.level().isClientSide) return;
        var echo = current(player);
        if (echo == null || ++echo.elapsed % echo.period != 0) return;
        var cast = new ArtStrike(echo.level, player, echo.art);
        int beat = echo.elapsed / echo.period;
        if (beat == echo.count) player.removeData(COIAttachments.ART_ECHO);
        AbyssalArts.repeat(cast, echo.point, beat);
    }

    @SubscribeEvent
    public static void parry(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide || event.getAmount() <= 0
                || event.getSource().is(DamageTypeTags.BYPASSES_SHIELD)
                || !(event.getSource().getEntity() instanceof LivingEntity attacker)
                || !RelicTargets.hostile(player, attacker) || !player.hasLineOfSight(attacker)) return;
        var echo = current(player);
        if (echo == null || echo.art != RelicArt.RIPOSTE || event.getSource().getDirectEntity() != attacker
                || player.distanceToSqr(attacker) > 25
                || attacker.position().subtract(player.position()).normalize().dot(RelicTargets.flat(player)) < .25) return;

        event.setCanceled(true);
        player.removeData(COIAttachments.ART_ECHO);
        AbyssalArts.counter(new ArtStrike(echo.level, player, echo.art), attacker);
    }
}
