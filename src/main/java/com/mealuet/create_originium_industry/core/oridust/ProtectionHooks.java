package com.mealuet.create_originium_industry.core.oridust;

import com.mealuet.create_originium_industry.compat.curios.RespiratorCurio;
import com.mealuet.create_originium_industry.config.COIConfig;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.index.COITags;
import com.mealuet.create_originium_industry.item.OriginiumProtectionItem;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/**
 * Protection-gear hooks for exposure and infection gain.
 * <p>
 * Reduction applies when the entity wears items tagged
 * {@code create_originium_industry:originium_protection}
 * (respirator in the helmet or Curios head slot, canister on the chest, or other tagged items).
 * Unprotected players always receive full gain.
 */
public final class ProtectionHooks {

    private static final boolean CURIOS = ModList.get().isLoaded("curios");

    private ProtectionHooks() {}

    /** One filter at most, even with a second respirator in a head accessory slot. */
    private static ItemStack respirator(LivingEntity entity) {
        ItemStack helmet = entity.getItemBySlot(EquipmentSlot.HEAD);
        if (COIItems.ORIGINIUM_RESPIRATOR.isIn(helmet)) return helmet;
        return CURIOS ? RespiratorCurio.find(entity) : ItemStack.EMPTY;
    }

    public static boolean wearsRespirator(LivingEntity entity) {
        return entity != null && !respirator(entity).isEmpty();
    }

    private static boolean inSlot(ItemStack stack, EquipmentSlot slot) {
        // Only our own gear declares a required slot. Preserve pack-defined protection tags.
        return !(stack.getItem() instanceof OriginiumProtectionItem gear) || gear.getEquipmentSlot() == slot;
    }

    private static boolean otherProtection(ItemStack stack, EquipmentSlot slot) {
        return isProtectionItem(stack) && !COIItems.ORIGINIUM_RESPIRATOR.isIn(stack) && inSlot(stack, slot);
    }

    public static double incomingExposureFactor(LivingEntity entity) {
        return applyReinforcedBonus(entity, incomingFactor(countProtectionPieces(entity), COIConfig.PROTECTION_EXPOSURE_REDUCTION.get()));
    }

    public static double incomingInfectionFactor(LivingEntity entity) {
        return applyReinforcedBonus(entity, incomingFactor(countProtectionPieces(entity), COIConfig.PROTECTION_INFECTION_REDUCTION.get()));
    }

    /**
     * Alloy sealed canisters (and other {@code originium_reinforced_protection}
     * items) cut a further slice of whatever gain the piece-count formula left.
     */
    public static double applyReinforcedBonus(LivingEntity entity, double factor) {
        if (factor >= 1.0 || !wearsReinforcedProtection(entity)) {
            return factor;
        }
        double bonus = COIConfig.SEALED_PROTECTION_BONUS.get();
        if (bonus <= 0.0) {
            return factor;
        }
        return Math.max(0.0, factor * (1.0 - Math.min(1.0, bonus)));
    }

    /**
     * Formula used by gameplay and GameTests. {@code reduction} is the full-set
     * fraction removed from incoming gain (0.5 → half gain with a full set).
     */
    public static double incomingFactor(int protectionPieces, double reduction) {
        if (!COIConfig.ENABLE_PROTECTION.get() || protectionPieces <= 0 || reduction <= 0.0) {
            return 1.0;
        }
        int fullSet = Math.max(1, COIConfig.PROTECTION_FULL_SET_PIECES.get());
        if (COIConfig.PROTECTION_REQUIRES_FULL_SET.get() && protectionPieces < fullSet) {
            return 1.0;
        }
        double coverage = Math.min(1.0, protectionPieces / (double) fullSet);
        return Math.max(0.0, 1.0 - reduction * coverage);
    }

    public static int countProtectionPieces(LivingEntity entity) {
        if (entity == null) {
            return 0;
        }
        int count = isProtectionItem(respirator(entity)) ? 1 : 0;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (otherProtection(entity.getItemBySlot(slot), slot)) count++;
        }
        return count;
    }

    public static boolean isProtectionItem(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(COITags.Items.ORIGINIUM_PROTECTION);
    }

    public static boolean isReinforcedProtectionItem(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(COITags.Items.REINFORCED_PROTECTION);
    }

    public static boolean wearsReinforcedProtection(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (isReinforcedProtectionItem(stack) && inSlot(stack, slot)) return true;
        }
        return false;
    }

    /**
     * Percent of exposure gain removed (0–100). Same number the dust meter shows.
     */
    public static int exposureReductionPercent(LivingEntity entity) {
        double factor = incomingExposureFactor(entity);
        return Mth.clamp((int) Math.round((1.0 - factor) * 100.0), 0, 100);
    }

    /**
     * Wear tagged gear while standing in dusty air. Broken pieces return
     * {@code originium_dust} so spent filter media re-enters the factory loop.
     */
    public static void wearProtectionInDust(LivingEntity entity) {
        if (entity == null || !COIConfig.ENABLE_PROTECTION.get()) {
            return;
        }
        int loss = COIConfig.PROTECTION_DURABILITY_LOSS.get();
        if (loss <= 0) {
            return;
        }
        if (!(entity.level() instanceof ServerLevel world)) return;
        ItemStack mask = respirator(entity);
        if (isProtectionItem(mask)) {
            // A Curios break must not play the vanilla helmet break event for a different item.
            boolean helmet = mask == entity.getItemBySlot(EquipmentSlot.HEAD);
            mask.hurtAndBreak(loss, world, entity, item -> {
                if (helmet) entity.onEquippedItemBroken(item, EquipmentSlot.HEAD);
                returnDust(entity);
            });
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = entity.getItemBySlot(slot);
            if (!otherProtection(stack, slot)) continue;
            stack.hurtAndBreak(loss, world, entity, item -> {
                entity.onEquippedItemBroken(item, slot);
                returnDust(entity);
            });
        }
    }

    private static void returnDust(LivingEntity entity) {
        if (entity instanceof Player player) player.spawnAtLocation(COIItems.ORIGINIUM_DUST.get());
    }
}
