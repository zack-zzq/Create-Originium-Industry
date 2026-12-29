package com.mealuet.create_originium_industry.ponder;

import com.mealuet.create_originium_industry.entity.RuinSentinel;
import com.mealuet.create_originium_industry.index.COIEntityTypes;
import com.mealuet.create_originium_industry.index.COIItems;
import com.mealuet.create_originium_industry.item.Armament;
import com.tterrag.registrate.util.entry.ItemEntry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

/** Which sentries to introduce, in caption order. The live recipe determines the slots. */
public enum ForgePlan {
    SCUTE_FIN(Part.SCUTE, Part.FIN),
    MARROW_FIN(Part.MARROW, Part.FIN),
    SCUTE_MARROW(Part.SCUTE, Part.MARROW),
    SPRING_REED(Part.SPRING, Part.REED),
    WICK_REED(Part.WICK, Part.REED),
    WICK_SPRING(Part.WICK, Part.SPRING);

    public enum Part {
        SCUTE(COIEntityTypes.RIVET_PINCER, COIItems.AEGIR_PRESSURE_SCUTE),
        MARROW(COIEntityTypes.BELL_MEDUSA, COIItems.AEGIR_RESONANT_MARROW),
        FIN(COIEntityTypes.TIDE_SKIMMER, COIItems.AEGIR_TRIM_FIN),
        WICK(COIEntityTypes.FOG_LANTERN, COIItems.IBERIAN_EVERBURNING_WICK),
        SPRING(COIEntityTypes.WINCH_HOUND, COIItems.IBERIAN_WINCH_SPRING),
        REED(COIEntityTypes.BELL_WARDEN, COIItems.IBERIAN_ECHO_REED);

        public final Supplier<? extends EntityType<? extends RuinSentinel>> guard;
        public final ItemEntry<Item> trophy;

        Part(Supplier<? extends EntityType<? extends RuinSentinel>> guard, ItemEntry<Item> trophy) {
            this.guard = guard;
            this.trophy = trophy;
        }
    }

    public final Part first;
    public final Part second;

    ForgePlan(Part first, Part second) {
        this.first = first;
        this.second = second;
    }

    public static ForgePlan of(Armament arm) {
        return switch (arm) {
            case MARLIN, LUCENT, ASTROLABE, LIONFISH -> SCUTE_FIN;
            case THRENODY, PALIMPSEST -> MARROW_FIN;
            case INKFALL -> SCUTE_MARROW;
            case DESTREZA, PETREL, WAYPOINT, DARTFROG -> SPRING_REED;
            case EVENTIDE, SAFFRON, LETHE -> WICK_REED;
            case LODESTAR, UNDERTIDE, HAVEN, FULGUR -> WICK_SPRING;
        };
    }
}
