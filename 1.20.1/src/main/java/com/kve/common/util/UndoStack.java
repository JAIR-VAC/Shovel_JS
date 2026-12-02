package com.kve.common.util;

import java.util.ArrayDeque;
import java.util.Deque;

/** Snapshot undo/redo: before each change the state is saved with {@link #push}; {@link #undo} returns the previous one and keeps the current one for {@link #redo}. A new change clears the redo list, as in any editor. */
public final class UndoStack<T> {
    private final int limit;
    private final Deque<T> undo = new ArrayDeque<>();
    private final Deque<T> redo = new ArrayDeque<>();

    public UndoStack(int limit) {
        this.limit = Math.max(1, limit);
    }

    /** Saves {@code before} (the state BEFORE the change about to be made). */
    public void push(T before) {
        undo.push(before);
        while (undo.size() > limit) undo.removeLast();
        redo.clear();
    }

    /** Previous state, or null if none; {@code current} is kept for redo. */
    public T undo(T current) {
        if (undo.isEmpty()) return null;
        redo.push(current);
        return undo.pop();
    }

    public T redo(T current) {
        if (redo.isEmpty()) return null;
        undo.push(current);
        return redo.pop();
    }

    public boolean canUndo() { return !undo.isEmpty(); }
    public boolean canRedo() { return !redo.isEmpty(); }

    public void clear() {
        undo.clear();
        redo.clear();
    }
}
