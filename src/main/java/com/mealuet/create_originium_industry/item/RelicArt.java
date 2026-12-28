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
    RIPOSTE(3, 18, 48, 2);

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
