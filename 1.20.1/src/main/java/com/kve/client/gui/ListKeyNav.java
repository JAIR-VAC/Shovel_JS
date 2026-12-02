package com.kve.client.gui;

import org.lwjgl.glfw.GLFW;

public final class ListKeyNav {

    private int cursor = -1;
    private boolean keyboardDriven = false;

    /** Keyboard-selected index in the FILTERED list, or -1 if the cursor is inactive. */
    public int cursor() { return cursor; }

    public boolean active() { return cursor >= 0; }

    /** True if {@code index} is the keyboard-marked row, for the highlight in render(). */
    public boolean isCursor(int index) { return cursor >= 0 && cursor == index; }

    /** True if the tooltip should be drawn next to the marked cell: cursor active AND moved by keyboard (not by a click). */
    public boolean showCursorTooltip() { return cursor >= 0 && keyboardDriven; }

    /** Deactivates the cursor (new query, reloaded list, etc.). */
    public void reset() { cursor = -1; keyboardDriven = false; }

    /** Keeps the cursor inside the current list (or inactive if it ended up outside). */
    public void clamp(int size) {
        if (cursor >= size) cursor = size - 1;
        if (cursor < 0) cursor = -1;
    }

    /** ENTER (main or numpad). */
    public static boolean isConfirm(int key) {
        return key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER;
    }

    /**
     * Moves the cursor and drags the scroll so it stays visible.
     *
     * @param size        size of the filtered list
     * @param cols        grid columns (1 for a vertical list)
     * @param visibleRows rows visible at once
     * @param bar         the screen's scroll bar (may be null)
     * @return true if the key was consumed (the screen must return true)
     */
    public boolean keyPressed(int key, int size, int cols, int visibleRows, ScrollBar bar) {
        if (size <= 0) return false;
        int c = Math.max(1, cols);
        boolean consumed = keyPressedInner(key, size, c, visibleRows, bar);
        if (consumed && cursor >= 0) keyboardDriven = true;
        return consumed;
    }

    private boolean keyPressedInner(int key, int size, int c, int visibleRows, ScrollBar bar) {

        switch (key) {
            case GLFW.GLFW_KEY_DOWN -> { move(cursor < 0 ? firstVisible(bar, c) : cursor + c, size, c, visibleRows, bar); return true; }
            case GLFW.GLFW_KEY_UP -> {
                if (cursor < 0) { move(firstVisible(bar, c), size, c, visibleRows, bar); return true; }
                if (cursor - c < 0) { reset(); return true; }
                move(cursor - c, size, c, visibleRows, bar);
                return true;
            }
            case GLFW.GLFW_KEY_PAGE_DOWN -> { move(cursor < 0 ? firstVisible(bar, c) : cursor + c * Math.max(1, visibleRows), size, c, visibleRows, bar); return true; }
            case GLFW.GLFW_KEY_PAGE_UP -> {
                if (cursor < 0) return false;
                move(cursor - c * Math.max(1, visibleRows), size, c, visibleRows, bar);
                return true;
            }
            case GLFW.GLFW_KEY_RIGHT -> { if (cursor < 0) return false; move(cursor + 1, size, c, visibleRows, bar); return true; }
            case GLFW.GLFW_KEY_LEFT  -> { if (cursor < 0) return false; move(cursor - 1, size, c, visibleRows, bar); return true; }
            case GLFW.GLFW_KEY_HOME  -> { if (cursor < 0) return false; move(0, size, c, visibleRows, bar); return true; }
            case GLFW.GLFW_KEY_END   -> { if (cursor < 0) return false; move(size - 1, size, c, visibleRows, bar); return true; }
            default -> { return false; }
        }
    }

    /** Puts the cursor at {@code index} (e.g. after a click) and keeps it visible. */
    public void setCursor(int index, int size, int cols, int visibleRows, ScrollBar bar) {
        move(index, size, Math.max(1, cols), visibleRows, bar);
        keyboardDriven = false;
    }

    private int firstVisible(ScrollBar bar, int cols) {
        return bar == null ? 0 : bar.getScroll() * cols;
    }

    private void move(int target, int size, int cols, int visibleRows, ScrollBar bar) {
        cursor = Math.max(0, Math.min(size - 1, target));
        if (bar == null || visibleRows <= 0) return;
        int row = cursor / cols;
        int scroll = bar.getScroll();
        if (row < scroll) bar.setScroll(row);
        else if (row >= scroll + visibleRows) bar.setScroll(row - visibleRows + 1);
    }
}
