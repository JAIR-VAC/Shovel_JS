package com.kve.common.itemrules;

import com.kve.common.kubejs.KubeJSItemAttrExporter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Like {@code MobTypeIds}: the tooltip (every frame while looking at an item) and the combat enforcers
 * (every hit) need the item's id to find its rule. Items don't change at runtime, so the id is computed
 * once per item.
 */
public final class ItemIds {
    private ItemIds() {}

    private static final ConcurrentHashMap<Item, String> IDS = new ConcurrentHashMap<>();

    public static String idOf(Item item) {
        String id = IDS.computeIfAbsent(item, i -> {
            ResourceLocation rl = ForgeRegistries.ITEMS.getKey(i);
            return rl == null ? "" : rl.toString();
        });
        return id.isEmpty() ? null : id;
    }

    /** Enabled item editor rule for this stack, or null (returns immediately when there are no rules). */
    public static KubeJSItemAttrExporter.ItemEntry entryFor(ItemStack stack) {
        if (stack == null || stack.isEmpty() || !KubeJSItemAttrExporter.hasAppliedEntries()) return null;
        String id = idOf(stack.getItem());
        if (id == null) return null;
        KubeJSItemAttrExporter.ItemEntry e = KubeJSItemAttrExporter.getAppliedEntry(id);
        return e != null && e.enabled ? e : null;
    }
}
