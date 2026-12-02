package com.kve.client.recipe;

import com.kve.common.recipe.TagIngredient;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Last items picked in the recipe editor, for the "recent" palette: one click puts them in the grid
 * without reopening the picker. Lives for the game session.
 */
public final class RecentItems {
    private RecentItems() {}

    public static final int MAX = 9;
    private static final List<ItemStack> ITEMS = new ArrayList<>();

    /** Puts it first (without repeating the same item/tag); amount 1. */
    public static synchronized void add(ItemStack s) {
        if (s == null || s.isEmpty()) return;
        ItemStack one = s.copyWithCount(1);
        ITEMS.removeIf(x -> same(x, one));
        ITEMS.add(0, one);
        while (ITEMS.size() > MAX) ITEMS.remove(ITEMS.size() - 1);
    }

    public static synchronized void remove(int index) {
        if (index >= 0 && index < ITEMS.size()) ITEMS.remove(index);
    }

    public static synchronized List<ItemStack> get() {
        return List.copyOf(ITEMS);
    }

    /** Same item and NBT, or the same tag for a tag ingredient. */
    public static boolean same(ItemStack a, ItemStack b) {
        String ta = TagIngredient.tagOf(a), tb = TagIngredient.tagOf(b);
        if (ta != null || tb != null) return ta != null && ta.equals(tb);
        return ItemStack.isSameItemSameComponents(a, b);
    }
}
