package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.index.COIAttachments;
import com.mealuet.create_originium_industry.index.COISounds;
import com.mealuet.create_originium_industry.network.RelicImpactPayload.Beat;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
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
        switch (Armament.of(echo.art).family()) {
            case ABYSSAL -> AbyssalArts.repeat(cast, echo.point, beat);
            case IBERIAN -> IberianArts.repeat(cast, echo.point, beat);
            case ORDNANCE -> OrdnanceArts.repeat(cast, echo.point, beat);
        }
    }

    @SubscribeEvent
    public static void parry(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Player player) || player.level().isClientSide || event.getAmount() <= 0
                || event.getSource().is(DamageTypeTags.BYPASSES_SHIELD)
                || !(event.getSource().getEntity() instanceof LivingEntity attacker)
                || !RelicTargets.hostile(player, attacker) || !player.hasLineOfSight(attacker)) return;
        var echo = current(player);
        if (echo == null) return;
        if (echo.art == RelicArt.NACRE && player.distanceToSqr(attacker) <= 16 * 16
                && attacker.position().subtract(player.position()).normalize().dot(RelicTargets.flat(player)) > .3) {
            player.removeData(COIAttachments.ART_ECHO);
            event.setCanceled(true);
            OrdnanceArts.counter(new ArtStrike(echo.level, player, echo.art), attacker);
            return;
        }
        if (echo.art == RelicArt.BRIAR_CROWN && player.distanceToSqr(attacker) <= 25) {
            player.removeData(COIAttachments.ART_ECHO);
            event.setAmount(event.getAmount() * .28f);
            IberianArts.thorns(new ArtStrike(echo.level, player, echo.art), attacker);
            return;
        }
        if (echo.art != RelicArt.RIPOSTE || event.getSource().getDirectEntity() != attacker
                || player.distanceToSqr(attacker) > 25
                || attacker.position().subtract(player.position()).normalize().dot(RelicTargets.flat(player)) < .25) return;

        event.setCanceled(true);
        player.removeData(COIAttachments.ART_ECHO);
        AbyssalArts.counter(new ArtStrike(echo.level, player, echo.art), attacker);
    }

    @SubscribeEvent
    public static void deflect(ProjectileImpactEvent event) {
        if (!(event.getRayTraceResult() instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof Player p) || p.level().isClientSide
                || !(event.getProjectile() instanceof AbstractArrow arrow)
                || !(arrow.getOwner() instanceof LivingEntity shooter) || !RelicTargets.hostile(p, shooter)) return;
        var echo = current(p);
        if (echo == null || echo.art != RelicArt.LEEWARD
                || !arrow.deflect(ProjectileDeflection.REVERSE, p, p, true)) return;
        arrow.hurtMarked = true;
        event.setCanceled(true);
        var c = new ArtStrike(echo.level, p, echo.art);
        c.cue(c.center(), c.center().add(arrow.getDeltaMovement().normalize().scale(2.5)), Beat.COUNTER);
        echo.level.playSound(null, p.blockPosition(), COISounds.arm(Armament.PETREL.sound("latch")),
                SoundSource.PLAYERS, .62f, 1.2f);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void rescue(LivingDamageEvent.Pre event) {
        var target = event.getEntity();
        if (!(target.level() instanceof ServerLevel world) || !target.isAlive() || event.getNewDamage() <= 0
                || event.getNewDamage() < target.getHealth() || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || !(target instanceof Player || target instanceof TamableAnimal)) return;
        // Check the victim first, then only lanterns within shelter range.
        if (target instanceof Player p && shelter(p, target, event)) return;
        for (var ally : world.getEntitiesOfClass(Player.class, target.getBoundingBox().inflate(5),
                p -> p != target && p.hasData(COIAttachments.ART_ECHO))) {
            if (shelter(ally, target, event)) return;
        }
    }

    private static boolean shelter(Player p, LivingEntity target, LivingDamageEvent.Pre event) {
        var echo = current(p);
        if (echo == null || echo.art != RelicArt.SAFE_HARBOUR) return false;
        var c = new ArtStrike(echo.level, p, echo.art);
        if (!c.friends(c.center(), 5).contains(target)) return false;
        p.removeData(COIAttachments.ART_ECHO);
        event.setNewDamage(Math.max(0, target.getHealth() - 1));
        c.effect(target, MobEffects.REGENERATION, 81, 1);
        c.cue(c.center(), ArtStrike.middle(target), Beat.COUNTER);
        echo.level.playSound(null, target.blockPosition(), COISounds.arm(Armament.HAVEN.sound("latch")),
                SoundSource.PLAYERS, .74f, 1.08f);
        return true;
    }

    static void sleep(Mob mob, Player caster, int ticks) {
        mob.setData(COIAttachments.SLEEP_UNTIL, caster.level().getGameTime() + ticks);
    }

    @SubscribeEvent
    public static void doze(LivingChangeTargetEvent event) {
        var mob = event.getEntity();
        if (event.getNewAboutToBeSetTarget() == null || !mob.hasData(COIAttachments.SLEEP_UNTIL)) return;
        if (mob.level().getGameTime() < mob.getData(COIAttachments.SLEEP_UNTIL)) event.setCanceled(true);
        else mob.removeData(COIAttachments.SLEEP_UNTIL);
    }

    @SubscribeEvent
    public static void wake(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0 && event.getEntity().hasData(COIAttachments.SLEEP_UNTIL))
            event.getEntity().removeData(COIAttachments.SLEEP_UNTIL);
    }
}
