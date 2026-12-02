package com.kve.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

/**
 * A normal {@link Button} in every way (bounds, click handling, keyboard/gamepad focus, tooltips,
 * narration) that overrides {@link #renderWidget()} to call {@link KveGuiStyle#button} instead of
 * drawing the vanilla gray 9-slice texture, which ignores the theme palette. Subclassing keeps the
 * integration with Screen's widget system (tab order, addRenderableWidget, narration).
 * <p>
 * Drop-in replacement for {@code Button.builder(msg, onPress()).bounds(x, y, w, h).build()}:
 * <pre>
 *   addRenderableWidget(new KvePlateButton(x, y, w, h, msg, onPress()));
 * </pre>
 */
public class KvePlateButton extends Button {

    private boolean selected = false;

    public KvePlateButton(int x, int y, int w, int h, Component message, OnPress onPress) {
        super(x, y, w, h, message, onPress, DEFAULT_NARRATION);
    }

    /** Fluent setter, same pattern as {@code Screen#withReturnScreen}. Call with true on the button of the active tab. */
    public KvePlateButton withSelected(boolean selected) {
        this.selected = selected;
        return this;
    }

    /**
     * "Primary" button: gold border for the most important action of a panel (e.g. "Existing recipe"
     * in the recipe editor). Different from {@link #withSelected()}, which looks pressed like an
     * active tab.
     */
    private boolean primary = false;

    public KvePlateButton withPrimary(boolean primary) {
        this.primary = primary;
        return this;
    }

    /** Destructive action (delete, discard...): red border. */
    private boolean danger = false;

    public KvePlateButton withDanger(boolean danger) {
        this.danger = danger;
        return this;
    }

    /** Warning (conflicts, problems to review): amber plate. */
    private boolean warning = false;

    public KvePlateButton withWarning(boolean warning) {
        this.warning = warning;
        return this;
    }

    /** Count or short state drawn as a chip at the right end (pending changes of a tab, "Food (2)"). */
    private String badge = null;
    private int badgeColor = 0;

    public KvePlateButton withBadge(String text, int color) {
        this.badge = text == null || text.isEmpty() ? null : text;
        this.badgeColor = color;
        return this;
    }

    /** Extra width a badge with {@code text} needs, to size the button before creating it. */
    public static int badgeExtraWidth(String text) {
        return text == null || text.isEmpty() ? 0 : KveGuiStyle.chipWidth(text) + 3;
    }

    private long pressedAt = 0L;
    private boolean autoTooltip = false;

    @Override
    public void onPress() {
        pressedAt = System.currentTimeMillis();
        super.onPress();
    }

    private void syncLabelTooltip() {
        if (getTooltip() != null && !autoTooltip) return;
        var font = net.minecraft.client.Minecraft.getInstance().font;
        String label = getMessage().getString();
        int avail = Math.max(1, getWidth() - 4);
        boolean squeezed = !label.isEmpty() && font.width(label) * KveGuiStyle.uiTextScale() > avail * 1.18f;
        if (squeezed && !autoTooltip) {
            setTooltip(net.minecraft.client.gui.components.Tooltip.create(getMessage()));
            autoTooltip = true;
        } else if (!squeezed && autoTooltip) {
            setTooltip(null);
            autoTooltip = false;
        }
    }

    @Override
    public void renderWidget(GuiGraphics g, int mx, int my, float partialTick) {
        KveGuiStyle.ButtonState state = !this.active ? KveGuiStyle.ButtonState.DISABLED
                : this.selected ? KveGuiStyle.ButtonState.ACTIVE
                : this.isHovered() ? KveGuiStyle.ButtonState.HOVER : KveGuiStyle.ButtonState.NORMAL;
        syncLabelTooltip();
        if (warning && this.active) {
            boolean hov = this.isHovered();
            KveGuiStyle.plate(g, getX(), getY(), getX() + getWidth(), getY() + getHeight(),
                    KveGuiStyle.mix(KveGuiStyle.PLATE_HI, KveGuiStyle.TEXT_WARN, hov ? 0.38f : 0.26f),
                    KveGuiStyle.mix(KveGuiStyle.PLATE_LO, KveGuiStyle.TEXT_WARN, hov ? 0.24f : 0.12f),
                    hov ? KveGuiStyle.mix(KveGuiStyle.TEXT_WARN, KveGuiStyle.TEXT_STRONG, 0.3f) : KveGuiStyle.TEXT_WARN);
            String label = KveGuiStyle.truncate(net.minecraft.client.Minecraft.getInstance().font, getMessage().getString(), getWidth() - 4);
            KveGuiStyle.drawCenteredTextSafe(g, label, getX() + getWidth() / 2, getY() + (getHeight() - 8) / 2, hov ? KveGuiStyle.TEXT_STRONG : KveGuiStyle.mix(KveGuiStyle.TEXT_WARN, KveGuiStyle.TEXT_STRONG, 0.35f));
        } else if (badge != null) {
            int chipW = KveGuiStyle.chipWidth(badge);
            int labelW = Math.max(1, getWidth() - chipW - 3);
            KveGuiStyle.button(g, getX(), getY(), getWidth(), getHeight(), "", state);
            var font = net.minecraft.client.Minecraft.getInstance().font;
            float scale = KveGuiStyle.uiTextScale();
            String label = KveGuiStyle.truncate(font, getMessage().getString(), Math.max(1, Math.round((labelW - 4) / scale)));
            int ty = getY() + (getHeight() - Math.round(font.lineHeight * scale)) / 2 + 1;
            KveGuiStyle.drawCenteredTextSafe(g, label, getX() + 2 + labelW / 2, ty, KveGuiStyle.buttonTextColor(state));
            KveGuiStyle.chip(g, getX() + getWidth() - chipW - 3, getY() + (getHeight() - KveGuiStyle.CHIP_H) / 2, badge, badgeColor);
        } else {
            KveGuiStyle.button(g, getX(), getY(), getWidth(), getHeight(), getMessage().getString(), state);
        }
        long since = System.currentTimeMillis() - pressedAt;
        if (since < 180) {
            int alpha = (int) (0x50 * (1f - since / 180f));
            g.fill(getX() + 1, getY() + 1, getX() + getWidth() - 1, getY() + getHeight() - 1, (alpha << 24) | 0xFFFFFF);
        }
        if (danger && this.active) {
            g.renderOutline(getX(), getY(), getWidth(), getHeight(), KveGuiStyle.TEXT_ERROR);
            if (this.isHovered()) g.renderOutline(getX() + 1, getY() + 1, getWidth() - 2, getHeight() - 2, KveGuiStyle.TEXT_ERROR);
        }
        if (primary && this.active) {
            g.renderOutline(getX(), getY(), getWidth(), getHeight(), KveGuiStyle.ACCENT_GOLD);
            if (this.isHovered()) g.renderOutline(getX() + 1, getY() + 1, getWidth() - 2, getHeight() - 2, KveGuiStyle.ACCENT_GOLD);
        }
    }
}
