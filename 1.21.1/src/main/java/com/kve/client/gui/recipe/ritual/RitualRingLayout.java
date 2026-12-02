package com.kve.client.gui.recipe.ritual;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure geometry helper for the "ritual_ring" editor view: places N "offering" slots evenly around a
 * center point and hit-tests those positions and the center/output slots.
 * <p>
 * No dependency on any mod classes (Minecraft, Forge, RecipeData, etc.); it only knows pixel
 * rectangles, so it can be unit-tested and reused by any screen that wants a ring layout.
 */
public final class RitualRingLayout {
    private RitualRingLayout() {}

    /** Vanilla-ish slot size, matches {@code MachineRecipeEditScreen.SLOT}. */
    public static final int OFFERING_SLOT = 18;
    public static final int CENTER_SLOT = 18;
    /** Pixel distance from the center point to each offering slot's own center. */
    public static final int RING_RADIUS = 40;

    /** Clamps a descriptor's {@code ritualView.maxOfferings} into a sane renderable range. */
    public static int clampMaxOfferings(int requested) {
        return Math.max(1, Math.min(16, requested));
    }

    /**
     * One offering position: top-left (x, y) of its {@value #OFFERING_SLOT}px square, in the same
     * coordinate space as {@code centerX}/{@code centerY}.
     */
    public static final class Offering {
        public final int x, y;
        public Offering(int x, int y) { this.x = x; this.y = y; }
    }

    /**
     * Computes {@code n} offering positions evenly spaced in a circle around (centerX, centerY), first
     * slot straight up, going clockwise. {@code n} is clamped to at least 1 so callers never special-case
     * zero offerings.
     */
    public static List<Offering> computeRingPositions(int centerX, int centerY, int n) {
        int count = Math.max(1, n);
        List<Offering> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double angle = -Math.PI / 2.0 + (2.0 * Math.PI * i) / count;
            int x = (int) Math.round(centerX + RING_RADIUS * Math.cos(angle) - OFFERING_SLOT / 2.0);
            int y = (int) Math.round(centerY + RING_RADIUS * Math.sin(angle) - OFFERING_SLOT / 2.0);
            out.add(new Offering(x, y));
        }
        return out;
    }

    /**
     * FIXED positions declared by the descriptor instead of the uniform circle. Goety, for example, puts
     * ingredient 0 on top, 1 on the right, 2 at the bottom, 3 on the left and only then the diagonals;
     * filling a circle clockwise looks nothing like it. JEI offsets assume 16px slots and can sit 15px
     * apart; they are scaled just enough that two {@value #OFFERING_SLOT}px slots don't overlap.
     */
    public static List<Offering> computeCustomPositions(int centerX, int centerY, List<int[]> offsets) {
        List<Offering> out = new ArrayList<>(offsets.size());
        double scale = customPositionScale(offsets);
        for (int[] o : offsets) {
            int x = (int) Math.round(centerX + o[0] * scale - OFFERING_SLOT / 2.0);
            int y = (int) Math.round(centerY + o[1] * scale - OFFERING_SLOT / 2.0);
            out.add(new Offering(x, y));
        }
        return out;
    }

    static double customPositionScale(List<int[]> offsets) {
        int minGap = Integer.MAX_VALUE;
        for (int i = 0; i < offsets.size(); i++) {
            for (int j = i + 1; j < offsets.size(); j++) {
                int gap = Math.max(Math.abs(offsets.get(i)[0] - offsets.get(j)[0]), Math.abs(offsets.get(i)[1] - offsets.get(j)[1]));
                if (gap > 0) minGap = Math.min(minGap, gap);
            }
        }
        if (minGap == Integer.MAX_VALUE) return 1.0;
        return Math.max(1.0, (OFFERING_SLOT + 2.0) / minGap);
    }

    /**
     * Ring position for offering {@code i} of {@code n} when opening a recipe without saved positions
     * (another mod's recipe): spread evenly, as JEI draws them (Botania, Ars Nouveau...), instead of
     * bunched into the first clockwise positions.
     */
    public static int spreadSlot(int i, int n, int max) {
        if (n <= 0 || max <= 0) return 0;
        if (n >= max) return Math.min(i, max - 1);
        return (int) Math.round((double) i * max / n) % max;
    }

    /** True if (mx, my) is inside a {@code size}x{@code size} square at (x, y). */
    public static boolean hits(double mx, double my, int x, int y, int size) {
        return mx >= x && mx < x + size && my >= y && my < y + size;
    }

    /**
     * Hit-tests (mx, my) against a precomputed set of offering positions. Returns the index of the
     * offering under the cursor, or -1. Callers pass exactly as many positions as they render (existing
     * offerings + the trailing "add" slot, if any); this class doesn't know which index means "add".
     */
    public static int hitTestRing(double mx, double my, List<Offering> positions) {
        for (int i = 0; i < positions.size(); i++) {
            Offering o = positions.get(i);
            if (hits(mx, my, o.x, o.y, OFFERING_SLOT)) return i;
        }
        return -1;
    }

    /** Hit-tests (mx, my) against the center slot at (centerX, centerY) (top-left, {@value #CENTER_SLOT}px square). */
    public static boolean hitTestCenter(double mx, double my, int centerX, int centerY) {
        return hits(mx, my, centerX, centerY, CENTER_SLOT);
    }
}
