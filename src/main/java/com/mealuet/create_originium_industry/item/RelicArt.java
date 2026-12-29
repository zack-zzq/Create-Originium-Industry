package com.mealuet.create_originium_industry.item;

/**
 * The server and both player views use the same animation beats. A small tap
 * casts the first art. Holding through the detent primes a second one, with
 * a separate technique available while crouching. All times are game ticks.
 */
public enum RelicArt {
    UNDERTOW(4, 15, 26, 1),
    SOUNDING(7, 21, 52, 3),
    MAELSTROM(6, 23, 64, 3),
    FIRST_LIGHT(3, 12, 20, 1),
    MERIDIAN(6, 19, 48, 2),
    VIGIL(7, 22, 74, 3),

    SILK_HOOK(4, 16, 31, 1),
    BREAKWATER(5, 17, 47, 2),
    ABYSSAL_EYE(7, 24, 88, 4),
    HUM(4, 15, 34, 1),
    REFRAIN(6, 21, 86, 3),
    SWAN_SONG(8, 27, 181, 4),
    INK_DAB(3, 14, 24, 1),
    KRAKEN(6, 22, 95, 3),
    VANISH(5, 21, 123, 3),
    MIST(3, 13, 22, 1),
    AIRLOCK(5, 18, 56, 2),
    REFRACTION(6, 21, 59, 3),
    GLINT(3, 12, 19, 1),
    STARFALL(4, 23, 62, 3),
    RIPOSTE(3, 18, 48, 2),

    GILDED_THORN(4, 14, 25, 1),
    GOLDEN_RULE(6, 19, 57, 3),
    BRIAR_CROWN(4, 22, 76, 3),
    QUICK_SILVER(4, 14, 31, 1),
    EPHEMERIS(6, 23, 82, 3),
    WHITE_BLADE(6, 20, 51, 2),
    PLUME(3, 14, 24, 1),
    TAILWIND(5, 18, 47, 2),
    LEEWARD(5, 24, 78, 3),
    REAP(5, 17, 34, 1),
    SECOND_TIDE(7, 22, 81, 3),
    BACKFLOW(6, 27, 92, 4),
    STASIS(4, 14, 32, 1),
    HOURGLASS(6, 20, 82, 3),
    NIGHTFALL(8, 27, 109, 4),
    INCENSE(4, 15, 45, 1),
    BENEDICTION(6, 24, 125, 3),
    EMBERS(6, 20, 93, 3),
    SURVEY(3, 13, 24, 1),
    TRIANGULATE(6, 22, 85, 3),
    RENDEZVOUS(5, 18, 56, 2),
    GUIDING_LIGHT(4, 15, 37, 1),
    SUNBREAK(6, 24, 119, 3),
    SAFE_HARBOUR(7, 25, 185, 4),
    DRIZZLE(4, 16, 32, 1),
    SLOW_RAIN(6, 23, 121, 3),
    LULLABY(8, 27, 143, 4),

    // Triggers fire immediately. Duration is the mechanical stroke, cooldown the server recovery.
    INK_SHOT(0, 14, 18, 1),
    OPENING_SHOT(0, 17, 25, 2),
    DEEP_BLIND(0, 19, 31, 2),
    FIN_BOLT(0, 9, 11, 1),
    FIN_FAN(0, 13, 19, 2),
    NACRE(0, 18, 43, 2),
    TOXIN(0, 10, 13, 1),
    CONTAGION(0, 13, 22, 2),
    COBALT_RAIN(0, 14, 24, 2),
    STATIC_ARC(0, 12, 16, 1),
    GROUNDING(0, 16, 26, 2),
    FARADAY(0, 18, 37, 3);

    public final int contact;
    public final int duration;
    public final int cooldown;
    public final int wear;

    RelicArt(int contact, int duration, int cooldown, int wear) {
        this.contact = contact;
        this.duration = duration;
        this.cooldown = cooldown;
        this.wear = wear;
    }
}
