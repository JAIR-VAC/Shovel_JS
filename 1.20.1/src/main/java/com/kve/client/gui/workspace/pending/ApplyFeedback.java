package com.kve.client.gui.workspace.pending;

import com.kve.common.Lang;

import java.util.ArrayList;
import java.util.List;

public final class ApplyFeedback {

    private ApplyFeedback() {}

    public enum Level { OK, WARN }

    /**
     * @param message     text for the bar/flash and the toast (the same in both)
     * @param reloadSent  /reload was already sent ("Auto reload" setting)
     * @param offerReload /reload is needed and wasn't sent: show the "Run /reload" button
     */
    public record Feedback(String message, Level level, boolean reloadSent, boolean offerReload) {}

    /** Message + auto reload (if applicable). Call once per Apply, on the client thread. */
    public static Feedback handle(PendingChangeManager.ApplyResult r) {
        boolean reloadSent = false;
        if (r.allSucceeded() && r.needsReload() && autoReloadEnabled()) reloadSent = sendReload();
        String msg = message(r, reloadSent);
        Level level = !r.allSucceeded() || r.restartCount() > 0 ? Level.WARN : Level.OK;
        boolean offer = r.allSucceeded() && r.needsReload() && !reloadSent;
        return new Feedback(msg, level, reloadSent, offer);
    }

    /** Only the text (without sending /reload), for screens that apply nothing of their own. */
    public static String message(PendingChangeManager.ApplyResult r) {
        return handle(r).message();
    }

    static String message(PendingChangeManager.ApplyResult r, boolean reloadSent) {
        if (!r.allSucceeded()) {
            return Lang.get("gui.kve.pending.applied_partial", r.appliedCount(), r.failed().size());
        }
        int live = r.liveCount(), reload = r.reloadCount(), restart = r.restartCount();
        if (r.appliedCount() == 0) return Lang.get("gui.kve.pending.applied_none");
        if (reload == 0 && restart == 0) return Lang.get("gui.kve.pending.applied_live", live);
        if (live == 0 && restart == 0) {
            return Lang.get(reloadSent ? "gui.kve.pending.applied_reloaded" : "gui.kve.pending.applied_reload", reload);
        }
        if (live == 0 && reload == 0) return Lang.get("gui.kve.pending.applied_restart", restart, restartDomains(r));
        List<String> parts = new ArrayList<>();
        if (live > 0) parts.add(Lang.get("gui.kve.pending.part_live", live));
        if (reload > 0) parts.add(Lang.get(reloadSent ? "gui.kve.pending.part_reloaded" : "gui.kve.pending.part_reload", reload));
        if (restart > 0) parts.add(Lang.get("gui.kve.pending.part_restart", restart, restartDomains(r)));
        return Lang.get("gui.kve.pending.applied_mixed", r.appliedCount(), String.join(", ", parts));
    }

    private static String restartDomains(PendingChangeManager.ApplyResult r) {
        List<String> names = new ArrayList<>();
        for (PendingDomain d : r.restartDomains()) names.add(Lang.get(d.labelKey));
        return String.join(", ", names);
    }

    /** Hint on Save (queue), consistent with what Apply will say. */
    public static String queuedHint(ApplyMode mode) {
        return Lang.get(switch (mode) {
            case LIVE -> "gui.kve.pending.queued_hint_live";
            case RELOAD -> "gui.kve.pending.queued_hint_reload";
            case RESTART -> "gui.kve.pending.queued_hint_restart";
        });
    }

    private static boolean autoReloadEnabled() {
        return com.kve.client.gui.settings.KveClientSettings.getOrDefault(com.kve.client.gui.settings.KveClientSettings.AUTO_RELOAD, false);
    }

    /** /reload as if the player typed it; false if there is no player (main menu). */
    public static boolean sendReload() {
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player == null) return false;
        try {
            mc.player.connection.sendCommand("reload");
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
