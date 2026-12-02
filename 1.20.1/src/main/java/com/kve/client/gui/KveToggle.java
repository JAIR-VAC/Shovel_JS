package com.kve.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.function.Consumer;

/**
 * On/off switch with its label, for settings and flags that today are buttons with "Name: YES/NO".
 * The state shows at a glance (track filled in the success color) and the label never changes.
 * <pre>
 *   addRenderableWidget(KveToggle.of(x, y, Lang.get("gui.kve.item.fire_resistant"), draft.fireRes, v -&gt; draft.fireRes = v));
 * </pre>
 */
public class KveToggle extends Button {

    public static final int TRACK_W = 16;
    public static final int TRACK_H = 9;
    public static final int GAP = 5;

    private boolean on;
    private final Consumer<Boolean> onChange;

    public KveToggle(int x, int y, int w, Component label, boolean on, Consumer<Boolean> onChange) {
        super(x, y, w, KveGuiStyle.BTN_H, label, b -> {}, DEFAULT_NARRATION);
        this.on = on;
        this.onChange = onChange;
    }

    /** Toggle as wide as its label needs. */
    public static KveToggle of(int x, int y, String label, boolean on, Consumer<Boolean> onChange) {
        return new KveToggle(x, y, widthFor(label), Component.literal(label), on, onChange);
    }

    /** Label keys shared with "Name: value" buttons end in ':'; a toggle shows the bare name. */
    public static String labelOf(String text) {
        String t = text == null ? "" : text.trim();
        while (t.endsWith(":")) t = t.substring(0, t.length() - 1).trim();
        return t;
    }

    public static int widthFor(String label) {
        return TRACK_W + GAP + KveGuiStyle.textWidth(label) + 4;
    }

    public boolean isOn() { return on; }

    /** Changes the state without calling the listener (to sync from the model). */
    public KveToggle setOn(boolean on) {
        this.on = on;
        return this;
    }

    @Override
    public void onPress() {
        on = !on;
        if (onChange != null) onChange.accept(on);
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return Component.empty().append(getMessage()).append(": ")
                .append(Component.translatable(on ? "options.on" : "options.off"));
    }

    @Override
    public void renderWidget(GuiGraphics g, int mx, int my, float partialTick) {
        boolean hov = isHoveredOrFocused() && active;
        int x = getX(), y = getY(), h = getHeight();
        if (hov) g.fill(x, y, x + getWidth(), y + h, KveGuiStyle.overlay(0x14));

        int tx = x + 1, ty = y + (h - TRACK_H) / 2;
        int track = !active ? KveGuiStyle.BG_FIELD
                : on ? KveGuiStyle.mix(KveGuiStyle.BG_FIELD, KveGuiStyle.TEXT_OK, 0.55f) : KveGuiStyle.BG_FIELD;
        int border = !active ? KveGuiStyle.BORDER_FIELD
                : hov ? KveGuiStyle.ACCENT_GOLD : on ? KveGuiStyle.TEXT_OK : KveGuiStyle.BORDER_SUBTLE;
        g.fill(tx + 1, ty, tx + TRACK_W - 1, ty + TRACK_H, track);
        g.fill(tx + 1, ty, tx + TRACK_W - 1, ty + 1, border);
        g.fill(tx + 1, ty + TRACK_H - 1, tx + TRACK_W - 1, ty + TRACK_H, border);
        g.fill(tx, ty + 1, tx + 1, ty + TRACK_H - 1, border);
        g.fill(tx + TRACK_W - 1, ty + 1, tx + TRACK_W, ty + TRACK_H - 1, border);

        int knob = TRACK_H - 4;
        int kx = on ? tx + TRACK_W - 2 - knob : tx + 2;
        int knobColor = !active ? KveGuiStyle.TEXT_MUTED : on ? KveGuiStyle.TEXT_STRONG : KveGuiStyle.TEXT_LABEL;
        g.fill(kx, ty + 2, kx + knob, ty + 2 + knob, knobColor);

        int textX = tx + TRACK_W + GAP;
        int textColor = !active ? KveGuiStyle.TEXT_MUTED : hov ? KveGuiStyle.ACCENT_GOLD : KveGuiStyle.TEXT_PRIMARY;
        int textY = y + (h - Math.round(9 * KveGuiStyle.uiTextScale())) / 2 + 1;
        KveGuiStyle.drawTextSafe(g, getMessage().getString(), textX, textY, Math.max(1, x + getWidth() - textX), textColor);
    }
}
