package com.kve.common.kubejs;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.bus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;

@OnlyIn(Dist.CLIENT)
public class CreativeTabIndex {

    private static final Map<Item, ResourceLocation> ITEM_TO_TAB = new HashMap<>();

    @SubscribeEvent
    public static void onBuildContents(BuildCreativeModeTabContentsEvent event) {
        ResourceLocation tabId = event.getTabKey().location();
        for (ItemStack stack : event.getParentEntries()) {
            ITEM_TO_TAB.putIfAbsent(stack.getItem(), tabId);
        }
    }

    /** @return the id of the real tab containing {@code item}, or {@code null} if it hasn't been seen in any yet. */
    public static ResourceLocation tabIdFor(Item item) {
        return item == null ? null : ITEM_TO_TAB.get(item);
    }

    /** Overload by item id (string), what {@code KubeJSItemAttrExporter} handles; resolves against {@link BuiltInRegistries#ITEM}. */
    public static ResourceLocation tabIdFor(String itemId) {
        ResourceLocation rl = ResourceLocation.tryParse(itemId);
        if (rl == null || !BuiltInRegistries.ITEM.containsKey(rl)) return null;
        return tabIdFor(BuiltInRegistries.ITEM.get(rl));
    }
}
