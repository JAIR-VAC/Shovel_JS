package com.kve.common.itemrules;

import com.kve.common.kubejs.KubeJSItemAttrExporter;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.minecraft.core.registries.BuiltInRegistries;

public class ItemTooltipEnforcer {

    /**
     * NBT mark on the ItemStack built by ItemAttributeScreen's live preview. That stack already carries the
     * DRAFT (lore + attributes + combat summary); applying the SAVED entry on top would duplicate lines and
     * overwrite the draft attributes, so the enforcers skip it.
     */
    public static final String PREVIEW_TAG = "shovel_js_preview";

    public static boolean isPreview(ItemStack stack) {
        return com.kve.common.util.ItemExtraDataCodec.customData(stack).getBoolean(PREVIEW_TAG);
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.isEmpty() || isPreview(stack)) return;

        KubeJSItemAttrExporter.ItemEntry e = ItemIds.entryFor(stack);
        if (e == null) return;

        // Attributes in Replace mode: unsigned, as the item's own stat (see ItemAttrTooltipStyle)
        if (e.enabled && KubeJSItemAttrExporter.hasAttributeEdits(e)) {
            ItemAttrTooltipStyle.apply(event.getToolTip(), KubeJSItemAttrExporter.effectiveAttributeMods(e), e.addModeAttributes);
        }

        if (e.combat != null) event.getToolTip().addAll(ItemCombatTooltip.lines(e.combat));

        if (e.tooltip == null || e.tooltip.isEmpty()) return;

        int insertAt = 1;
        for (String line : e.tooltip) {
            if (line == null || line.isBlank()) continue;
            event.getToolTip().add(insertAt++, Component.literal(line.replace('&', '\u00A7')));
        }
    }
}
