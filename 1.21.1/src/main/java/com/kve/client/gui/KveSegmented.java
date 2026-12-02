package com.kve.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

/**
 * One choice out of a few, drawn as a single bar split in segments (recipe type, tag mode,
 * loot table type...). Replaces rows of loose buttons where it isn't clear which one is chosen.
 * Arrow keys move the selection while it has focus.
 */
public class KveSegmented extends AbstractWidget {

    private final List<String> labels;
    private final IntConsumer onSelect;
    private final int[] edges;
    private int selected;
    private final List<Component> tips = new ArrayList<>();
    private boolean reselect = false;

    /** {@code w <= 0}: as wide as the labels need. */
    public KveSegmented(int x, int y, int w, List<String> labels, int selected, IntConsumer onSelect) {
        super(x, y, w > 0 ? w : naturalWidth(labels), KveGuiStyle.BTN_H, Component.empty());
        if (labels.isEmpty()) throw new IllegalArgumentException("labels");
        this.labels = List.copyOf(labels);
        this.onSelect = onSelect;
        this.selected = Math.max(0, Math.min(labels.size() - 1, selected));
        this.edges = new int[labels.size() + 1];
        layoutEdges();
    }

    public static int naturalWidth(List<String> labels) {
        int w = 0;
        for (String l : labels) w += KveGuiStyle.textWidth(l) + KveGuiStyle.BTN_PAD_X * 2;
        return w;
    }

    /** Segment widths proportional to their labels, filling the widget width exactly. */
    private void layoutEdges() {
        int n = labels.size();
        int[] want = new int[n];
        int total = 0;
        for (int i = 0; i < n; i++) {
            want[i] = KveGuiStyle.textWidth(labels.get(i)) + KveGuiStyle.BTN_PAD_X * 2;
            total += want[i];
        }
        int w = getWidth();
        int acc = 0;
        edges[0] = 0;
        for (int i = 0; i < n; i++) {
            acc += want[i];
            edges[i + 1] = i == n - 1 ? w : Math.round(acc * (w / (float) total));
        }
    }

    /** Optional tooltip per segment, same order as the labels. */
    public KveSegmented withTips(List<Component> segmentTips) {
        tips.clear();
        tips.addAll(segmentTips);
        return this;
    }

    /** Clicking the chosen segment fires the listener again (a segment that opens a picker). */
    public KveSegmented withReselect(boolean reselect) {
        this.reselect = reselect;
        return this;
    }

    public int getSelected() { return selected; }

    /** Changes the selection without calling the listener (to sync from the model). */
    public void setSelected(int i) {
        selected = Math.max(0, Math.min(labels.size() - 1, i));
    }

    private int segmentAt(double mx) {
        int rel = (int) mx - getX();
        for (int i = 0; i < labels.size(); i++) if (rel >= edges[i] && rel < edges[i + 1]) return i;
        return -1;
    }

    private void select(int i) {
        if (i < 0 || i >= labels.size() || (i == selected && !reselect)) return;
        selected = i;
        if (onSelect != null) onSelect.accept(i);
    }

    @Override
    public void onClick(double mx, double my) {
        select(segmentAt(mx));
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (!active || !isFocused()) return false;
        if (key == 263) { select(selected - 1); return true; }
        if (key == 262) { select(selected + 1); return true; }
        return false;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mx, int my, float partialTick) {
        int x = getX(), y = getY(), w = getWidth(), h = getHeight();
        KveGuiStyle.plate(g, x, y, x + w, y + h, KveGuiStyle.PLATE_HI, KveGuiStyle.PLATE_LO,
                isFocused() ? KveGuiStyle.ACCENT_GOLD : KveGuiStyle.BORDER_SUBTLE);
        Font font = Minecraft.getInstance().font;
        int hov = isHovered() && active ? segmentAt(mx) : -1;
        for (int i = 0; i < labels.size(); i++) {
            int sx = x + edges[i], ex = x + edges[i + 1];
            boolean sel = i == selected;
            if (sel) {
                g.fill(sx + 1, y + 1, ex - 1, y + h - 1, KveGuiStyle.selectionBg());
                g.fill(sx + 1, y + h - 2, ex - 1, y + h - 1, KveGuiStyle.ACCENT_GOLD);
            } else if (i == hov) {
                g.fill(sx + 1, y + 1, ex - 1, y + h - 1, KveGuiStyle.overlay(0x18));
            }
            if (i > 0) g.fill(sx, y + 2, sx + 1, y + h - 2, KveGuiStyle.BORDER_SUBTLE);
            int color = !active ? KveGuiStyle.TEXT_MUTED
                    : sel ? KveGuiStyle.ACCENT_GOLD : i == hov ? KveGuiStyle.TEXT_STRONG : KveGuiStyle.TEXT_PRIMARY;
            float scale = KveGuiStyle.uiTextScale();
            int avail = Math.max(1, Math.round((ex - sx - 6) / scale));
            String text = KveGuiStyle.truncate(font, labels.get(i), avail);
            int ty = y + (h - Math.round(font.lineHeight * scale)) / 2 + 1;
            KveGuiStyle.drawCenteredTextSafe(g, text, (sx + ex) / 2, ty, color);
        }
        if (hov >= 0 && hov < tips.size() && tips.get(hov) != null) {
            setTooltip(net.minecraft.client.gui.components.Tooltip.create(tips.get(hov)));
        } else if (!tips.isEmpty()) {
            setTooltip(null);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) {
        out.add(NarratedElementType.TITLE, Component.literal(labels.get(selected)));
    }
}
