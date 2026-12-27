package com.mealuet.create_originium_industry.item;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;

import java.util.List;

/** A sword with a clutch. Use normal combat attributes so cooldown, crits and armor still apply. */
public final class FlywheelSawItem extends SwordItem {
    private static final ItemAttributeModifiers NORMAL = createAttributes(ToolDrive.ALLOY, 3, -2.4f);
    private static final ItemAttributeModifiers DRIVEN = createAttributes(ToolDrive.ALLOY, 6, -2.4f);

    public FlywheelSawItem(Properties properties) {
        super(ToolDrive.ALLOY, properties);
    }

    @Override
    public ItemAttributeModifiers getDefaultAttributeModifiers(ItemStack stack) {
        return ToolDrive.engaged(stack) ? DRIVEN : NORMAL;
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack previous, ItemStack next, boolean changedSlot) {
        return changedSlot || !ItemStack.isSameItem(previous, next);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ToolDrive.toggle(player, hand);
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        if (attacker.level() instanceof ServerLevel level) ToolImpacts.saw(level, target, attacker, stack);
        if (ToolDrive.engaged(stack)) {
            ToolDrive.run(stack, attacker, 20);
        } else {
            super.postHurtEnemy(stack, target, attacker);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(ToolDrive.status(stack));
    }
}
