package com.kve.common.search;

import com.kve.common.structure.StructureUsageIndex;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Given a raw id (item, block, entity, tag, effect...), finds every KVE entry in every domain (recipes,
 * items, mobs, tags, loot, events) that references it, so renaming/removing something doesn't require
 * checking six editors by hand.
 * <p>
 * Scans the same in-memory {@code ENTRIES} maps each exporter keeps for its own script (e.g.
 * {@link KubeJSExporter#getAddedRecipes()}, {@link TagExporter#getEntries()}): no separate index, no disk
 * I/O. A linear scan is fast enough for hand-authored entries (hundreds at most).
 * <p>
 * Structures are .nbt files on disk, not an in-memory map, and reading them all on every keystroke would
 * lag; {@link #searchStructures()} uses {@link StructureUsageIndex}, an in-memory cache kept up to date
 * as structures are saved/restored (see {@code StructureNbtIO#save}/{@code #restore}).
 */
public final class IdUsageIndex {

    private IdUsageIndex() {}

    public enum Domain { RECIPE, ITEM, BLOCK, MOB, TAG, LOOT, EVENT, TRADE, PACK_RULE, STRUCTURE }

    /**
     * One reference to the searched id.
     *
     * @param domain  which editor owns {@code entryId()}
     * @param entryId() the id to look the owning entry back up with (recipeId/itemId/entityId/tagKey/lootKey/eventId/structureId())
     * @param field   short description of WHERE in that entry the id appears (e.g. "ingredient", "equipment (mainhand)", "action: give item"), shown in {@code IdUsageScreen}'s result list
     */
    public record Hit(Domain domain, String entryId, String field) {}

    /**
     * Case-insensitive substring search across every domain, including structures. A blank query returns no
     * results rather than everything.
     * <p>
     * The per-domain scans live in {@link ProjectReferences} (shared with the pack diagnostics, also covers
     * trades and pack rules). Structures come from {@link StructureUsageIndex}'s cache.
     */
    public static List<Hit> search(String rawId) {
        String needle = normalize(rawId);
        List<Hit> hits = new ArrayList<>();
        if (needle.isEmpty()) return hits;

        for (ProjectReferences.Ref r : ProjectReferences.collect()) {
            if (!matches(r.id(), needle)) continue;
            boolean withId = r.kind() == ProjectReferences.Kind.ATTRIBUTE || r.kind() == ProjectReferences.Kind.EFFECT
                    || r.kind() == ProjectReferences.Kind.RECIPE_TYPE;
            String field = withId ? r.field() + ": " + r.id() : r.field();
            hits.add(new Hit(Domain.valueOf(r.domain().name()), r.entryId(), field));
        }
        searchStructures(needle, hits);
        return hits;
    }

    private static void searchStructures(String needle, List<Hit> hits) {
        for (StructureUsageIndex.Hit h : StructureUsageIndex.search(needle)) {
            hits.add(new Hit(Domain.STRUCTURE, h.structureId(), h.field() + ": " + h.refId()));
        }
    }

    private static String normalize(String s) {
        return s == null ? "" : s.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean matches(String candidate, String needle) {
        return candidate != null && !candidate.isEmpty() && candidate.toLowerCase(Locale.ROOT).contains(needle);
    }
}
