package com.kve.common.kubejs;

import java.util.Locale;

public final class ItemAttrMath {
    private ItemAttrMath() {}

    public static final double ATTACK_DAMAGE_BASE  = 1.0;
    public static final double ATTACK_SPEED_BASE   = 4.0;
    public static final double MOVEMENT_SPEED_BASE = 0.1;

    public static String fmt(double v) {
        return (v == Math.floor(v)) ? String.valueOf((long) v) : String.format(Locale.ROOT, "%.3f", v);
    }

    /** Raw (real modifier) -> what is painted. NaN passes as NaN. */
    public static double toEffective(double raw, boolean additive, double base) {
        return additive ? raw + base : raw;
    }

    /** What was typed -> raw (real modifier). NaN (empty or non-numeric field) passes as NaN. */
    public static double fromEffective(double effective, boolean additive, double base) {
        if (Double.isNaN(effective)) return Double.NaN;
        return additive ? effective - base : effective;
    }

    /**
     * True if {@code draftRaw} (read from the text field) represents the same value as {@code baselineRaw}
     * (the item's real modifier), i.e. the player did NOT change it. Both NaN count as equal.
     * <p>
     * A value that differs from the baseline only by {@link #fmt}'s rounding (float promoted to double, or
     * more than 3 real decimals) counts as equal: it is exactly what the player saw in the field, not an
     * edit.
     */
    public static boolean sameAsBaseline(double draftRaw, double baselineRaw, boolean additive, double base) {
        boolean dn = Double.isNaN(draftRaw), bn = Double.isNaN(baselineRaw);
        if (dn || bn) return dn && bn;
        if (draftRaw == baselineRaw) return true;
        double shown = toEffective(baselineRaw, additive, base);
        double reparsed;
        try {
            reparsed = Double.parseDouble(fmt(shown).trim());
        } catch (NumberFormatException ex) {
            return false;
        }
        return draftRaw == fromEffective(reparsed, additive, base);
    }
}
