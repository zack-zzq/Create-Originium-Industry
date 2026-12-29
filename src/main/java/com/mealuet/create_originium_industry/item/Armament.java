package com.mealuet.create_originium_industry.item;

import java.util.EnumMap;
import java.util.List;
import java.util.Locale;

import static com.mealuet.create_originium_industry.item.RelicArt.*;

/**
 * The registry id, pivot (in the baked model's grip coordinates), palette and three
 * detents belong to one assembly. The first six arts predate these mechanisms.
 */
public enum Armament {
    MARLIN("aegir_marlin", 11, 4, -2.86f, 14, true, 0xe44153, 0xfde8d1,
            SILK_HOOK, BREAKWATER, ABYSSAL_EYE),
    THRENODY("aegir_threnody", 9, 2, -2.94f, 17, true, 0x23b8bf, 0xb0ffef,
            HUM, REFRAIN, SWAN_SONG),
    PALIMPSEST("aegir_palimpsest", 10, 2, -2.72f, 13, true, 0x9354eb, 0x34f8ff,
            INK_DAB, KRAKEN, VANISH),
    ASTROLABE("aegir_astrolabe", 11, 3, -2.83f, 12, true, 0x529dfe, 0xdafaff,
            MIST, AIRLOCK, REFRACTION),
    LUCENT("aegir_lucent", 11, 3, -2.35f, 11, false, 0x7385fe, 0xffe28e,
            GLINT, STARFALL, RIPOSTE);

    public final String id;
    public final int pivot;
    final int damage;
    final float speed;
    final int windup;
    public final boolean twoHanded;
    public final int paint;
    public final int highlight;
    public final RelicArt tap, charged, alternate;

    Armament(String id, int pivot, int damage, float speed, int windup, boolean both,
             int paint, int highlight, RelicArt tap, RelicArt charged, RelicArt alternate) {
        this.id = id;
        this.pivot = pivot;
        this.damage = damage;
        this.speed = speed;
        this.windup = windup;
        this.twoHanded = both;
        this.paint = paint;
        this.highlight = highlight;
        this.tap = tap;
        this.charged = charged;
        this.alternate = alternate;
    }

    private static final EnumMap<RelicArt, Armament> BY_ART = new EnumMap<>(RelicArt.class);

    static {
        for (var arm : values()) {
            for (var art : List.of(arm.tap, arm.charged, arm.alternate)) {
                if (BY_ART.put(art, arm) != null) throw new IllegalStateException("Duplicate detent " + art);
            }
        }
    }

    public static Armament of(RelicArt art) {
        return BY_ART.get(art);
    }

    public String sound(String cue) {
        return name().toLowerCase(Locale.ROOT) + "_" + cue;
    }

    public String sound(RelicArt art) {
        return sound(art.name().toLowerCase(Locale.ROOT));
    }

    public List<String> cues() {
        return List.of(sound("draw"), sound("swing"), sound("latch"), sound(tap), sound(charged), sound(alternate));
    }
}
