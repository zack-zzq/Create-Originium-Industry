package com.mealuet.create_originium_industry.core.purest;

import com.mealuet.create_originium_industry.CreateOriginiumIndustry;
import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.block.ProcessSieveBlockEntity;
import com.mealuet.create_originium_industry.core.oridust.DustProductionHelper;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;

/**
 * Runtime gates for the purest line: basin sieve, active cooler below,
 * and "no active blaze heat" for supercooling. Callers go through
 * {@link com.mealuet.create_originium_industry.mixin.BasinOperatingBlockEntityMixin}.
 */
public final class BasinProcessRequirements {

    private BasinProcessRequirements() {}

    public static boolean isRecovery(ResourceLocation id) {
        return id != null && id.getNamespace().equals(CreateOriginiumIndustry.MODID)
                && id.getPath().startsWith("mixing/recovery/");
    }

    public static boolean matches(BasinBlockEntity basin, Recipe<?> recipe) {
        if (basin == null || recipe == null) {
            return true;
        }
        Level level = basin.getLevel();
        ResourceLocation id = DustProductionHelper.resolveRecipeId(
                level instanceof ServerLevel serverLevel ? serverLevel : null, recipe);
        // Condensate is common to several recipes. An empty filter would choose a product
        // according to recipe iteration order. Check the selected item again at completion.
        if (isRecovery(id)) {
            if (level == null || basin.getFilter() == null) return false;
            ItemStack selected = basin.getFilter().getFilter();
            if (selected.isEmpty() || !ItemStack.isSameItemSameComponents(selected,
                    recipe.getResultItem(level.registryAccess()))) return false;
        }
        return matches(level, basin.getBlockPos(), id);
    }

    public static boolean matches(Level level, BlockPos basinPos, ResourceLocation recipeId) {
        BasinProcessSpec spec = BasinProcessIndex.get(recipeId);
        if (!spec.hasRequirements()) {
            return true;
        }
        if (level == null || basinPos == null) {
            return false;
        }
        if (spec.requireSieve() && findActiveSieve(level, basinPos) == null) {
            return false;
        }
        if (spec.requireCoolingChamber()) {
            CoolingChamberBlockEntity chamber = findActiveChamber(level, basinPos);
            if (chamber == null || !chamber.coolingKind().satisfies(spec.cooling())) return false;
        }
        if (spec.rejectHeat() && isActivelyHeated(level, basinPos)) {
            return false;
        }
        return true;
    }

    public static boolean isActivelyHeated(Level level, BlockPos basinPos) {
        BlazeBurnerBlock.HeatLevel heat = BasinBlockEntity.getHeatLevelOf(
                level.getBlockState(basinPos.below()));
        return heat.isAtLeast(BlazeBurnerBlock.HeatLevel.FADING);
    }

    public static ProcessSieveBlockEntity findActiveSieve(Level level, BlockPos basinPos) {
        for (Direction face : Direction.values()) {
            BlockPos pos = basinPos.relative(face);
            if (level.hasChunkAt(pos) && level.getBlockEntity(pos) instanceof ProcessSieveBlockEntity sieve
                    && sieve.mountedOn(basinPos) && sieve.isPurifierActive()) {
                return sieve;
            }
        }
        return null;
    }

    public static CoolingChamberBlockEntity findActiveChamber(Level level, BlockPos basinPos) {
        return level.getBlockEntity(basinPos.below()) instanceof CoolingChamberBlockEntity chamber
                && chamber.isChamberActive() ? chamber : null;
    }
}
