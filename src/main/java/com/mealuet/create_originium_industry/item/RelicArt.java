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
    VIGIL(7, 22, 74, 3);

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
