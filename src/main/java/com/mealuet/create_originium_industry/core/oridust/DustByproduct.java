package com.mealuet.create_originium_industry.core.oridust;

import com.mealuet.create_originium_industry.index.COIItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Delivers {@code originium_dust} items produced by {@link ByproductBuffer}.
 * Captured pollution stays in the processing loop instead of being voided.
 */
public final class DustByproduct {

    private DustByproduct() {}

    public static void dropItems(Level level, BlockPos pos, int items) {
        deliver(level, pos, items, false);
    }

    /** Pass a full stack at a time to the top face of the receiver. Only the remainder drops. */
    public static void deliver(Level level, BlockPos pos, int items, boolean collectBelow) {
        if (items <= 0 || level == null || level.isClientSide || pos == null) {
            return;
        }
        var below = pos.below();
        var receiver = collectBelow && level.hasChunkAt(below)
                ? level.getCapability(Capabilities.ItemHandler.BLOCK, below, Direction.UP) : null;
        int remaining = items;
        int max = COIItems.ORIGINIUM_DUST.get().getDefaultMaxStackSize();
        while (remaining > 0) {
            int n = Math.min(max, remaining);
            var stack = new ItemStack(COIItems.ORIGINIUM_DUST.get(), n);
            if (receiver != null) stack = ItemHandlerHelper.insertItemStacked(receiver, stack, false);
            if (!stack.isEmpty()) {
                Containers.dropItemStack(level, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, stack);
            }
            remaining -= n;
        }
    }
}
