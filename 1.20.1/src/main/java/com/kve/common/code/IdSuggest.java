package com.kve.common.code;

import java.util.Collection;

/**
 * "Did you mean" suggestion for an id that doesn't exist: the closest known id in the SAME namespace,
 * at most {@link #MAX_DISTANCE} edits away. Pure Java (no Minecraft) to be testable.
 */
public final class IdSuggest {
    private IdSuggest() {}

    public static final int MAX_DISTANCE = 2;

    /** Closest id to {@code id} in {@code known}, or null if none is within {@value #MAX_DISTANCE} edits. */
    public static String nearest(String id, Collection<String> known) {
        if (id == null || known == null) return null;
        int colon = id.indexOf(':');
        String ns = colon < 0 ? "" : id.substring(0, colon + 1);
        String best = null;
        int bestDist = MAX_DISTANCE + 1;
        for (String k : known) {
            if (k.equals(id) || !k.startsWith(ns) || Math.abs(k.length() - id.length()) > MAX_DISTANCE) continue;
            int d = distance(id, k, bestDist - 1);
            if (d < bestDist) { bestDist = d; best = k; }
        }
        return best;
    }

    static int distance(String a, String b, int limit) {
        int[] prev = new int[b.length() + 1];
        int[] cur = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) prev[j] = j;
        for (int i = 1; i <= a.length(); i++) {
            cur[0] = i;
            int rowMin = cur[0];
            for (int j = 1; j <= b.length(); j++) {
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                cur[j] = Math.min(Math.min(cur[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
                rowMin = Math.min(rowMin, cur[j]);
            }
            if (rowMin > limit) return limit + 1;
            int[] t = prev; prev = cur; cur = t;
        }
        return prev[b.length()];
    }
}
