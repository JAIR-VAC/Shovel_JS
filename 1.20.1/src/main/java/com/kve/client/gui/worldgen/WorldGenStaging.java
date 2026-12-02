package com.kve.client.gui.worldgen;

import com.kve.client.gui.workspace.pending.PendingChange;
import com.kve.client.gui.workspace.pending.PendingChangeManager;
import com.kve.client.gui.workspace.pending.PendingDomain;
import com.kve.common.worldgen.WorldGenEntry;
import com.kve.common.worldgen.WorldGenExporter;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;

/**
 * Queues NEW world gen rules that don't come from the editor (imported from the library). Same
 * PendingChange as Save in {@link WorldGenEditorScreen}: needs re-entering the world, and Discard
 * removes them again.
 */
@OnlyIn(Dist.CLIENT)
public final class WorldGenStaging {

    private WorldGenStaging() {}

    public static void stageNew(List<WorldGenEntry> rules) {
        for (WorldGenEntry e : rules) {
            WorldGenEntry previous = WorldGenExporter.getEntry(e.key());
            WorldGenExporter.stageEntry(e);
            String key = e.key();
            PendingChangeManager.queue(PendingChange.of(PendingDomain.WORLDGEN, key,
                            previous == null ? PendingChange.Action.CREATE : PendingChange.Action.EDIT, true,
                            () -> WorldGenExporter.commitWorldGen(),
                            () -> WorldGenExporter.discardStagedEntry(key, previous))
                    .withDiff(previous == null ? null : () -> WorldGenExporter.previewWorldGenJson(previous),
                            () -> WorldGenExporter.previewWorldGenJson(e)));
        }
    }
}
