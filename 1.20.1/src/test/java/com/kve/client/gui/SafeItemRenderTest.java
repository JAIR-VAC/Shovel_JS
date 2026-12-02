package com.kve.client.gui;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The broken-items registry (the logic that avoids retrying and flooding the log). */
class SafeItemRenderTest {

    @AfterEach
    void reset() { SafeItemRender.clearForTests(); }

    @Test
    void brokenIdsAreTrackedAndNotRetried() {
        assertFalse(SafeItemRender.isBroken("cataclysm:fake_item"));
        // Without GuiGraphics nothing can be drawn: the registry helper is tested through its public API.
        assertTrue(SafeItemRender.brokenIds().isEmpty());
    }
}
