package com.kve.common.kubejs;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Odds of a loot table at a glance: for each item, the chance it drops at least once per roll of
 * the table and how many come out on average. Player-only conditions (killed by player, on fire,
 * survives explosion, extra conditions) are assumed met and the row is marked {@code conditional}.
 */
public final class LootOdds {

    private LootOdds() {}

    public record Row(String itemId, double chance, double expected, int min, int max, boolean conditional) {}

    public static List<Row> summarize(List<LootTableExporter.LootPoolData> pools) {
        Map<String, double[]> acc = new LinkedHashMap<>();   // {1 - P(none), expected, min, max, conditional}
        if (pools == null) return List.of();
        for (LootTableExporter.LootPoolData pool : pools) {
            if (pool == null || pool.entries.isEmpty()) continue;
            double poolChance = switch (pool.condition) {
                case RANDOM_CHANCE, RANDOM_CHANCE_WITH_LOOTING -> clamp01(pool.chance);
                default -> 1.0;
            };
            boolean conditional = pool.extraConditions != null && !pool.extraConditions.isEmpty()
                    || switch (pool.condition) {
                        case KILLED_BY_PLAYER, KILLED_BY_PLAYER_OR_PET, ON_FIRE, SURVIVES_EXPLOSION -> true;
                        default -> false;
                    };
            int totalWeight = 0;
            for (LootTableExporter.LootEntryData e : pool.entries) if (valid(e)) totalWeight += e.weight;
            if (totalWeight <= 0) continue;
            int rolls = Math.max(1, pool.rolls);
            for (LootTableExporter.LootEntryData e : pool.entries) {
                if (!valid(e)) continue;
                double pick = e.weight / (double) totalWeight;
                double atLeastOnce = poolChance * (1 - Math.pow(1 - pick, rolls));
                int min = Math.max(0, Math.min(e.minCount, e.maxCount));
                int max = Math.max(e.minCount, e.maxCount);
                double expected = poolChance * rolls * pick * (min + max) / 2.0;
                boolean entryConditional = conditional || (e.conditions != null && !e.conditions.isEmpty());
                double[] a = acc.get(e.itemId);
                if (a == null) {
                    acc.put(e.itemId, new double[]{1 - atLeastOnce, expected, min, max, entryConditional ? 1 : 0});
                } else {
                    a[0] *= 1 - atLeastOnce;
                    a[1] += expected;
                    a[2] = Math.min(a[2], min);
                    a[3] = a[3] + max;
                    if (entryConditional) a[4] = 1;
                }
            }
        }
        List<Row> out = new ArrayList<>();
        for (var en : acc.entrySet()) {
            double[] a = en.getValue();
            out.add(new Row(en.getKey(), 1 - a[0], a[1], (int) a[2], (int) a[3], a[4] > 0));
        }
        out.sort((x, y) -> Double.compare(y.chance(), x.chance()));
        return out;
    }

    /** "100%", "62%", "4.5%", "<0.1%". */
    public static String percent(double p) {
        double v = p * 100;
        if (v >= 99.95) return "100%";
        if (v >= 10) return Math.round(v) + "%";
        if (v >= 0.1) return String.format(java.util.Locale.ROOT, "%.1f%%", v);
        return v <= 0 ? "0%" : "<0.1%";
    }

    private static boolean valid(LootTableExporter.LootEntryData e) {
        return e != null && e.itemId != null && !e.itemId.isBlank() && e.weight > 0;
    }

    private static double clamp01(double v) { return Math.max(0, Math.min(1, v)); }
}
