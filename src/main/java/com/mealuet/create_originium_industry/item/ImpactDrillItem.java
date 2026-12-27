package com.mealuet.create_originium_industry.item;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** A single-block drill. Overdrive changes speed, never harvest tier or loot. */
public final class ImpactDrillItem extends PickaxeItem {
    public ImpactDrillItem(Properties properties) {
        super(ToolDrive.ALLOY, properties.attributes(createAttributes(ToolDrive.ALLOY, 1, -2.8f)));
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack previous, ItemStack next, boolean changedSlot) {
        return changedSlot || !ItemStack.isSameItem(previous, next);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ToolDrive.toggle(player, hand);
    }

    private static boolean drills(ItemStack stack, BlockState state) {
        return ToolDrive.engaged(stack) && state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                && stack.isCorrectToolForDrops(state);
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        float speed = super.getDestroySpeed(stack, state);
        return drills(stack, state) ? speed * 2 : speed;
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity miner) {
        boolean breakable = state.getDestroySpeed(level, pos) > 0;
        if (level instanceof ServerLevel server && breakable && state.is(BlockTags.MINEABLE_WITH_PICKAXE)
                && stack.isCorrectToolForDrops(state)) {
            ToolImpacts.drill(server, state, pos, stack);
        }
        if (drills(stack, state) && breakable) {
            ToolDrive.run(stack, miner, 10);
            return true;
        }
        return super.mineBlock(stack, level, state, pos, miner);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(ToolDrive.status(stack));
    }
}
