package com.mealuet.create_originium_industry.block;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.function.Predicate;

/** A one-item intake. The machine owns the accepted ingredient and has no output slot. */
final class MachineInput implements IItemHandler {
    @FunctionalInterface
    interface Offer {
        boolean accept(ItemStack stack, boolean simulate);
    }

    private final Predicate<ItemStack> ingredient;
    private final Offer offer;

    MachineInput(Predicate<ItemStack> ingredient, Offer offer) {
        this.ingredient = ingredient;
        this.offer = offer;
    }

    @Override public int getSlots() { return 1; }
    @Override public int getSlotLimit(int slot) { return 1; }
    @Override public ItemStack getStackInSlot(int slot) { return ItemStack.EMPTY; }
    @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == 0 && !stack.isEmpty() && ingredient.test(stack);
    }

    @Override
    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (!isItemValid(slot, stack) || !offer.accept(stack, simulate)) return stack;
        return stack.getCount() == 1 ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - 1);
    }
}
