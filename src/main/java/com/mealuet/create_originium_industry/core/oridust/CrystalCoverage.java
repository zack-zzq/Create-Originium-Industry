package com.mealuet.create_originium_industry.core.oridust;

import com.mealuet.create_originium_industry.index.COIAttachments;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/** Only the outward stage is public. Short-lived state on the player, rebuilt from the save on login. */
public record CrystalCoverage(int stage, float from, int changedAt) {
    public static final CrystalCoverage CLEAR = new CrystalCoverage(0, 0, 0);

    public static CrystalCoverage of(Player player) {
        return player.getExistingData(COIAttachments.CRYSTAL_COVERAGE).orElse(CLEAR);
    }

    public float at(int tick, float partialTick) {
        float t = Mth.clamp((tick - changedAt + partialTick) / 48f, 0, 1);
        return Mth.lerp(t * t * (3 - 2 * t), from, stage);
    }

    public static void show(Player player, int stage, boolean animate) {
        int target = Mth.clamp(stage, 0, InfectionStage.BARGAIN.ordinal());
        var previous = of(player);
        if (target == previous.stage && animate) return;
        float current = animate ? previous.at(player.tickCount, 0) : target;
        player.setData(COIAttachments.CRYSTAL_COVERAGE, new CrystalCoverage(target, current, player.tickCount));
    }
}
