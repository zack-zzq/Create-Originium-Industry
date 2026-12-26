package com.mealuet.create_originium_industry.item;

import com.mealuet.create_originium_industry.index.COIBlocks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.block.Block;

/** An empty cage can be placed or filled by interacting with a snow golem. */
public class EmptyCoolingCageItem extends BlockItem {
    public EmptyCoolingCageItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
                                                  InteractionHand hand) {
        if (!(target instanceof SnowGolem golem) || !golem.isAlive() || golem.isPassenger()
                || golem.isVehicle() || !player.mayBuild()) return InteractionResult.PASS;
        if (!player.level().isClientSide) {
            ItemStack filled = COIBlocks.COOLING_CHAMBER.asStack();
            if (golem.hasCustomName()) filled.set(DataComponents.CUSTOM_NAME, golem.getCustomName());
            golem.playSound(SoundEvents.SNOW_PLACE, 1f, 1f);
            golem.discard();
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, filled));
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }
}
