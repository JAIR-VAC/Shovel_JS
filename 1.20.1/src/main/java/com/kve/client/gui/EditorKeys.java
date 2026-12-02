package com.kve.client.gui;

import org.lwjgl.glfw.GLFW;

public final class EditorKeys {

    private EditorKeys() {}

    private static boolean ctrl(int mods) {
        return (mods & GLFW.GLFW_MOD_CONTROL) != 0;
    }

    /** Tab or Shift+Tab WITHOUT Ctrl (Ctrl+Tab belongs to the shell: switch tab). */
    public static boolean isFocusTab(int key, int mods) {
        return key == GLFW.GLFW_KEY_TAB && !ctrl(mods);
    }

    /** Ctrl+S (Save), same shortcut as CraftEditor/TagEditor/Files Editor. */
    public static boolean isSave(int key, int mods) {
        return key == GLFW.GLFW_KEY_S && ctrl(mods);
    }

    /**
     * Return value for the end of {@code keyPressed()}: {@code true} (key consumed) unless Ctrl is held,
     * which is passed on to the shell.
     */
    public static boolean swallow(int mods) {
        return !ctrl(mods);
    }
}
