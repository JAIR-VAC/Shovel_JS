package com.kve.common.kubejs;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;

public final class KubeJsItemAttrSupport {
    private KubeJsItemAttrSupport() {}

    /** True if KubeJS can edit this item's default attributes. */
    public static boolean supportsAttributeEdits(Item item) {
        return item instanceof SwordItem
                || item instanceof DiggerItem
                || item instanceof ArmorItem
                || item instanceof TridentItem;
    }

    /**
     * By-id version for the exporter (which only has the string). Returns {@code true} ("don't warn") when
     * it can't tell: malformed id, id not in the registry, or registry not populated yet (JUnit without
     * bootstrap). A false warning is worse than no warning.
     */
    public static boolean supportsAttributeEdits(String itemId) {
        if (itemId == null || itemId.isBlank()) return true;
        try {
            ResourceLocation rl = ResourceLocation.tryParse(itemId);
            if (rl == null) return true;
            Item item = BuiltInRegistries.ITEM.getOptional(rl).orElse(null);
            return item == null || supportsAttributeEdits(item);
        } catch (Throwable t) {
            return true;
        }
    }

    public static EquipmentSlot defaultSlot(Item item) {
        if (item instanceof ArmorItem armor) return armor.getType().getSlot();
        return EquipmentSlot.MAINHAND;
    }
}
