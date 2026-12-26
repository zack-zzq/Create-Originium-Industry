package com.mealuet.create_originium_industry.compat.recipeviewer;

import java.util.ArrayList;
import java.util.List;

/** Coordinates refer to the 16x16 ingredient, inside the slot's one-pixel border. */
public record ViewerLayout(List<Slot> slots, int arrowX, int noteX, int hidden) {
    public static final int WIDTH = 174;
    public static final int HEIGHT = 90;
    public static final int HEADER = 15;
    public static final int NOTES = 54;
    public static final int SINGLE_ROW_Y = 26;

    public enum Role { INPUT, OUTPUT, ATTACHMENT }

    public record Slot(Role role, ViewerPage.Stack stack, int x, int y) {
        public boolean visible() {
            return x >= 0;
        }
    }

    public static ViewerLayout of(ViewerPage page) {
        List<Slot> slots = new ArrayList<>();
        int arrow = -1;
        if (page.outputs().isEmpty()) {
            addGroup(slots, Role.INPUT, page.inputs(), WIDTH / 2, 9);
        } else {
            // Two rows with eight columns shared by the two sides of the arrow.
            int inputColumns = Math.min(7, (page.inputs().size() + 1) / 2);
            int outputColumns = Math.min(7, (page.outputs().size() + 1) / 2);
            int left = Math.max(inputColumns, Math.min(4, 8 - outputColumns));
            arrow = 15 + 18 * left;
            addGroup(slots, Role.INPUT, page.inputs(), 6 + 9 * left, left);
            addGroup(slots, Role.OUTPUT, page.outputs(), arrow + 9 + 9 * (8 - left), 8 - left);
        }
        int note = 7;
        for (ViewerPage.Stack stack : page.attachments()) {
            slots.add(new Slot(Role.ATTACHMENT, stack, note, 64));
            note += 20;
        }
        int hidden = (int) slots.stream().filter(slot -> !slot.visible()).count();
        return new ViewerLayout(List.copyOf(slots), arrow, note, hidden);
    }

    private static void addGroup(List<Slot> slots, Role role, List<ViewerPage.Stack> stacks, int center, int columns) {
        for (int i = 0; i < stacks.size(); i++) {
            int row = i / columns;
            int width = Math.min(columns, stacks.size() - row * columns);
            int x = center - width * 9 + 1 + (i % columns) * 18;
            int y = stacks.size() <= columns ? SINGLE_ROW_Y : SINGLE_ROW_Y - 9 + row * 18;
            // Large third-party recipes keep every ingredient searchable without drawing over the text.
            slots.add(new Slot(role, stacks.get(i), row < 2 ? x : -1, y));
        }
    }
}
