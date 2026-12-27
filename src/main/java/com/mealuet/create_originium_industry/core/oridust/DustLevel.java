package com.mealuet.create_originium_industry.core.oridust;

import com.mealuet.create_originium_industry.config.COIConfig;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Classifies chunk dust levels into human-readable risk tiers.
 * Fallback constants match the original bands; live thresholds come from
 * {@code dust_diffusion.dustLevel*} so packs can retune display without
 * changing exposure math.
 */
public enum DustLevel implements StringRepresentable {
    SAFE(0, 499, "safe", "§a"),
    LOW(500, 1499, "low", "§e"),
    MEDIUM(1500, 3999, "medium", "§6"),
    HIGH(4000, 7999, "high", "§c"),
    CRITICAL(8000, Integer.MAX_VALUE, "critical", "§4");

    private final int minDust;
    private final int maxDust;
    private final String id;
    private final String colorCode;

    DustLevel(int minDust, int maxDust, String id, String colorCode) {
        this.minDust = minDust;
        this.maxDust = maxDust;
        this.id = id;
        this.colorCode = colorCode;
    }

    /**
     * Classifies a raw dust value into a DustLevel tier.
     */
    public static DustLevel fromDust(int dust) {
        if (dust < 0) return SAFE;
        int low = threshold(COIConfig.DUST_LEVEL_LOW, LOW.minDust);
        int medium = threshold(COIConfig.DUST_LEVEL_MEDIUM, MEDIUM.minDust);
        int high = threshold(COIConfig.DUST_LEVEL_HIGH, HIGH.minDust);
        int critical = threshold(COIConfig.DUST_LEVEL_CRITICAL, CRITICAL.minDust);
        if (dust < low) return SAFE;
        if (dust < medium) return LOW;
        if (dust < high) return MEDIUM;
        if (dust < critical) return HIGH;
        return CRITICAL;
    }

    /** The five equal arcs on the scale each span one configured risk band. */
    public static float deflection(int dust) {
        int low = threshold(COIConfig.DUST_LEVEL_LOW, LOW.minDust);
        int medium = Math.max(low, threshold(COIConfig.DUST_LEVEL_MEDIUM, MEDIUM.minDust));
        int high = Math.max(medium, threshold(COIConfig.DUST_LEVEL_HIGH, HIGH.minDust));
        int critical = Math.max(high, threshold(COIConfig.DUST_LEVEL_CRITICAL, CRITICAL.minDust));
        if (dust < low) return band(dust, 0, low, 0);
        if (dust < medium) return band(dust, low, medium, 1);
        if (dust < high) return band(dust, medium, high, 2);
        if (dust < critical) return band(dust, high, critical, 3);
        return band(dust, critical, threshold(COIConfig.MAX_DUST_LEVEL, 10_000), 4);
    }

    private static float band(int value, int start, int end, int index) {
        float fraction = end <= start ? 1 : Mth.clamp((value - start) / (float) (end - start), 0, 1);
        return (index + fraction) / 5;
    }

    private static int threshold(ModConfigSpec.IntValue value, int fallback) {
        return COIConfig.COMMON_SPEC.isLoaded() ? value.get() : fallback;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    public String getId() {
        return id;
    }

    public String getColorCode() {
        return colorCode;
    }

    /**
     * Chat/HUD color. High-contrast client option uses brighter primaries.
     */
    public int getArgb(boolean highContrast) {
        if (highContrast) {
            return switch (this) {
                case SAFE -> 0xFF00FF00;
                case LOW -> 0xFFFFFF00;
                case MEDIUM -> 0xFFFF9900;
                case HIGH -> 0xFFFF3333;
                case CRITICAL -> 0xFFFF00FF;
            };
        }
        return switch (this) {
            case SAFE -> 0xFF55FF55;
            case LOW -> 0xFFFFFF55;
            case MEDIUM -> 0xFFFFAA00;
            case HIGH -> 0xFFFF5555;
            case CRITICAL -> 0xFFAA0000;
        };
    }

    public int getMinDust() {
        return minDust;
    }

    /**
     * Returns the lang key for this dust level's display name.
     * Example: "dust_level.create_originium_industry.safe"
     */
    public String getLangKey() {
        return "dust_level.create_originium_industry." + id;
    }

    /**
     * Unstyled tag for high-contrast / non-color goggle and HUD restyling.
     * The original {@link #getLangKey()} keeps baked-in § codes for defaults.
     */
    public String getPlainLangKey() {
        return getLangKey() + ".plain";
    }

    /**
     * Returns a colored display string like "§aSafe" for chat messages.
     */
    public String getColoredTag(String translatedName) {
        return colorCode + translatedName + "§r";
    }
}
