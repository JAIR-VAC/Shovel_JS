package com.kve.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

/**
 * "More ▾" button that opens a list of named actions. Holds an editor's less used actions without
 * hiding them behind symbols.
 * <p>
 * The list is drawn on top of everything (high z). Clicks go first to {@link #consumeClick}, which
 * the Studio and every editor call at the start of mouseClicked: a click on the list runs the
 * action; a click outside only closes the menu.
 */
@OnlyIn(Dist.CLIENT)
public class KveMenuButton extends KvePlateButton {

    /** A menu option; a null {@code label} is a line separating groups. */
    public record Item(String label, Runnable action, boolean danger, boolean active) {
        public static Item separator() { return new Item(null, null, false, false); }
        boolean isSeparator() { return label == null; }
    }

    private static final int SEP_H = 5, PAD = 3;

    /** Height of an option: grows with the Settings text scale. */
    private static int itemH() { return KveGuiStyle.rowHeight(14); }
    private static KveMenuButton open;
    private static long openRenderedAt;

    private final List<Item> items;

    public KveMenuButton(int x, int y, int w, int h, Component label, List<Item> items) {
        super(x, y, w, h, label, b -> ((KveMenuButton) b).toggle());
        this.items = new ArrayList<>(items);
    }

    private void toggle() { open = open == this ? null : this; openRenderedAt = System.currentTimeMillis(); }

    public static void closeAll() { open = null; }

    private int listW() {
        Font font = Minecraft.getInstance().font;
        int w = getWidth();
        for (Item it : items) if (!it.isSeparator()) w = Math.max(w, KveGuiStyle.textWidth(it.label()) + PAD * 2 + 8);
        return w;
    }

    private static int heightOf(Item it) { return it.isSeparator() ? SEP_H : itemH(); }

    private int listH() {
        int h = PAD * 2;
        for (Item it : items) h += heightOf(it);
        return h;
    }

    /** Option under the list's y coordinate, or -1 (separators don't count). */
    private int itemAt(int listTop, double my) {
        int iy = listTop + PAD;
        for (int i = 0; i < items.size(); i++) {
            int h = heightOf(items.get(i));
            if (my >= iy && my < iy + h) return items.get(i).isSeparator() ? -1 : i;
            iy += h;
        }
        return -1;
    }

    /** Corner of the list: below the button if it fits, otherwise above; never off screen. */
    private int[] listPos() {
        var win = Minecraft.getInstance().getWindow();
        int sw = win.getGuiScaledWidth(), sh = win.getGuiScaledHeight();
        int lw = listW(), lh = listH();
        int lx = Math.max(2, Math.min(getX(), sw - lw - 2));
        int below = getY() + getHeight() + 1;
        int ly = below + lh <= sh - 2 ? below : Math.max(2, getY() - lh - 1);
        return new int[]{lx, ly, lw, lh};
    }

    @Override
    public void renderWidget(GuiGraphics g, int mx, int my, float pt) {
        super.renderWidget(g, mx, my, pt);
        if (open != this) return;
        openRenderedAt = System.currentTimeMillis();
        int[] p = listPos();
        Font font = Minecraft.getInstance().font;
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.fill(p[0], p[1], p[0] + p[2], p[1] + p[3], KveGuiStyle.withAlpha(KveGuiStyle.BG_TITLEBAR, 0xF0));
        g.renderOutline(p[0], p[1], p[2], p[3], KveGuiStyle.BORDER_OUTER);
        int iy = p[1] + PAD;
        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            if (it.isSeparator()) {
                g.fill(p[0] + 4, iy + 2, p[0] + p[2] - 4, iy + 3, KveGuiStyle.BORDER_SUBTLE);
                iy += SEP_H;
                continue;
            }
            int ih = itemH();
            boolean hov = it.active() && mx >= p[0] && mx < p[0] + p[2] && my >= iy && my < iy + ih;
            if (hov) g.fill(p[0] + 1, iy, p[0] + p[2] - 1, iy + ih, KveGuiStyle.BORDER_FIELD);
            int color = !it.active() ? KveGuiStyle.TEXT_MUTED : it.danger() ? KveGuiStyle.TEXT_ERROR
                    : hov ? KveGuiStyle.ACCENT_GOLD : KveGuiStyle.TEXT_PRIMARY;
            KveGuiStyle.drawText(g, it.label(), p[0] + PAD + 4, iy + (ih - Math.round(font.lineHeight * KveGuiStyle.uiTextScale())) / 2 + 1, color);
            iy += ih;
        }
        g.pose().popPose();
    }

    /**
     * If a menu is open, the click is its own: on the list it runs the action, on its button it closes
     * it, and anywhere else it only closes it (without activating what is underneath).
     */
    public static boolean consumeClick(double mx, double my, int btn) {
        KveMenuButton m = open;
        if (m == null) return false;
        // a menu from a screen that was rebuilt is not drawn: it is dropped without swallowing the click
        if (System.currentTimeMillis() - openRenderedAt > 500) { open = null; return false; }
        open = null;
        if (m.isMouseOver(mx, my)) return true;
        int[] p = m.listPos();
        if (btn == 0 && mx >= p[0] && mx < p[0] + p[2] && my >= p[1] + PAD && my < p[1] + p[3] - PAD) {
            int i = m.itemAt(p[1], my);
            if (i >= 0 && m.items.get(i).active()) m.items.get(i).action().run();
        }
        return true;
    }

    public static boolean isOpen() { return open != null; }
}
