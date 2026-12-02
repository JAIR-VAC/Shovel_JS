package com.kve.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class MiniItemIcon {
    private MiniItemIcon() {}


    /**
     * Icon of {@code size}px with its inside at (x, y); the border spans from (x-1, y-1) to
     * (x+size+1, y+size+1). A null {@code item} draws an empty frame.
     */
    public static void draw(GuiGraphics g, int x, int y, int size, Item item) {
        g.fill(x - 1, y - 1, x + size + 1, y + size + 1, KveGuiStyle.BORDER_SUBTLE);
        g.fill(x, y, x + size, y + size, KveGuiStyle.BG_FIELD);
        if (item == null) return;
        float scale = size / 16f;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1f);
        SafeItemRender.render(g, item, 0, 0);
        g.pose().popPose();
    }

    /** Item by id; null if empty, invalid or missing. */
    public static Item item(String id) {
        ResourceLocation rl = parse(id);
        if (rl == null) return null;
        return BuiltInRegistries.ITEM.getOptional(rl).filter(it -> it != Items.AIR).orElse(null);
    }

    /** Item of a block by id (blocks without an item, e.g. fire, -> null). */
    public static Item block(String id) {
        ResourceLocation rl = parse(id);
        if (rl == null) return null;
        return BuiltInRegistries.BLOCK.getOptional(rl).map(Block::asItem).filter(it -> it != Items.AIR).orElse(null);
    }

    /** First item of an item tag (with or without '#') as a visual stand-in; null if the tag is empty or missing. */
    public static Item firstOfItemTag(String tagId) {
        ResourceLocation rl = parse(tagId);
        if (rl == null) return null;
        return BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, rl))
                .flatMap(set -> set.stream().findFirst())
                .map(Holder::value)
                .orElse(null);
    }

    /** Item for an id that may be an item tag (trade offers, ingredients). */
    public static Item itemOrTag(String id, boolean isTag) {
        if (isTag || (id != null && id.startsWith("#"))) return firstOfItemTag(id);
        return item(id);
    }

    private static ResourceLocation parse(String id) {
        if (id == null || id.isBlank()) return null;
        return ResourceLocation.tryParse(id.startsWith("#") ? id.substring(1) : id);
    }
}
