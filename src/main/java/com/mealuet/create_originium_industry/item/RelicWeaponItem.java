package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.index.COIAttachments;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/** A mechanical detent selects the charged attack. Only the main hand can operate it. */
public abstract class RelicWeaponItem extends SwordItem {
    public final int windup;
    public final boolean twoHanded;
    private final RelicArt tap;
    private final RelicArt charged;
    private final RelicArt crouched;

    protected RelicWeaponItem(Properties properties, int damage, float speed, int windup, boolean twoHanded,
                              RelicArt tap, RelicArt charged, RelicArt crouched) {
        super(ToolDrive.ALLOY, properties.rarity(Rarity.RARE)
                .attributes(createAttributes(ToolDrive.ALLOY, damage, speed)));
        this.windup = windup;
        this.twoHanded = twoHanded;
        this.tap = tap;
        this.charged = charged;
        this.crouched = crouched;
    }

    public final RelicArt select(int ticks, boolean sneaking) {
        return ticks < windup ? tap : sneaking ? crouched : charged;
    }

    public final boolean owns(RelicArt art) {
        return art == tap || art == charged || art == crouched;
    }

    public abstract SoundEvent drawSound();
    public abstract SoundEvent swingSound();
    protected abstract SoundEvent latchSound();
    protected abstract void strike(ServerLevel level, Player player, RelicArt art);

    static boolean ready(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.isSleeping() && !player.isRemoved();
    }

    public static boolean occupiesBothHands(ItemStack main) {
        return main.getItem() instanceof TidesplitterItem
                || main.getItem() instanceof RelicWeaponItem item && item.twoHanded
                || main.getItem() instanceof OrdnanceItem gun && gun.arm.twoHanded;
    }

    private boolean canCast(Player player, ItemStack stack) {
        return ready(player) && player.getMainHandItem() == stack && stack.is(this)
                && !player.getCooldowns().isOnCooldown(this) && !player.hasData(COIAttachments.RELIC_CAST);
    }

    @Override
    public final int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public final InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
        if (player.isUsingItem() || !canCast(player, stack)) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return player.getUseItem() == stack ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }

    @Override
    public final void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!(level instanceof ServerLevel server) || !(user instanceof Player player) || !canCast(player, stack)) return;
        int elapsed = getUseDuration(stack, user) - remaining + 1;
        if (elapsed == windup)
            server.playSound(null, player.blockPosition(), latchSound(), SoundSource.PLAYERS, .51f, 1);
    }

    @Override
    public final void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (!(level instanceof ServerLevel) || !(user instanceof Player player) || !canCast(player, stack)
                || player.getUseItem() != stack || player.getUsedItemHand() != InteractionHand.MAIN_HAND) return;
        // Never accept charge time from the caller alone. Only the active use on this server counts.
        int held = Math.min(player.getTicksUsingItem(), getUseDuration(stack, player) - remaining);
        if (held < 0) return;
        RelicCast.begin(player, stack, select(held, player.isShiftKeyDown()));
    }

    @Override
    public final boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        return ability != ItemAbilities.SWORD_SWEEP && super.canPerformAction(stack, ability);
    }

    @Override
    public final boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        return !enchantment.is(Enchantments.SWEEPING_EDGE) && super.supportsEnchantment(stack, enchantment);
    }

    @Override
    public final boolean shouldCauseReequipAnimation(ItemStack previous, ItemStack next, boolean changedSlot) {
        return changedSlot || !ItemStack.isSameItem(previous, next);
    }
}
