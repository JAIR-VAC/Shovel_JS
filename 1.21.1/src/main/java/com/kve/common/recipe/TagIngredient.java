package com.kve.common.recipe;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * "Any item of the tag" ingredient in the recipe editor grid. The grid stores {@link ItemStack}s, so a
 * tag is a stack of one of its items (for drawing) with the NBT mark {@value #NBT_KEY} = tag id. The
 * exporter recognizes it and emits {@code '#forge:ingots/copper'} (KubeJS) or {@code {tag: '...'}}
 * (JSON) instead of the item; save, undo, copy and paste keep it without changing the data model.
 */
public final class TagIngredient {
    private TagIngredient() {}

    public static final String NBT_KEY = "shovel_js_tag";

    /** Stack marked as a tag. {@code representative} is only for drawing (the first member is used if null). */
    public static ItemStack of(String tagId, Item representative) {
        String id = tagId.startsWith("#") ? tagId.substring(1) : tagId;
        Item shown = representative;
        if (shown == null || shown == Items.AIR) {
            List<Item> m = members(id);
            shown = m.isEmpty() ? Items.BARRIER : m.get(0);
        }
        ItemStack s = new ItemStack(shown);
        CompoundTag tag = new CompoundTag();
        tag.putString(NBT_KEY, id);
        com.kve.common.util.ItemExtraDataCodec.setCustomData(s, tag);
        return s;
    }

    public static String tagOf(ItemStack s) {
        if (s == null || s.isEmpty()) return null;
        CompoundTag t = com.kve.common.util.ItemExtraDataCodec.customData(s);
        return t.contains(NBT_KEY) ? t.getString(NBT_KEY) : null;
    }

    public static boolean isTag(ItemStack s) {
        return tagOf(s) != null;
    }

    /** true if the stack's only NBT is the tag mark (no "real" NBT to export). */
    public static boolean onlyMarker(CompoundTag t) {
        return t != null && t.size() == 1 && t.contains(NBT_KEY);
    }

    /** Tag items according to the loaded registry (empty without a world / for a missing tag). */
    public static List<Item> members(String tagId) {
        if (tagId == null) return List.of();
        long now = System.currentTimeMillis();
        CachedMembers c = MEMBERS.get(tagId);
        if (c != null && now - c.at() < MEMBERS_TTL_MS) return c.items();
        ResourceLocation rl = ResourceLocation.tryParse(tagId.startsWith("#") ? tagId.substring(1) : tagId);
        List<Item> items = rl == null ? List.of() : BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, rl))
                .map(set -> set.stream().map(Holder::value).toList())
                .orElse(List.of());
        if (MEMBERS.size() > 512) MEMBERS.clear();
        MEMBERS.put(tagId, new CachedMembers(items, now));
        return items;
    }

    /**
     * Screens ask for a tag's members every frame (rotating the icon, flagging an empty tag, the tooltip).
     * They are cached for a few seconds: a /reload that changes tags shows up quickly without rebuilding the
     * list hundreds of times per second.
     */
    private record CachedMembers(List<Item> items, long at) {}

    private static final long MEMBERS_TTL_MS = 3000L;
    private static final java.util.Map<String, CachedMembers> MEMBERS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Every item tag loaded right now, sorted (the item picker's "Tag" mode). */
    public static List<String> allTags() {
        return BuiltInRegistries.ITEM.getTagNames().map(k -> k.location().toString()).sorted().toList();
    }

    /** Item tags {@code item} belongs to, sorted (to pick one when converting a slot). */
    public static List<String> tagsOf(Item item) {
        return item.builtInRegistryHolder().tags().map(k -> k.location().toString()).sorted().toList();
    }
}
