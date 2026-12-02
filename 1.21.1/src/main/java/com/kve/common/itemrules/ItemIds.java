package com.kve.common.itemrules;

import com.kve.common.kubejs.KubeJSItemAttrExporter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;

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
            ResourceLocation rl = BuiltInRegistries.ITEM.getKey(i);
            return rl == null ? "" : rl.toString();
        });
        return id.isEmpty() ? null : id;
    }

    /** The item's "natural" slot (armor in its slot, shield in the offhand, the rest in the main hand). In 1.21 vanilla only exposes it as a LivingEntity instance method; this is the same logic without an entity (NeoForge override first, then Equipable). */
    public static net.minecraft.world.entity.EquipmentSlot naturalSlot(ItemStack stack) {
        var forced = stack.getEquipmentSlot();
        if (forced != null) return forced;
        var equipable = net.minecraft.world.item.Equipable.get(stack);
        return equipable != null ? equipable.getEquipmentSlot() : net.minecraft.world.entity.EquipmentSlot.MAINHAND;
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
