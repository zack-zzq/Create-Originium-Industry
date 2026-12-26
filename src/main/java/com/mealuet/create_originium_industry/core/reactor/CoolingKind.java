package com.mealuet.create_originium_industry.core.reactor;

import com.mealuet.create_originium_industry.config.COIConfig;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The active stage belongs to the charge, never to the block id. */
public enum CoolingKind implements StringRepresentable {
    IDLE("idle", 0, 0),
    NORMAL("cooling", 7, 6),
    SUPER("supercooling", 15, 11);

    private final String name;
    public final int signal;
    public final int light;

    CoolingKind(String name, int signal, int light) {
        this.name = name;
        this.signal = signal;
        this.light = light;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public static CoolingKind parse(String value) {
        for (CoolingKind kind : values()) {
            if (value.equals(kind.name)) return kind;
        }
        throw new IllegalArgumentException("Unknown cooling level " + value);
    }

    public boolean satisfies(CoolingKind minimum) {
        return ordinal() >= minimum.ordinal();
    }

    public double coolingFactor() {
        return switch (this) {
            case IDLE -> 0.0;
            case NORMAL -> COIConfig.reactorNormalChamberCooling();
            case SUPER -> COIConfig.reactorSuperChamberCooling();
        };
    }

    public record Charge(CoolingKind kind, int ticks) {}

    public static Charge charge(ItemStack stack) {
        if (stack.is(Items.SNOWBALL)) return new Charge(NORMAL, 200);
        if (stack.is(Items.ICE)) return new Charge(NORMAL, 1_200);
        if (stack.is(Items.PACKED_ICE)) return new Charge(NORMAL, 4_800);
        if (stack.is(Items.BLUE_ICE)) return new Charge(SUPER, 6_000);
        return new Charge(IDLE, 0);
    }
}
