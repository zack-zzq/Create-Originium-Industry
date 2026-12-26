package com.mealuet.create_originium_industry.core.reactor;

import net.minecraft.core.Direction;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Local +Z is the piston stroke. Local +X follows the positive Create shaft axis. */
public record SliderCrank(float travel, float inclination) {
    public static final float RADIUS = 4f / 16;
    public static final float ROD = 18f / 16;

    public static SliderCrank at(float angle) {
        double offset = RADIUS * Math.sin(angle);
        double reach = Math.sqrt(ROD * ROD - offset * offset);
        return new SliderCrank((float) (2 + RADIUS * Math.cos(angle) - reach),
                (float) Math.atan2(offset, reach));
    }

    public static Quaternionf orientation(Direction out, Direction.Axis shaft) {
        var x = Direction.fromAxisAndDirection(shaft, Direction.AxisDirection.POSITIVE).step();
        var z = out.step();
        var y = z.cross(x, new Vector3f());
        return new Quaternionf().setFromNormalized(new Matrix3f(x, y, z));
    }
}
