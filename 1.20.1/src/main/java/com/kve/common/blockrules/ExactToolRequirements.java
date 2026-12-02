package com.kve.common.blockrules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * "Requires exact tool", something neither vanilla nor KubeJS expose: their block harvest requirements
 * are TAG-based only, with no way to say "only THIS exact item breaks this block" (a quest-only pickaxe,
 * a named artifact, one specific modded tool out of a family).
 * <p>
 * Pure in-memory data + lookup; {@link ExactToolEnforcer} acts on it. Not persisted via
 * CraftEditorState: it is (re)populated every time the KubeJS scripts that declare it run (server
 * start / {@code /reload} / {@code /kubejs reload}), like a script's event listeners. Call
 * {@link #clearAll()} at the top of the declaring script section before re-registering so stale
 * requirements go away.
 * <p>
 * A block can accept more than one exact item: {@code register}/{@code requiredItemsFor()} work on a
 * {@link Set} of item ids where any one of them counts.
 */
public final class ExactToolRequirements {

    private ExactToolRequirements() {}

    private static final Map<String, Set<String>> REQUIREMENTS = new LinkedHashMap<>();

    /**
     * From now on, {@code blockId} can only be broken (with drops) by a player holding exactly
     * {@code itemId}; any other item, even one that satisfies the block's normal tool tag, counts as the
     * wrong tool (very slow, no drops), like vanilla's wrong-tool behavior. Re-registering the same block
     * replaces its requirement - use {@link #register(String, List)} to accept several items.
     */
    public static void register(String blockId, String itemId) {
        if (itemId == null || itemId.isBlank()) return;
        register(blockId, Collections.singletonList(itemId));
    }

    /**
     * Like {@link #register(String, String)} but accepts several equally valid item ids for {@code blockId};
     * holding any ONE of them is enough. Re-registering the same block replaces the whole set.
     */
    public static void register(String blockId, List<String> itemIds) {
        if (blockId == null || blockId.isBlank() || itemIds == null) return;
        Set<String> ids = new LinkedHashSet<>();
        for (String itemId : itemIds) {
            if (itemId != null && !itemId.isBlank()) ids.add(itemId);
        }
        if (ids.isEmpty()) return;
        REQUIREMENTS.put(blockId, ids);
    }

    public static void unregister(String blockId) {
        REQUIREMENTS.remove(blockId);
    }

    public static void clearAll() {
        REQUIREMENTS.clear();
    }

    /** Empty if this block has no exact-tool requirement (vanilla/tag rules apply). Never null. */
    public static Set<String> requiredItemsFor(String blockId) {
        Set<String> ids = REQUIREMENTS.get(blockId);
        return ids == null ? Collections.emptySet() : ids;
    }

    public static boolean hasRequirement(String blockId) {
        return REQUIREMENTS.containsKey(blockId);
    }

    /** Every blockId with an exact-tool requirement. */
    public static Set<String> all() {
        return Collections.unmodifiableSet(REQUIREMENTS.keySet());
    }

    /** Something printable, e.g. "kve:vault_key" or "kve:vault_key o kve:master_key". */
    public static String describeRequirement(String blockId) {
        return String.join(" o ", new ArrayList<>(requiredItemsFor(blockId)));
    }
}