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
            GLINT, STARFALL, RIPOSTE),

    DESTREZA("iberian_destreza", 10, 4, -2.52f, 14, false, 0xd78d19, 0xffe363,
            GILDED_THORN, GOLDEN_RULE, BRIAR_CROWN),
    LODESTAR("iberian_lodestar", 5, 2, -2.48f, 16, false, 0x9597d4, 0xffefe5,
            QUICK_SILVER, EPHEMERIS, WHITE_BLADE),
    PETREL("iberian_petrel", 8, 3, -2.44f, 12, false, 0x9564c7, 0xf4e4ff,
            PLUME, TAILWIND, LEEWARD),
    UNDERTIDE("iberian_undertide", 7, 5, -3.05f, 17, true, 0x965add, 0xa9e4ff,
            REAP, SECOND_TIDE, BACKFLOW),
    EVENTIDE("iberian_eventide", 10, 1, -2.74f, 16, true, 0x9c45bf, 0xffadeb,
            STASIS, HOURGLASS, NIGHTFALL),
    SAFFRON("iberian_saffron", 8, 1, -2.53f, 16, false, 0xe98849, 0xffefb0,
            INCENSE, BENEDICTION, EMBERS),
    WAYPOINT("iberian_waypoint", 7, 1, -2.4f, 13, false, 0xec3367, 0xffdedc,
            SURVEY, TRIANGULATE, RENDEZVOUS),
    HAVEN("iberian_haven", 11, 2, -2.62f, 14, false, 0x3aaada, 0xffdf82,
            GUIDING_LIGHT, SUNBREAK, SAFE_HARBOUR),
    LETHE("iberian_lethe", 10, 2, -2.67f, 14, false, 0x7379ce, 0xe3deff,
            DRIZZLE, SLOW_RAIN, LULLABY),

    INKFALL("aegir_inkfall", 9, 14, true, 0x8652db, 0xe2caff,
            INK_SHOT, OPENING_SHOT, DEEP_BLIND),
    LIONFISH("aegir_lionfish", 8, 8, true, 0xb579ed, 0xffecbe,
            FIN_BOLT, FIN_FAN, NACRE),
    DARTFROG("iberian_dartfrog", 9, 10, false, 0x2599f1, 0xa0fff2,
            TOXIN, CONTAGION, COBALT_RAIN),
    FULGUR("iberian_fulgur", 9, 12, true, 0x4282ff, 0xffed78,
            STATIC_ARC, GROUNDING, FARADAY);

    public enum Family { ABYSSAL, IBERIAN, ORDNANCE }

    public boolean ranged() { return family() == Family.ORDNANCE; }

    public Family family() {
        return switch (this) {
            case MARLIN, THRENODY, PALIMPSEST, ASTROLABE, LUCENT -> Family.ABYSSAL;
            case DESTREZA, LODESTAR, PETREL, UNDERTIDE, EVENTIDE, SAFFRON, WAYPOINT, HAVEN, LETHE -> Family.IBERIAN;
            case INKFALL, LIONFISH, DARTFROG, FULGUR -> Family.ORDNANCE;
        };
    }

    public int crossPivot() {
        return switch (this) {
            case DESTREZA, WAYPOINT, INKFALL, FULGUR -> 2;
            case LODESTAR, DARTFROG -> 1;
            case PETREL -> -1;
            case UNDERTIDE -> -6;
            default -> 0;
        };
    }

    public final String id;
    public final int pivot;
    final int damage;
    final float speed;
    public final int windup;
    public final boolean twoHanded;
    public final int paint;
    public final int highlight;
    public final RelicArt tap, charged, alternate;

    Armament(String id, int pivot, int windup, boolean both, int paint, int highlight,
             RelicArt tap, RelicArt charged, RelicArt alternate) {
        this(id, pivot, 0, 0, windup, both, paint, highlight, tap, charged, alternate);
    }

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
        if (ranged()) return List.of(sound("draw"), sound("open"), sound("seat"), sound("latch"),
                sound(tap), sound(charged), sound(alternate));
        return List.of(sound("draw"), sound("swing"), sound("latch"), sound(tap), sound(charged), sound(alternate));
    }
}
