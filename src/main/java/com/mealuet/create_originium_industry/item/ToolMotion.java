package com.mealuet.create_originium_industry.item;

import net.minecraft.util.Mth;

/** A per-hand spindle. Integrating changing speed keeps the angle continuous on starts and stops. */
public final class ToolMotion {
    public enum Drive {
        DRILL(36, 60), SAW(18, 32), PROBE(0, 0);

        private final float working, overdrive;

        Drive(float working, float overdrive) {
            this.working = working;
            this.overdrive = overdrive;
        }
    }

    private static final int RUN_ON_TICKS = 3;

    private final Drive drive;
    private float angle, velocity, lastVelocity;
    private float load, lastLoad, heat, lastHeat;
    private int runOn, soundCooldown;

    public ToolMotion(Drive drive) {
        this.drive = drive;
    }

    public Drive drive() {
        return drive;
    }

    public void tick(boolean working, boolean hot) {
        angle = angle(1) % 360;
        lastVelocity = velocity;
        lastLoad = load;
        lastHeat = heat;
        if (working) runOn = RUN_ON_TICKS;
        else if (runOn > 0) runOn--;
        boolean spinning = working || runOn > 0;
        if (!spinning) soundCooldown = 0;
        else if (soundCooldown > 0) soundCooldown--;
        float targetSpeed = spinning ? (hot ? drive.overdrive : drive.working) : (hot ? drive.overdrive * .065f : 0);
        velocity = approach(velocity, targetSpeed, spinning ? .42f : drive == Drive.SAW ? .14f : .22f);
        load = approach(load, spinning ? 1 : 0, spinning ? .46f : .3f);
        heat = approach(heat, hot ? 1 : 0, .3f);
    }

    /** The drill's two impacts span one complete turn at the selected working speed. */
    public int cuePeriod(boolean hot) {
        return switch (drive) {
            case DRILL -> Math.round(360 / (hot ? drive.overdrive : drive.working));
            case SAW -> hot ? 6 : 8;
            case PROBE -> 8;
        };
    }

    /** Play the first contact immediately. Brief gaps between blocks keep the same cadence. */
    public boolean workCue(int period) {
        if (runOn != RUN_ON_TICKS || soundCooldown > 0) return false;
        soundCooldown = Math.max(1, period);
        return true;
    }

    private static float approach(float current, float target, float rate) {
        return Math.abs(target - current) < .001f ? target : Mth.lerp(rate, current, target);
    }

    public float angle(float t) {
        return angle + lastVelocity * t + .5f * (velocity - lastVelocity) * t * t;
    }

    public float load(float t) {
        return Mth.lerp(t, lastLoad, load);
    }

    public float heat(float t) {
        return Mth.lerp(t, lastHeat, heat);
    }

    /** Travel in model pixels. Two strikes per revolution, with a short impact and longer retraction. */
    public float stroke(float t) {
        float cam = .5f - .5f * Mth.cos(2 * angle(t) * Mth.DEG_TO_RAD);
        return cam * cam * load(t) * (.85f + .35f * heat(t));
    }
}
