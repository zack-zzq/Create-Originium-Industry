package com.mealuet.create_originium_industry.item.animation;

import net.minecraft.util.Mth;
import org.joml.Vector3f;

import static com.mealuet.create_originium_industry.item.animation.WeaponGrip.ease;

/** Fold the wrist, extend the point, then roll the guard back over the knuckles. */
public record RapierStroke(float draw, float recovery, float gather, float thrust, float returnRoll,
                           float breath, float step, boolean reduced) {
    public static RapierStroke at(float age, float walk, float amount, float draw, float recovery,
                                  float swing, boolean reduced) {
        float gather = ease(swing / 1.45f) * (1 - ease((swing - 1.45f) / 1.45f));
        float thrust = ease((swing - 1.25f) / 1.8f) * (1 - ease((swing - 4) / 4.5f));
        float roll = ease((swing - 4) / 2) * (1 - ease((swing - 6) / 3.5f));
        return new RapierStroke(draw, recovery, gather, thrust, roll, reduced ? 0 : Mth.sin(age * .092f),
                reduced ? 0 : amount * Mth.sin(walk * .6662f), reduced);
    }

    public float travel() {
        return .93f * thrust - .41f * gather;
    }

    public float spread() {
        return 12 * thrust - 3.5f * gather + 4 * returnRoll;
    }

    public WeaponGrip camera(int side) {
        float lower = 1 - draw;
        float scale = reduced ? .5f : 1;
        float x = 6.25f + (1.05f * gather - 3.15f * thrust + .8f * returnRoll) * scale + 3.4f * lower;
        float y = -4.92f + .13f * breath + .18f * step - 8.4f * lower
                + (-.34f * gather + 2.3f * thrust - .77f * returnRoll) * scale;
        float z = -13.3f + (1.66f * gather - 4.5f * thrust) * scale;
        var hand = new Vector3f(side * x, y, z);
        var angle = WeaponGrip.along(side, -15 + (19 * gather + 8 * thrust + 6 * returnRoll) * scale + 35 * lower,
                32 + .7f * breath - 48 * lower + (12 * gather - 26 * thrust - 12 * returnRoll) * scale,
                54 + 34 * lower + (-23 * gather + 40 * thrust - 16 * returnRoll) * scale);
        return WeaponGrip.single(hand, angle);
    }

    public WeaponGrip body(int side, Vector3f shoulder, float yaw, float pitch) {
        float lower = 1 - draw;
        float follow = .43f + .57f * thrust;
        var look = WeaponGrip.look(yaw * follow, pitch * follow);
        var reach = look.transform(new Vector3f(side * (.18f + .22f * gather - .52f * thrust),
                -.6f + .02f * breath + .08f * step + .75f * thrust - .24f * gather - 1.7f * lower, -1));
        var angle = look.mul(WeaponGrip.along(side, -6 + 22 * gather + 2 * thrust + 16 * lower,
                21 + breath + step * 2 + 22 * gather - 21 * thrust - 15 * returnRoll - 67 * lower,
                -8 + 21 * gather - 61 * thrust + 22 * returnRoll - 37 * lower));
        return WeaponGrip.single(reach.normalize(WeaponGrip.REACH).add(shoulder), angle);
    }
}
