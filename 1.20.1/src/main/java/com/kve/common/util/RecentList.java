package com.kve.common.util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

/** "Recently used" list (newest first, no duplicates, capped). Pure logic, no disk: the caller decides where to save it. */
public final class RecentList {
    private final int max;
    private final List<String> items = new ArrayList<>();

    public RecentList(int max) { this.max = Math.max(1, max); }

    /** Marks {@code key} as the most recent. */
    public void touch(String key) {
        if (key == null || key.isEmpty()) return;
        items.remove(key);
        items.add(0, key);
        while (items.size() > max) items.remove(items.size() - 1);
    }

    public List<String> items() { return List.copyOf(items); }

    public void setAll(Collection<String> keys) {
        items.clear();
        if (keys != null) for (String k : keys) if (k != null && !k.isEmpty() && !items.contains(k) && items.size() < max) items.add(k);
    }

    /** Position in the list (0 = most recent) or -1. */
    public int rank(String key) { return items.indexOf(key); }

    public <T> List<T> recentFirst(List<T> list, Function<T, String> keyOf) {
        List<T> out = new ArrayList<>(list);
        out.sort(Comparator.comparingInt(t -> {
            int r = rank(keyOf.apply(t));
            return r < 0 ? Integer.MAX_VALUE : r;
        }));
        return out;
    }
}
