package com.kve.client.gui.recipe;

import com.kve.client.gui.SafeItemRender;
import com.kve.client.gui.KveGuiStyle;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
final class RecipeSlotRenderer {
    private RecipeSlotRenderer() {}

    static void drawSlot(GuiGraphics g, Font font, int x, int y, int sz, ItemStack stack, int mx, int my) {
        drawSlot(g, font, x, y, sz, stack, mx, my, false);
    }

    static void drawSlot(GuiGraphics g, Font font, int x, int y, int sz, ItemStack stack, int mx, int my, boolean invalid) {
        boolean hov = mx >= x && mx < x + sz && my >= y && my < y + sz;
        g.fill(x, y, x + sz, y + sz, hov ? KveGuiStyle.hoverBg() : KveGuiStyle.th(0xFF080C18));
        int col = invalid ? (hov ? KveGuiStyle.TEXT_ERROR : KveGuiStyle.TEXT_ERROR) : hov ? KveGuiStyle.th(0xFF60A8F0) : KveGuiStyle.BORDER_SUBTLE;
        g.hLine(x, x + sz - 1, y, col); g.hLine(x, x + sz - 1, y + sz - 1, col);
        g.vLine(x, y, y + sz - 1, col); g.vLine(x + sz - 1, y, y + sz - 1, col);
        if (stack != null && !stack.isEmpty()) {
            int ox2 = x + Math.max(0, (sz - 16) / 2 + 1);
            int oy2 = y + Math.max(0, (sz - 16) / 2 + 1);
            String tag = com.kve.common.recipe.TagIngredient.tagOf(stack);
            ItemStack shown = tag != null ? cycleTagMember(tag, stack) : stack;
            try {
                if (sz >= 24) {
                    // big slots: the item fills the slot instead of floating at 16 px in the middle
                    float scale = (sz - 6) / 16f;
                    g.pose().pushPose();
                    g.pose().translate(x + 3, y + 3, 0);
                    g.pose().scale(scale, scale, 1f);
                    SafeItemRender.render(g, shown, 0, 0);
                    if (tag == null) com.kve.client.gui.SafeItemRender.decorations(g, font, stack, 0, 0);
                    g.pose().popPose();
                } else {
                    SafeItemRender.render(g, shown, ox2, oy2);
                    if (tag == null) com.kve.client.gui.SafeItemRender.decorations(g, font, stack, ox2, oy2);
                }
            } catch (Throwable ignored) {
                g.fill(ox2, oy2, ox2 + 16, oy2 + 16, KveGuiStyle.th(0xFF334455));
            }
            if (tag != null) drawTagMarker(g, font, x, y, sz, com.kve.common.recipe.TagIngredient.members(tag).isEmpty());
            else drawNbtHotspot(g, font, x, y, sz, stack, mx, my);
        }
    }

    static ItemStack cycleTagMember(String tag, ItemStack fallback) {
        var members = com.kve.common.recipe.TagIngredient.members(tag);
        if (members.isEmpty()) return fallback;
        int i = (int) ((System.currentTimeMillis() / 1000) % members.size());
        return new ItemStack(members.get(i));
    }

    private static void drawTagMarker(GuiGraphics g, Font font, int x, int y, int sz, boolean empty) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        g.fill(x + 1, y + sz - 8, x + 7, y + sz - 1, 0xCC000000);
        // Red = the tag has no items (broken or empty), see the slot tooltip.
        g.drawString(font, "#", x + 1, y + sz - 9, empty ? KveGuiStyle.TEXT_ERROR : KveGuiStyle.ACCENT_GOLD, false);
        g.pose().popPose();
    }

    static void drawNbtHotspot(GuiGraphics g, Font font, int x, int y, int sz, ItemStack stack, int mx, int my) {
        int hs = Math.max(6, Math.min(8, sz / 2));
        int hx = x + sz - hs, hy = y;
        boolean hasNbt = com.kve.common.util.ItemExtraDataCodec.hasMeaningfulExtraData(stack);
        boolean hoverBadge = hitsNbtBadge(x, y, sz, mx, my);
        boolean overSlot = mx >= x && mx < x + sz && my >= y && my < y + sz;
        // Without data and without the mouse over it nothing is drawn; with data, only a dot that doesn't
        // cover the icon. The "N" button for the NBT editor appears when hovering the slot.
        if (!hasNbt && !overSlot) return;
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        if (!overSlot) {
            g.fill(x + sz - 4, y + 1, x + sz - 1, y + 4, KveGuiStyle.TEXT_OK);
        } else {
            g.fill(hx, hy, hx + hs, hy + hs, hasNbt ? KveGuiStyle.withAlpha(KveGuiStyle.TEXT_OK, 0xE0) : KveGuiStyle.withAlpha(KveGuiStyle.BORDER_FIELD, 0xC0));
            if (hoverBadge) {
                int hitSz = nbtBadgeHitSize(sz);
                int zx = x + sz - hitSz, zy = y;
                g.hLine(zx, zx + hitSz - 1, zy, KveGuiStyle.TEXT_STRONG);
                g.hLine(zx, zx + hitSz - 1, zy + hitSz - 1, KveGuiStyle.TEXT_STRONG);
                g.vLine(zx, zy, zy + hitSz - 1, KveGuiStyle.TEXT_STRONG);
                g.vLine(zx + hitSz - 1, zy, zy + hitSz - 1, KveGuiStyle.TEXT_STRONG);
            }
            if (hs >= 7) g.drawString(font, "N", hx + 1, hy, hasNbt ? KveGuiStyle.onColor(KveGuiStyle.TEXT_OK) : KveGuiStyle.TEXT_LABEL, false);
        }
        g.pose().popPose();
    }

    static boolean hitsNbtBadge(int x, int y, int sz, double mx, double my) {
        int hitSz = nbtBadgeHitSize(sz);
        int hx = x + sz - hitSz, hy = y;
        return mx >= hx && mx < hx + hitSz && my >= hy && my < hy + hitSz;
    }

    /** Fixed 10 px corner: on the big grid slots half the slot was a 15 px box over the item. */
    private static int nbtBadgeHitSize(int sz) {
        return Math.min(sz, 10);
    }
}
