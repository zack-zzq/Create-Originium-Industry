package com.mealuet.create_originium_industry.core.purest;

import com.mealuet.create_originium_industry.block.CoolingChamberBlockEntity;
import com.mealuet.create_originium_industry.block.ProcessSieveBlockEntity;
import com.mealuet.create_originium_industry.core.oridust.DustProductionHelper;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.Level;

/**
 * Runtime gates for the purest line: basin sieve, active cooler below,
 * and "no active blaze heat" for supercooling. Callers go through
 * {@link com.mealuet.create_originium_industry.mixin.BasinOperatingBlockEntityMixin}.
 */
public final class BasinProcessRequirements {

    private BasinProcessRequirements() {}

    public static boolean matches(BasinBlockEntity basin, Recipe<?> recipe) {
        if (basin == null || recipe == null) {
            return true;
        }
        Level level = basin.getLevel();
        ResourceLocation id = DustProductionHelper.resolveRecipeId(
                level instanceof ServerLevel serverLevel ? serverLevel : null, recipe);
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
