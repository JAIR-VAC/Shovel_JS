package com.kve.client.recipe;

import com.kve.client.gui.history.KveChangeLog;
import com.kve.client.gui.workspace.pending.PendingChange;
import com.kve.client.gui.workspace.pending.PendingChangeManager;
import com.kve.client.gui.workspace.pending.PendingDomain;
import com.kve.common.kubejs.RecipeReplacementExporter;
import com.kve.common.kubejs.RecipeReplacementExporter.Rule;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

/**
 * Queues the new set of replacement/unification rules (see {@link RecipeReplacementExporter}) as ONE
 * pending change of the Recipes domain, with a script diff and the usual Queue/Apply/Discard. Each
 * change carries the FULL rule list; queueing another replaces the previous one not yet applied, so
 * applying/discarding in a different order can't leave an odd intermediate state.
 */
@OnlyIn(Dist.CLIENT)
public final class RecipeReplacementQueue {

    private RecipeReplacementQueue() {}

    public static final String ENTRY_ID = "replacements";

    /** Rules as they would be if the queue were applied (or the saved ones, if nothing is queued). */
    public static List<Rule> effectiveRules() {
        return pendingRules != null ? List.copyOf(pendingRules) : RecipeReplacementExporter.rules();
    }

    private static List<Rule> pendingRules = null;

    public static boolean hasPending() {
        return PendingChangeManager.hasPending(PendingDomain.RECIPES, ENTRY_ID);
    }

    public static void queue(List<Rule> newRules, String summary) {
        for (PendingChange c : PendingChangeManager.entriesForDomain(PendingDomain.RECIPES)) {
            if (ENTRY_ID.equals(c.entryId())) PendingChangeManager.discard(c);
        }
        List<Rule> snapshot = List.copyOf(new ArrayList<>(newRules));
        pendingRules = snapshot;
        List<Rule> before = RecipeReplacementExporter.rules();
        PendingChange change = PendingChange.of(PendingDomain.RECIPES, ENTRY_ID, PendingChange.Action.EDIT, false,
                        () -> {
                            RecipeReplacementExporter.commit(snapshot);
                            if (pendingRules == snapshot) pendingRules = null;
                            KveChangeLog.record(KveChangeLog.Log.RECIPES, PendingChange.Action.EDIT, "replacements: " + summary);
                        },
                        () -> { if (pendingRules == snapshot) pendingRules = null; })
                .withDiff(() -> RecipeReplacementExporter.buildServerScript(before),
                        () -> RecipeReplacementExporter.buildServerScript(snapshot))
                .withFile(RecipeReplacementExporter.serverScript().toString().replace('\\', '/'));
        PendingChangeManager.queue(change);
    }
}
