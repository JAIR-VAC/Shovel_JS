package com.kve.common.code;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Undo/redo per Files editor tab. Stores full text + cursor snapshots: the edited scripts are small
 * (tens to a few hundred lines), so a snapshot per change is simpler and sturdier than a log of inverse
 * operations.
 * <p>
 * Coalescing: consecutive typed characters on the same line (within {@link #COALESCE_MS}) form ONE undo
 * step, so Ctrl+Z doesn't undo letter by letter.
 */
public final class CodeUndoHistory {

    public record Snapshot(String text, int line, int col) {}

    public static final int MAX = 200;
    public static final long COALESCE_MS = 1000;

    private final Deque<Snapshot> undo = new ArrayDeque<>();
    private final Deque<Snapshot> redo = new ArrayDeque<>();
    private long lastTypingAt = 0;
    private int lastTypingLine = -1;

    /**
     * Records that the text changed from {@code before}. {@code typing} = the change was a typed character
     * (candidate to coalesce); {@code now} in ms.
     */
    public void record(Snapshot before, boolean typing, long now) {
        boolean coalesce = typing && !undo.isEmpty() && before.line() == lastTypingLine
                && now - lastTypingAt <= COALESCE_MS;
        if (!coalesce) {
            undo.push(before);
            while (undo.size() > MAX) undo.removeLast();
        }
        redo.clear();
        if (typing) { lastTypingAt = now; lastTypingLine = before.line(); }
        else { lastTypingAt = 0; lastTypingLine = -1; }
    }

    public boolean canUndo() { return !undo.isEmpty(); }
    public boolean canRedo() { return !redo.isEmpty(); }

    /** Returns the state to restore, keeping {@code current} for redo; null if there is nothing. */
    public Snapshot undo(Snapshot current) {
        if (undo.isEmpty()) return null;
        redo.push(current);
        breakCoalescing();
        return undo.pop();
    }

    public Snapshot redo(Snapshot current) {
        if (redo.isEmpty()) return null;
        undo.push(current);
        breakCoalescing();
        return redo.pop();
    }

    /** Breaks coalescing (e.g. the cursor moved): the next letter opens a new step. */
    public void breakCoalescing() { lastTypingAt = 0; lastTypingLine = -1; }
}
