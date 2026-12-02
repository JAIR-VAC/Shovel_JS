package com.kve.client.recipe;

import com.kve.client.gui.history.KveChangeLog;
import com.kve.client.gui.workspace.pending.PendingChange;
import com.kve.client.gui.workspace.pending.PendingChangeManager;
import com.kve.client.gui.workspace.pending.PendingDomain;
import com.kve.common.kubejs.KubeJSExporter;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Queues removing existing recipes (vanilla or modded) through the pending changes queue; shared by
 * {@code RecipeBrowserScreen}, the conflict detector and bulk removal.
 */
@OnlyIn(Dist.CLIENT)
public final class RecipeRemovalQueue {

    private RecipeRemovalQueue() {}

    /**
     * Ids marked inside a batch not yet applied. The batch's pending change is named "bulk:<label>", so
     * hasPending(RECIPES, id) doesn't see them; this lets the Remove tab show them as queued.
     */
    private static final Map<String, String> PENDING_BULK = new HashMap<>();

    /** Whether {@code id} is removed only in the queue (not applied yet). */
    public static boolean isPending(String id) {
        return PENDING_BULK.containsKey(id) || PendingChangeManager.hasPending(PendingDomain.RECIPES, id);
    }

    /** entryId of the pending change that removes {@code id}: its own or its batch's. */
    public static String pendingEntryOf(String id) {
        return PENDING_BULK.getOrDefault(id, id);
    }

    /** Takes a single id out of its batch (the rest of the batch stays queued). */
    public static void forgetFromBulk(String id) {
        PENDING_BULK.remove(id);
    }

    /** One recipe: one pending change. */
    public static void queueOne(String id) {
        KubeJSExporter.stageRemoveVanilla(id);
        PendingChangeManager.queue(PendingChange.of(PendingDomain.RECIPES, id, PendingChange.Action.DELETE, false,
                () -> {
                    KubeJSExporter.commitRemoved();
                    KveChangeLog.record(KveChangeLog.Log.RECIPES, PendingChange.Action.DELETE, id);
                },
                () -> KubeJSExporter.discardStagedRemoveVanilla(id)));
    }

    /**
     * Many recipes as ONE pending change (bulk removal): hundreds of separate queue entries would be
     * impossible to review, and Discard must undo the whole batch at once.
     */
    public static void queueBulk(String label, List<String> ids) {
        List<String> copy = ids.stream().distinct()
                .filter(id -> !KubeJSExporter.getRemovedRecipes().contains(id)).toList();
        if (copy.isEmpty()) return;
        for (String id : copy) KubeJSExporter.stageRemoveVanilla(id);
        for (String id : copy) PENDING_BULK.put(id, "bulk:" + label);
        PendingChangeManager.queue(PendingChange.of(PendingDomain.RECIPES, "bulk:" + label, PendingChange.Action.DELETE, false,
                () -> {
                    copy.forEach(PENDING_BULK::remove);
                    KubeJSExporter.commitRemoved();
                    KveChangeLog.record(KveChangeLog.Log.RECIPES, PendingChange.Action.DELETE, "bulk:" + label + " (" + copy.size() + ")");
                },
                () -> {
                    copy.forEach(PENDING_BULK::remove);
                    for (String id : copy) KubeJSExporter.discardStagedRemoveVanilla(id);
                }));
    }
}
