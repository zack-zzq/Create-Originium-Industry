package com.mealuet.create_originium_industry.client;

import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerLayout;
import com.mealuet.create_originium_industry.compat.recipeviewer.ViewerPage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.ArrayList;
import java.util.List;

import static com.mealuet.create_originium_industry.compat.recipeviewer.ViewerLayout.*;

/** Both viewers render their own interactive stacks on this common background. */
public final class ViewerDrawing {
    private static final int INK = 0xff21313a;
    private static final int PAPER = 0xfff5efe0;
    private static final int BRASS = 0xffffbe63;
    private static final int TEAL = 0xff18645f;

    private ViewerDrawing() {}

    public static void draw(GuiGraphics g, ViewerPage page, ViewerLayout layout) {
        Font font = Minecraft.getInstance().font;
        g.fill(0, 0, WIDTH, HEIGHT, PAPER);
        g.fill(0, 0, WIDTH, HEADER, INK);
        g.fill(4, 3, 6, 12, BRASS);
        g.fill(0, HEADER - 1, WIDTH, HEADER, 0xffb87c43);
        String overflow = layout.hidden() == 0 ? "" : "+" + layout.hidden();
        int right = WIDTH - 5 - font.width(overflow);
        String title = page.title().getString();
        if (font.width(title) > right - 12) title = font.plainSubstrByWidth(title, right - 20) + "…";
        g.drawString(font, title, 10, 3, PAPER, false);
        if (!overflow.isEmpty()) g.drawString(font, overflow, right, 3, BRASS, false);

        g.fill(0, NOTES, WIDTH, HEIGHT, 0xffdce7dd);
        g.fill(0, NOTES, WIDTH, NOTES + 1, 0xff9baea3);
        if (layout.arrowX() >= 0) arrow(g, layout.arrowX());
        for (Slot slot : layout.slots()) {
            if (!slot.visible()) continue;
            int x = slot.x(), y = slot.y();
            g.fill(x - 1, y - 1, x + 17, y + 17, switch (slot.role()) {
                case INPUT -> 0xff958b79;
                case OUTPUT -> TEAL;
                case ATTACHMENT -> 0xff97632e;
            });
            g.fill(x, y, x + 16, y + 16, slot.role() == Role.OUTPUT ? 0xff89aaa2 : 0xffd4c9b3);
            if (y == SINGLE_ROW_Y && slot.stack() instanceof ViewerPage.ItemOutput product && product.chance() < 1) {
                String label = chance(product.chance());
                g.drawString(font, label, x + 8 - font.width(label) / 2, y + 18, TEAL, false);
            }
        }
        drawNotes(g, font, page.notes(), layout.noteX());
    }

    private static void arrow(GuiGraphics g, int center) {
        g.fill(center - 7, 33, center + 4, 35, TEAL);
        for (int i = 0; i < 5; ++i) {
            g.fill(center + 1 + i, 29 + i, center + 2 + i, 39 - i, TEAL);
        }
    }

    private static void drawNotes(GuiGraphics g, Font font, List<Component> notes, int x) {
        List<FormattedCharSequence> lines = new ArrayList<>();
        for (Component note : notes) lines.addAll(font.split(note, WIDTH - 5 - x));
        int y = NOTES + (HEIGHT - NOTES + 2 - Math.min(3, lines.size()) * 10) / 2;
        for (int i = 0; i < Math.min(3, lines.size()); i++) {
            g.drawString(font, lines.get(i), x, y + i * 10, INK, false);
        }
    }

    public static String chance(float chance) {
        if (chance > 0 && chance < 0.01f) return "<1%";
        if (chance > 0.99f && chance < 1) return ">99%";
        return Math.round(100 * chance) + "%";
    }

    public static List<Component> tooltip(ViewerPage page, ViewerLayout layout) {
        List<Component> text = new ArrayList<>();
        text.add(page.title());
        text.addAll(page.notes());
        text.add(Component.literal(page.id().toString()).withStyle(net.minecraft.ChatFormatting.GRAY));
        if (layout.hidden() > 0) {
            text.add(Component.translatable("jei.create_originium_industry.more", layout.hidden()));
        }
        return text;
    }
}
