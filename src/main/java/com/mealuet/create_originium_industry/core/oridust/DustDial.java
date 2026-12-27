package com.mealuet.create_originium_industry.core.oridust;

import net.minecraft.util.Mth;

/**
 * Unit travel between the two stops of a mechanical gauge. Solve the critically
 * damped spring once per game tick. Rendering interpolates both position and
 * velocity and never advances the hand, even across multiple passes.
 */
public final class DustDial {
    private static final float RATE = .60f;
    private static final float DECAY = (float) Math.exp(-RATE);
    private float start, end;
    private float startVelocity, endVelocity;

    public DustDial(float initial) {
        start = end = Mth.clamp(initial, 0, 1);
    }

    public void tick(float target) {
        start = end;
        startVelocity = endVelocity;
        target = Mth.clamp(target, 0, 1);
        if (start == target && startVelocity == 0) return;

        float error = start - target;
        float slope = startVelocity + RATE * error;
        end = target + (error + slope) * DECAY;
        endVelocity = (startVelocity - RATE * slope) * DECAY;
        if (Math.abs(end - target) + Math.abs(endVelocity) < .00005f) {
            end = target;
            endVelocity = 0;
        }
    }

    /** Cubic Hermite interpolation also joins the last moving tick to an exact stop. */
    public float sample(float partialTicks) {
        if (partialTicks <= 0) return start;
        if (partialTicks >= 1) return end;
        float t = partialTicks;
        float distance = (end - start) * (3 - 2 * t) * t * t;
        float tangent = ((1 - t) * startVelocity - t * endVelocity) * t * (1 - t);
        return Mth.clamp(start + (distance + tangent), 0, 1);
    }
}
