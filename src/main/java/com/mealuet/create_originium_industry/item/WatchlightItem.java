package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.DustSubmission;
import com.mealuet.create_originium_industry.entity.WatchlightBolt;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.network.WatchlightCyclePayload;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** An empty cylinder reloads on hold. A loaded one fires on a fully focused release. */
public final class WatchlightItem extends Item {
    public static final int FOCUS_TICKS = 12;
    public static final int RELOAD_TICKS = 36;
    public static final int RECOVERY_TICKS = 14;
    private static final DustParticleOptions FLASH = new DustParticleOptions(new Vector3f(1, .81f, .35f), .51f);

    public WatchlightItem(Properties properties) {
        super(properties.durability(480));
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repair) {
        return repair.is(COIItems.ORIGINIUM_ALLOY_INGOT.get());
    }

    @Override
    public int getEnchantmentValue() {
        return 12;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack previous, ItemStack next, boolean changedSlot) {
        return changedSlot || !ItemStack.isSameItem(previous, next);
    }

    @Override
    public boolean canContinueUsing(ItemStack oldStack, ItemStack newStack) {
        // A second gun of the same item type can have a different cylinder and use duration.
        return oldStack == newStack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return WatchlightCylinder.of(stack).empty() ? RELOAD_TICKS : 72000;
    }

    /** The off hand feeds the breech first. Never load more than the remaining durability. */
    private static int load(Player player, ItemStack gun, boolean consume) {
        if (player.isCreative()) return WatchlightCylinder.CAPACITY;
        int limit = Math.min(WatchlightCylinder.CAPACITY, gun.getMaxDamage() - gun.getDamageValue());
        var slots = player.getInventory().items;
        int count = 0;
        for (int i = -1; i < slots.size() && count < limit; i++) {
            var stack = i == -1 ? player.getOffhandItem() : slots.get(i);
            if (!stack.is(COIItems.ORIGINIUM_SHARD.get())) continue;
            int take = Math.min(stack.getCount(), limit - count);
            if (consume) stack.shrink(take);
            count += take;
        }
        return count;
    }

    public static int available(Player player, ItemStack gun) {
        return load(player, gun, false);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator() || player.getCooldowns().isOnCooldown(this) || player.isUsingItem())
            return InteractionResultHolder.fail(stack);
        boolean reload = WatchlightCylinder.of(stack).empty();
        int rounds = reload ? available(player, stack) : 0;
        if (reload && rounds == 0) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        if (player.getUseItem() != stack) return InteractionResultHolder.fail(stack);
        if (reload && !level.isClientSide) {
            WatchlightCyclePayload.send(player, false, new WatchlightCylinder(rounds, 0));
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (level.isClientSide) return;
        int tick = getUseDuration(stack, user) - remaining + 1;
        var cylinder = WatchlightCylinder.of(stack);
        if (cylinder.empty()) {
            switch (tick) {
                case 5 -> click(user, SoundEvents.IRON_TRAPDOOR_OPEN, .34f, 1.54f);
                case 12 -> {
                    if (cylinder.spent() > 0) click(user, SoundEvents.CHAIN_BREAK, .4f, 1.89f);
                }
                case 23 -> click(user, SoundEvents.CROSSBOW_LOADING_MIDDLE.value(), .55f, 1.38f);
                case 31 -> click(user, SoundEvents.IRON_TRAPDOOR_CLOSE, .4f, 1.61f);
            }
        } else if (tick == FOCUS_TICKS) {
            click(user, SoundEvents.AMETHYST_BLOCK_CHIME, .41f, 1.65f);
        }
    }

    private static void click(LivingEntity user, SoundEvent sound, float volume, float pitch) {
        user.level().playSound(null, user.blockPosition(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        // Recheck the actual pockets only at the latch. Switching hands, dropping the
        // ammunition or releasing early cannot spend or conjure a shard.
        if (level instanceof ServerLevel && user instanceof Player player && player.isAlive() && !player.isSpectator()
                && player.getUseItem() == stack && player.getUseItemRemainingTicks() <= 0
                && player.getItemInHand(player.getUsedItemHand()) == stack && WatchlightCylinder.of(stack).empty()) {
            int rounds = load(player, stack, true);
            if (rounds > 0) {
                new WatchlightCylinder(rounds, 0).store(stack);
                player.getCooldowns().addCooldown(this, 3);
            }
        }
        return stack;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (!(level instanceof ServerLevel world) || !(user instanceof Player player) || !player.isAlive()
                || player.isSpectator() || player.getCooldowns().isOnCooldown(this)
                || player.getUseItem() != stack || getUseDuration(stack, user) - remaining < FOCUS_TICKS
                || player.getItemInHand(player.getUsedItemHand()) != stack) return;
        var cylinder = WatchlightCylinder.of(stack);
        if (cylinder.empty()) return;

        var bolt = new WatchlightBolt(world, player);
        bolt.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 2.35f, .45f);
        if (!world.addFreshEntity(bolt)) return;

        var next = cylinder.fire();
        next.store(stack);
        WatchlightCyclePayload.send(player, true, next);
        if (!player.isCreative()) {
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
            DustSubmission.submit(world, player.blockPosition(), 12, DustReason.TOOL_USE);
        }
        player.getCooldowns().addCooldown(this, RECOVERY_TICKS);
        player.awardStat(Stats.ITEM_USED.get(this));
        var arm = player.getUsedItemHand() == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        var side = Vec3.directionFromRotation(0, player.getYRot() + (arm == HumanoidArm.RIGHT ? 90 : -90));
        var muzzle = bolt.position().add(player.getLookAngle().scale(1.32)).add(side.scale(.18));
        world.sendParticles(FLASH, muzzle.x, muzzle.y, muzzle.z, 4, .055, .055, .05, 0);
        world.sendParticles(ParticleTypes.WAX_ON, muzzle.x, muzzle.y, muzzle.z, 3, .055, .06, .05, .04);
        world.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, .8f, .86f);
        world.playSound(null, player.blockPosition(), SoundEvents.COPPER_DOOR_CLOSE, SoundSource.PLAYERS, .48f, 1.6f);
    }
}
