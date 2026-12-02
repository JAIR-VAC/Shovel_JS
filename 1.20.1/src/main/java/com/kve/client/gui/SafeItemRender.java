package com.kve.client.gui;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

@OnlyIn(Dist.CLIENT)
public final class SafeItemRender {

    private SafeItemRender() {}

    private static final Set<String> BROKEN = Collections.synchronizedSet(new HashSet<>());

    /** Draws {@code stack} at (x, y) at its normal 16px size. Returns false if it couldn't (and the marker was drawn). */
    public static boolean render(GuiGraphics g, ItemStack stack, int x, int y) {
        if (stack == null || stack.isEmpty()) return true;
        String id = idOf(stack);
        if (BROKEN.contains(id)) { drawMarker(g, x, y); return false; }
        var mark = SafeRender.mark(g);
        try {
            g.renderItem(stack, x, y);
            return true;
        } catch (Throwable t) {
            if (!SafeRender.recoverable(t)) throw t;
            SafeRender.recover(g, mark);
            fail(id, t);
            drawMarker(g, x, y);
            return false;
        }
    }

    /** Like {@link #render} but for the decoration (count, durability); if it fails it is skipped without a marker. */
    public static void decorations(GuiGraphics g, net.minecraft.client.gui.Font font, ItemStack stack, int x, int y) {
        if (stack == null || stack.isEmpty()) return;
        String id = idOf(stack);
        if (BROKEN.contains(id)) return;
        var mark = SafeRender.mark(g);
        try {
            g.renderItemDecorations(font, stack, x, y, null);
        } catch (Throwable t) {
            if (!SafeRender.recoverable(t)) throw t;
            SafeRender.recover(g, mark);
            fail(id, t);
        }
    }

    /** Item without stack context (screen icons): same rule as {@link #render}. */
    public static boolean render(GuiGraphics g, Item item, int x, int y) {
        if (item == null) return true;
        return render(g, new ItemStack(item), x, y);
    }

    /** true if this item was already marked as broken (used by the diagnostics panel). */
    public static boolean isBroken(String itemId) { return BROKEN.contains(itemId); }

    /** Broken ids of this session, shown in Diagnostics. */
    public static Set<String> brokenIds() { return Set.copyOf(BROKEN); }

    /** Tests / session reset only. */
    public static void clearForTests() { BROKEN.clear(); }

    private static void fail(String id, Throwable t) {
        SafeRender.markBroken(BROKEN, id, "item", t);
    }

    private static void drawMarker(GuiGraphics g, int x, int y) {
        g.fill(x, y, x + 16, y + 16, KveGuiStyle.th(0xFF3A1820));
        KveGuiStyle.drawTextSafe(g, "?", x + 5, y + 4, 12, KveGuiStyle.TEXT_ERROR);
    }

    private static String idOf(ItemStack stack) {
        var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return key == null ? "?:unknown" : key.toString();
    }
}
