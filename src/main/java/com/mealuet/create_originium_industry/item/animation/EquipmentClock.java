package com.mealuet.create_originium_industry.item.animation;

/** Local animation time. Server clock corrections must not rewind or skip visual beats. */
public final class EquipmentClock {
    public static final int TRAIL_TICKS = 12;
    private static final int PULSE_TICKS = 80;
    private long ticks;

    public void tick(boolean paused, boolean running) {
        if (!paused && running) ticks++;
    }

    public void reset() {
        ticks = 0;
    }

    public long now() {
        return ticks;
    }

    public boolean expired(long start) {
        return ticks - start >= TRAIL_TICKS;
    }

    public float age(long start, float partialTick) {
        return ticks - start + partialTick;
    }

    /** Wrap before converting to float to preserve sub-tick precision on long sessions. */
    public float pulse(float partialTick) {
        return (ticks % PULSE_TICKS + partialTick) / PULSE_TICKS;
    }
}
