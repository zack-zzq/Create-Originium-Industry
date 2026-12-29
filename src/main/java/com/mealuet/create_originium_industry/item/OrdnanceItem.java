package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.DustSubmission;
import com.mealuet.create_originium_industry.index.COIAttachments;
import com.mealuet.create_originium_industry.index.COISounds;
import com.mealuet.create_originium_industry.network.WatchlightCyclePayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;

/** All four receivers accept the same six-shard cassette. Aim is independent of the trigger. */
public final class OrdnanceItem extends WatchlightItem {
    public final Armament arm;

    public OrdnanceItem(Properties properties, Armament arm) {
        super(properties.rarity(Rarity.RARE), 720);
        if (!arm.ranged()) throw new IllegalArgumentException("No receiver for " + arm);
        this.arm = arm;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!level.isClientSide && user instanceof Player p && !WatchlightLoading.active(p)
                && WatchlightLoading.aimTicks(p) + 1 == arm.windup && !WatchlightCylinder.of(stack).empty()) {
            level.playSound(null, user.blockPosition(), COISounds.arm(arm.sound("latch")), SoundSource.PLAYERS, .38f, 1.18f);
        }
    }

    public RelicArt select(int aimTicks, boolean crouched) {
        return aimTicks < arm.windup ? arm.tap : crouched ? arm.alternate : arm.charged;
    }

    void trigger(ServerLevel level, Player p, ItemStack stack, WatchlightCylinder cylinder) {
        if (p.hasData(COIAttachments.RELIC_CAST) || stack != p.getMainHandItem()) return;
        RelicArt art = select(WatchlightLoading.aimTicks(p), p.isShiftKeyDown());
        var next = cylinder.fire();
        next.store(stack);
        WatchlightLoading.fired(p, art.cooldown);
        WatchlightCyclePayload.shot(p, InteractionHand.MAIN_HAND, next, art);
        OrdnanceArts.strike(new ArtStrike(level, p, art));
        level.playSound(null, p.blockPosition(), COISounds.arm(arm.sound(art)), SoundSource.PLAYERS, .88f, 1);
        p.awardStat(Stats.ITEM_USED.get(this));
        if (!p.isCreative()) {
            stack.hurtAndBreak(art.wear, p, EquipmentSlot.MAINHAND);
            DustSubmission.submit(level, p.blockPosition(), 12, DustReason.TOOL_USE);
        }
    }
}
