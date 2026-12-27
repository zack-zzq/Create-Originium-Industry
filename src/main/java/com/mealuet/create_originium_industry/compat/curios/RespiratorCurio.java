package com.mealuet.create_originium_industry.compat.curios;

import com.mealuet.create_originium_industry.index.COIItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosCapability;

/** Only called after checking that Curios is installed. The returned stack is the equipped one. */
public final class RespiratorCurio {
    private RespiratorCurio() {}

    public static ItemStack find(LivingEntity entity) {
        var inventory = entity.getCapability(CuriosCapability.INVENTORY);
        if (inventory == null) return ItemStack.EMPTY;
        var head = inventory.getCurios().get("head");
        if (head == null) return ItemStack.EMPTY;
        for (int i = 0; i < head.getSlots(); i++) {
            // findCurio ignores inactive and cosmetic slots, even with rendering enabled.
            var result = inventory.findCurio("head", i);
            if (result.isPresent() && COIItems.ORIGINIUM_RESPIRATOR.isIn(result.get().stack())) {
                return result.get().stack();
            }
        }
        return ItemStack.EMPTY;
    }
}
