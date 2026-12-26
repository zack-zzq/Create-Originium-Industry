package com.mealuet.create_originium_industry.core.purest;

import com.mealuet.create_originium_industry.core.reactor.CoolingKind;

/** Extra mixer requirements stored under coi_basin_process, alongside the Create recipe. */
public record BasinProcessSpec(boolean requireSieve, CoolingKind cooling, boolean rejectHeat) {
    public static final BasinProcessSpec NONE = new BasinProcessSpec(false, CoolingKind.IDLE, false);

    public BasinProcessSpec(boolean sieve, boolean chamber, boolean rejectHeat) {
        this(sieve, chamber ? CoolingKind.NORMAL : CoolingKind.IDLE, rejectHeat);
    }

    public boolean requireCoolingChamber() {
        return cooling != CoolingKind.IDLE;
    }

    public boolean hasRequirements() {
        return requireSieve || requireCoolingChamber() || rejectHeat;
    }
}
