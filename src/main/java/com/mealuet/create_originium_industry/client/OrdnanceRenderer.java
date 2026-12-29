package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.item.RelicArt;
import com.mealuet.create_originium_industry.item.WatchlightCylinder;
import com.mealuet.create_originium_industry.item.animation.OrdnanceStroke;
import com.mealuet.create_originium_industry.item.animation.WatchlightStroke;
import com.mojang.math.Axis;
import net.neoforged.neoforge.client.model.CompositeModel;

import static com.mealuet.create_originium_industry.item.animation.WeaponGrip.ease;

/** The receiver stays at the trigger hand. Each other mesh moves around a pin in ordnance.mjs. */
final class OrdnanceRenderer extends ArmRig {
    private final OrdnanceStroke pose;
    private final WatchlightStroke clock;
    private final int lit, rounds;
    private final float kick, work, wheel, flash;

    private OrdnanceRenderer(HandParts parts, CompositeModel.Baked mesh, OrdnanceStroke stroke) {
        super(parts, mesh, stroke.arm());
        pose = stroke;
        clock = stroke.clock();
        work = pose.action();
        kick = clock.recoil();
        lit = parts.lit(clock.reduced() ? 11 : Math.round(9 + 3 * clock.focus() + 3 * kick));
        flash = clock.reduced() ? 0 : 1 - ease(clock.shot() / 2.4f);
        rounds = clock.load() >= 16 && clock.latch() == 1 ? clock.incoming() : clock.cylinder().remaining();
        wheel = clock.degrees() + 37 * clock.focus() + 115 * clock.open() + 14 * work;
    }

    static void draw(HandParts parts, CompositeModel.Baked model, OrdnanceStroke motion) {
        var r = new OrdnanceRenderer(parts, model, motion);
        r.begin();
        r.draw("light", r.lit);
        r.hinge("trigger", 2.625f, 1.75f, -19 * r.kick, r.light);
        r.magazine();
        switch (motion.arm()) {
            case INKFALL -> r.scope();
            case LIONFISH -> r.quills();
            case DARTFROG -> r.string();
            case FULGUR -> r.comb();
            default -> throw new IllegalArgumentException("No action for " + motion.arm());
        }
        r.pop();
    }

    private void magazine() {
        var offset = pose.travel();
        push();
        move(offset.x, offset.y, offset.z);
        draw("mag", light);
        if (rounds > 0) {
            var cell = pose.cell();
            scaleAt(cell.x, cell.y - 1.0625f, 0, 1, rounds / (float) WatchlightCylinder.CAPACITY, 1);
            draw("charge", lit);
        }
        pop();
    }

    private void muzzle(float x, float y, float size) {
        if (flash < .01) return;
        push();
        scaleAt(x, y, 0, 1 + flash * size, 1 + flash * 1.6f, 1 + flash * 1.6f);
        draw("flash", lit);
        pop();
    }

    private void scope() {
        float cap = 1 - clock.focus();
        hinge("front", 10.75f, 8.6875f, 16 - 137 * cap, light);
        hinge("rear", -4.625f, 8.6875f, -16 + 137 * cap, light);
        hinge("wheel", 3, 6.625f, wheel, light);
        slide("barrel", -.86f * kick, 0, light);
        muzzle(32.375f, 3.375f, 6.8f);
        float crank = ease((clock.shot() - 1) / 3) * (1 - ease((clock.shot() - 6) / 4));
        slide("bolt", -2.75f * Math.max(crank, clock.open()), .36f * crank, light);
        float brace = pose.brace();
        for (int s = -1; s <= 1; s += 2) {
            push();
            rotate(Axis.XP, -s * brace * 19, 15, 1.4375f, s * 1.125f);
            rotate(Axis.ZP, -69 * brace, 15, 1.4375f, s * 1.125f);
            draw(s == 1 ? "port" : "starboard", light);
            pop();
        }
        hinge("charm", -9.5f, -.31f, -17 * work + 9 * kick + 7 * clock.step() + 3 * clock.breath(), light);
    }

    private void quills() {
        hinge("wheel", 10.875f, 4.125f, wheel, light);
        for (int i = 0; i < 3; ++i) {
            float sweep = clock.focus() * -3 + kick * 7;
            float spread = pose.art() == RelicArt.FIN_FAN ? -13 * work : 0;
            hinge("fin" + i, 10.875f, 4.125f, (1 + i) * (sweep + spread * .51f), light);
        }
        slide("barrel", -1.13f * kick, 0, lit);
        muzzle(24.5f, 2, 1.2f);
        // Buckler is strapped to the outside of the support arm while that hand seats the cell.
        var palm = pose.palm();
        float guard = pose.art() == RelicArt.NACRE ? work : 0;
        float belt = clock.tip();
        push();
        move(palm.x - 10 + 1.72f, palm.y + 8, palm.z - pose.side() * (1.56f + 2.43f * belt));
        rotate(Axis.YP, pose.side() * (51 + 34 * guard - 57 * belt), 10, -8, 0);
        rotate(Axis.ZP, -87 + 18 * belt + 6 * kick, 10, -8, 0);
        draw("shield", light);
        draw("shield_eye", lit);
        float fold = 19 * guard - 6 * belt + 3 * clock.focus();
        hinge("shield_top", 16.25f, -8, -fold, light);
        hinge("shield_bottom", 16.25f, -8, fold, light);
        pop();
    }

    private void string() {
        // The bowstring always meets the tips. It travels with the dart, then winds back on the drum.
        float loose = ease(clock.shot() / 1.32f);
        float reset = ease((clock.shot() - 3.25f) / 5.25f);
        float prime = rounds == 0 ? 0 : reset;
        if (clock.load() > 0) prime *= 1 - clock.open() * (1 - clock.insert());
        float run = loose * (1 - prime);
        hinge("wheel", 12.75f, 3.375f, wheel - 110 * run, light);
        for (int s = -1; s <= 1; s += 2) {
            push();
            rotate(Axis.YP, s * 7 * run, 22.625f, 3.4375f, 0);
            draw(s == 1 ? "port" : "starboard", light);
            rotate(Axis.YP, -s * 39 * run, 16.875f, 4.6875f, s * 12);
            draw(s == 1 ? "string1" : "string-1", light);
            pop();
        }
        if (prime <= 0 && loose >= 1) return;
        push();
        move(loose < 1 ? 10 * loose : 0, loose < 1 ? 0 : -1.56f * (1 - prime), 0);
        draw("bolt", light);
        draw("tip", lit);
        pop();
    }

    private void comb() {
        hinge("wheel", 7.875f, 3.0625f, wheel + 128 * work, light);
        slide("wire", 0, .21f * work - .35f * clock.open(), light);
        slide("barrel", -2.36f * kick, 0, light);
        float wave = ease(clock.shot() / 3) * (1 - ease((clock.shot() - 4) / 6));
        slide("bolt", .43f * clock.focus() + 12.31f * wave, 0, light);
        push();
        scaleAt(22.125f, 6.75f, 0, 1, 1 + clock.focus() * .71f + 2.23f * work, 1);
        draw("teeth", lit);
        pop();
        muzzle(32.125f, 2.875f, 5.62f);
    }
}
