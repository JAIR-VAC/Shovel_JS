package com.kve.client.gui;

import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link EditorKeys} is the shared keyPressed() tail of the editors. If {@code swallow()} always returned
 * true, the shell shortcuts (Ctrl+Enter, Ctrl+Tab...) would be dead in the edit tabs; if
 * {@code isFocusTab()} accepted Ctrl+Tab, the shell's tab switching would stop working. Pure logic (no
 * Minecraft types).
 */
class EditorKeysTest {

    private static final int CTRL  = GLFW.GLFW_MOD_CONTROL;
    private static final int SHIFT = GLFW.GLFW_MOD_SHIFT;

    @Test
    void plainTabAndShiftTabAreFocusNavigation() {
        assertTrue(EditorKeys.isFocusTab(GLFW.GLFW_KEY_TAB, 0));
        assertTrue(EditorKeys.isFocusTab(GLFW.GLFW_KEY_TAB, SHIFT));
    }

    @Test
    void ctrlTabBelongsToTheShell() {
        assertFalse(EditorKeys.isFocusTab(GLFW.GLFW_KEY_TAB, CTRL));
        assertFalse(EditorKeys.isFocusTab(GLFW.GLFW_KEY_TAB, CTRL | SHIFT));
    }

    @Test
    void otherKeysAreNotFocusTab() {
        assertFalse(EditorKeys.isFocusTab(GLFW.GLFW_KEY_ENTER, 0));
        assertFalse(EditorKeys.isFocusTab(GLFW.GLFW_KEY_S, 0));
    }

    @Test
    void saveNeedsCtrlAndS() {
        assertTrue(EditorKeys.isSave(GLFW.GLFW_KEY_S, CTRL));
        assertTrue(EditorKeys.isSave(GLFW.GLFW_KEY_S, CTRL | SHIFT));
        assertFalse(EditorKeys.isSave(GLFW.GLFW_KEY_S, 0));
        assertFalse(EditorKeys.isSave(GLFW.GLFW_KEY_S, SHIFT));
        assertFalse(EditorKeys.isSave(GLFW.GLFW_KEY_D, CTRL));
    }

    @Test
    void ctrlChordsPassThroughPlainKeysAreSwallowed() {
        assertFalse(EditorKeys.swallow(CTRL));
        assertFalse(EditorKeys.swallow(CTRL | SHIFT));
        assertTrue(EditorKeys.swallow(0));
        assertTrue(EditorKeys.swallow(SHIFT));
    }
}
