package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.DustSubmission;
import com.mealuet.create_originium_industry.entity.WatchlightBolt;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.index.COISounds;
import com.mealuet.create_originium_industry.network.WatchlightCyclePayload;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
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
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/** Use raises the sights. Only an explicit trigger press can fire the selected gun. */
public class WatchlightItem extends Item {
    public static final int FOCUS_TICKS = 6;
    public static final int RELOAD_TICKS = 36;
    public static final int RECOVERY_TICKS = 14;
    private static final DustParticleOptions FLASH = new DustParticleOptions(new Vector3f(1, .81f, .35f), .51f);
    private static final DustParticleOptions SPARK = new DustParticleOptions(new Vector3f(1, .45f, .10f), .32f);

    public WatchlightItem(Properties properties) {
        this(properties, 480);
    }

    protected WatchlightItem(Properties properties, int durability) {
        super(properties.durability(durability));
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

    /** Let the main hand keep its normal controls if it is holding a different tool or weapon. */
    public static @Nullable InteractionHand activeHand(Player player) {
        var main = player.getMainHandItem();
        if (main.getItem() instanceof WatchlightItem) return InteractionHand.MAIN_HAND;
        if (player.getOffhandItem().getItem() instanceof WatchlightItem
                && !(player.getOffhandItem().getItem() instanceof OrdnanceItem)
                && (main.isEmpty() || main.getItem() instanceof InquisitionLanternItem
                || main.is(COIItems.ORIGINIUM_SHARD.get()))) return InteractionHand.OFF_HAND;
        return null;
    }

    static boolean ready(Player player, InteractionHand hand) {
        return player.isAlive() && !player.isSpectator() && !player.isSleeping()
                && activeHand(player) == hand && (!player.isUsingItem()
                || player.getUsedItemHand() == hand && player.getUseItem() == player.getItemInHand(hand));
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!ready(player, hand) || player.isUsingItem()) return InteractionResultHolder.fail(stack);
        player.startUsingItem(hand);
        return player.getUseItem() == stack ? InteractionResultHolder.consume(stack) : InteractionResultHolder.fail(stack);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!level.isClientSide && user instanceof Player player && !WatchlightLoading.active(player)
                && getUseDuration(stack, user) - remaining + 1 == FOCUS_TICKS && !WatchlightCylinder.of(stack).empty()) {
            level.playSound(null, user.blockPosition(), COISounds.WATCHLIGHT_FOCUS.get(), SoundSource.PLAYERS, .36f, 1);
        }
    }

    public static void fire(Player player, InteractionHand hand) {
        if (!(player.level() instanceof ServerLevel world) || !ready(player, hand) || WatchlightLoading.active(player)) return;
        var stack = player.getItemInHand(hand);
        var cylinder = WatchlightCylinder.of(stack);
        if (cylinder.empty() || WatchlightLoading.recovering(player) || player.getCooldowns().isOnCooldown(stack.getItem())) return;

        if (stack.getItem() instanceof OrdnanceItem weapon) {
            weapon.trigger(world, player, stack, cylinder);
            return;
        }

        // A quick trigger press is always legal. Taking aim progressively narrows the cone.
        float aim = player.isUsingItem() ? Math.min(1, player.getTicksUsingItem() / (float) FOCUS_TICKS) : 0;
        var bolt = new WatchlightBolt(world, player);
        bolt.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, 2.35f, 3.25f - 2.8f * aim);
        if (!world.addFreshEntity(bolt)) return;

        var next = cylinder.fire();
        next.store(stack);
        WatchlightCyclePayload.shot(player, hand, next);
        if (!player.isCreative()) {
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            DustSubmission.submit(world, player.blockPosition(), 12, DustReason.TOOL_USE);
        }
        WatchlightLoading.fired(player);
        player.awardStat(Stats.ITEM_USED.get(COIItems.WATCHLIGHT.get()));
        var arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        var side = Vec3.directionFromRotation(0, player.getYRot() + (arm == HumanoidArm.RIGHT ? 90 : -90));
        var muzzle = bolt.position().add(player.getLookAngle().scale(1.32)).add(side.scale(.18 * (1 - aim)));
        world.sendParticles(FLASH, muzzle.x, muzzle.y, muzzle.z, 4, .055, .055, .05, 0);
        world.sendParticles(SPARK, muzzle.x, muzzle.y, muzzle.z, 3, .072, .055, .07, .023);
        world.playSound(null, player.blockPosition(), COISounds.WATCHLIGHT_FIRE.get(), SoundSource.PLAYERS, .96f, 1);
    }
}
