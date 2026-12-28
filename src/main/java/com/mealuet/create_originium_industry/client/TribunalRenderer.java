package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.item.Armament;
import com.mealuet.create_originium_industry.item.RelicArt;
import com.mojang.math.Axis;
import net.minecraft.util.Mth;

/** Local axes mirror the pins, runners and clasps in tribunal.mjs. */
final class TribunalRenderer {
    private TribunalRenderer() {}

    static void draw(ArmRenderer r, Armament arm) {
        float load = r.open, recoil = r.hit;
        switch (arm) {
            case DESTREZA -> {
                r.wheel(5.875f, .125f);
                for (int s = -1; s <= 1; s += 2) {
                    for (int i = 0; i < 2; i++) {
                        float k = i == 0 ? .707f : .383f;
                        float d = load * 1.16f - recoil * 1.63f;
                        r.slide((s > 0 ? "right" : "left") + i, s * k * d, (i == 0 ? .707f : .924f) * d, r.light);
                    }
                }
                r.slide("venom", 0, -.125f * r.wave - .72f * load + .82f * recoil, r.glow);
            }
            case LODESTAR -> glove(r);
            case PETREL -> {
                r.wheel(4.5f, -.6875f);
                for (int i = 0; i < 4; ++i)
                    r.hinge("wing" + i, -4.875f, 2.8125f, (i + 1) * (4.5f * load - 6.25f * recoil), r.light);
                float unsheathe = r.stroke.art() == RelicArt.TAILWIND ? r.stroke.motion() : .13f * load;
                r.draw("sword", r.glow);
                r.push();
                // Retract the cane from its tip into the stacked ferrules at the guard.
                r.scaleAt(5.25f, 0, 0, 1 - .94f * unsheathe, 1, 1);
                r.draw("case", r.light);
                r.pop();
                r.pennant(3, -1, 5.25f, -4.5f);
            }
            case UNDERTIDE -> {
                r.wheel(20.875f, 0);
                float hinge = 16 * load - 27 * recoil;
                r.hinge("blade", 20.875f, 0, hinge, r.light);
                r.hinge("coral", 20.875f, 0, hinge + (r.stroke.reduced() ? 0 : 2 * r.wave), r.glow);
                r.pennant(-12, -1, -11, -4);
            }
            case EVENTIDE -> {
                r.wheel(24.625f, 6.625f);
                r.hinge("pointer", 24.625f, 6.625f, -24 + 71 * load - 88 * recoil, r.light);
                r.push();
                r.rotate(Axis.ZP, 180 * load, 24.625f, 0, 0);
                r.draw("sand", r.glow);
                r.slide("grain", 2.875f * r.wave + load - recoil, 0, r.glow);
                r.pop();
            }
            case SAFFRON -> {
                r.push();
                r.rotate(Axis.ZP, 4 * r.wave - 16 * load + 26 * recoil, 6.625f, 0, 0);
                r.draw("lid", r.light);
                float shake = r.stroke.reduced() ? 0 : Mth.sin(r.time * .64f);
                r.hinge("left", 10.125f, -5.5625f, -14 * r.wave - 35 * shake * load, r.light);
                r.hinge("right", 10.125f, 5.5625f, 8 * r.wave + 27 * shake * load + recoil * 19, r.light);
                r.move(.8f * load, 0, 0);
                r.draw("pot", r.light);
                r.draw("coal", r.glow);
                r.hinge("gate", 17, 0, -r.turn, r.light);
                r.pop();
            }
            case WAYPOINT -> {
                r.wheel(1.75f, 0);
                r.push();
                r.move(.75f * load, .35f * r.wave + 1.25f * load - recoil, 0);
                r.rotate(Axis.YP, (.375f * r.turn + 14 * r.wave) * (1 - recoil), 13, 6.625f, 0);
                r.draw("globe", r.light);
                r.draw("focus", r.glow);
                r.rotate(Axis.XP, .85f * r.turn + 9 * r.wave, 13, 6.625f, 0);
                r.move(1.5f * recoil, 0, 0);
                r.draw("satellite", r.light);
                r.draw("beacon", r.glow);
                r.pop();
            }
            case HAVEN, LETHE -> canopy(r, arm == Armament.LETHE);
            default -> throw new IllegalArgumentException(arm.name());
        }
    }

    private static void glove(ArmRenderer r) {
        float blade = r.stroke.art() == RelicArt.WHITE_BLADE ? r.hit : 0;
        r.wheel(.5f, 0);
        r.hinge("thumb", 3, .5f, -29 * blade + 6 * r.open, r.light);
        for (int i = 0; i < 4; ++i) {
            float bend = i * -3 + 12 * r.open - 19 * r.hit + 47 * blade;
            r.hinge("finger" + i, 4, -1.3125f, bend, r.light);
        }
        r.push();
        r.move(1.625f * r.hit, .48f * r.wave + 2 * r.open, 0);
        r.rotate(Axis.ZP, r.turn + r.time * 1.5f, 8.5f, 5.25f, 0);
        r.draw("orbit", r.light);
        r.draw("satellite", r.glow);
        for (int i = 0; i < 4; ++i) {
            r.push();
            float k = 1 + .18f * r.open - .94f * blade;
            r.scaleAt(8.5f, 5.25f, 0, k, k, k);
            r.draw("droplet" + i, r.glow);
            r.pop();
        }
        r.pop();
        if (blade > .01f) {
            r.push();
            r.scaleAt(4, 0, 0, blade, 1, 1);
            r.draw("sword", r.glow);
            r.pop();
        }
    }

    private static void canopy(ArmRenderer r, boolean jelly) {
        float fan = Mth.clamp(.12f * r.open + .88f * r.hit, 0, 1);
        if (r.stroke.art() == RelicArt.GUIDING_LIGHT || r.stroke.art() == RelicArt.DRIZZLE) fan *= .32f;
        if (r.stroke.art() == null) fan *= .22f;
        r.wheel(8, 0);
        r.slide("runner", 7 * fan, 0, r.light);
        if (jelly) {
            r.push();
            r.rotate(Axis.ZP, 6 * r.wave - 14 * fan, 7.5f, -1, 0);
            r.draw("streamer", r.glow);
            r.hinge("fringe", 8, -5.875f, r.wave * 9 - 15 * r.hit, r.light);
            r.pop();
        } else r.hinge("pendant", -5.375f, -2.3125f, -11 * r.wave + 22 * fan, r.glow);

        // A normal section of a folding canopy cannot keep the width of its
        // deployed selvage. Contract it tangentially as the radial rib turns.
        for (int i = 0; i < 8; i++) {
            r.push();
            float azimuth = 45 * i;
            r.rotate(Axis.XP, azimuth + r.turn * .32f + 3 * r.wave, 26, 0, 0);
            float droop = jelly && !r.stroke.reduced() ? 3 * fan * Mth.sin(.24f * r.time + i * .78f) : 0;
            r.rotate(Axis.ZP, jelly ? -56 * fan + droop : 59 * (1 - fan), 26, 0, 0);
            float width = jelly ? 1 + 3.55f * fan : .25f + .75f * fan;
            r.scaleAt(26, 0, 0, 1, 1, width);
            r.rotate(Axis.XP, -azimuth, 26, 0, 0);
            r.draw("panel" + i, r.light);
            r.pop();
        }
    }
}
