package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.core.oridust.DustReason;
import com.mealuet.create_originium_industry.core.oridust.DustSubmission;
import com.mealuet.create_originium_industry.index.COIDataComponents;
import com.mealuet.create_originium_industry.index.COIItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;

/** Shared two-position drive. Only the working stroke can wear it or emit exhaust. */
public final class ToolDrive {
    static final Tier ALLOY = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 900, 8.0f, 3.0f, 12,
            () -> Ingredient.of(COIItems.ORIGINIUM_ALLOY_INGOT.get()));

    private ToolDrive() {}

    public static boolean engaged(ItemStack stack) {
        return stack.has(COIDataComponents.OVERDRIVE.get());
    }

    static InteractionResultHolder<ItemStack> toggle(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) return InteractionResultHolder.pass(stack);
        if (player.level() instanceof ServerLevel level) {
            boolean on = !engaged(stack);
            if (on) {
                stack.set(COIDataComponents.OVERDRIVE.get(), Unit.INSTANCE);
            } else {
                stack.remove(COIDataComponents.OVERDRIVE.get());
            }
            player.getCooldowns().addCooldown(stack.getItem(), 10);
            level.playSound(null, player.blockPosition(),
                    on ? SoundEvents.COPPER_BULB_TURN_ON : SoundEvents.COPPER_BULB_TURN_OFF,
                    SoundSource.PLAYERS, 0.55f, on ? 1.2f : 0.85f);
            player.displayClientMessage(status(stack), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, player.level().isClientSide);
    }

    static Component status(ItemStack stack) {
        return engaged(stack)
                ? Component.translatable("item.create_originium_industry.drive.on").withStyle(ChatFormatting.GOLD)
                : Component.translatable("item.create_originium_industry.drive.off").withStyle(ChatFormatting.AQUA);
    }

    /** Pay once, including on the final point of durability. Preserve vanilla enchantment handling. */
    static void run(ItemStack stack, LivingEntity operator, int dust) {
        if (!(operator.level() instanceof ServerLevel level)
                || operator instanceof Player player && (player.isCreative() || player.isSpectator())) return;
        DustSubmission.submit(level, operator.blockPosition(), dust, DustReason.TOOL_USE);
        stack.hurtAndBreak(2, operator, EquipmentSlot.MAINHAND);
    }
}
