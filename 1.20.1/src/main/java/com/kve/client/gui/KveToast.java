package com.kve.client.gui;

import com.kve.client.gui.workspace.pending.ApplyFeedback;
import com.kve.client.gui.workspace.pending.PendingChangeManager;
import com.kve.common.Lang;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.List;

/**
 * Short corner notification (the vanilla toast system) in the mod palette, for notices that must
 * not depend on the player looking at a specific strip of the screen (changes applied, id copied,
 * favorite marked...). Shows on top of any open screen and goes away by itself. The text follows the
 * Settings text size and wraps onto several lines instead of being cut.
 */
@OnlyIn(Dist.CLIENT)
public final class KveToast implements Toast {

    public enum Kind { OK, INFO, WARN }

    private static final long DURATION_MS = 3000L;
    /** Apply notices carry more text, so they stay longer. */
    private static final long APPLIED_MS = 6000L;
    private static final int BASE_W = 150, APPLIED_W = 170, PAD_X = 8, MAX_LINES = 4;
    /** The same notice twice in a row (two screens reporting one Apply) shows once. */
    private static final long DEDUPE_MS = 2000L;
    private static String lastKey = "";
    private static long lastAt = 0L;

    private final Kind kind;
    private final String title;
    private final String message;
    private final long duration;
    private final int w;
    private List<String> lines;
    private float linesScale = -1f;

    private KveToast(Kind kind, String title, String message, long duration, int baseW) {
        this.kind = kind;
        this.title = title == null ? "" : title;
        this.message = message == null ? "" : message;
        this.duration = duration;
        this.w = Math.round(baseW * Math.max(0.85f, scale()));
    }

    /** Shows a notice; safe to call from any client screen. */
    public static void show(Kind kind, String title, String message) {
        add(new KveToast(kind, title, message, DURATION_MS, BASE_W));
    }

    public static void ok(String title, String message)   { show(Kind.OK, title, message); }
    public static void info(String title, String message) { show(Kind.INFO, title, message); }
    public static void warn(String title, String message) { show(Kind.WARN, title, message); }

    /**
     * Result of an Apply: what was applied and whether /reload or a restart is needed. Sends /reload
     * only if enabled in Settings. {@code warnings} are the entries that couldn't be written.
     */
    public static ApplyFeedback.Feedback applied(PendingChangeManager.ApplyResult result, List<String> warnings) {
        ApplyFeedback.Feedback fb = ApplyFeedback.handle(result);
        String msg = fb.message();
        if (warnings != null && !warnings.isEmpty()) {
            msg += " " + Lang.get("gui.kve.apply_result.skipped", warnings.size()) + ": " + warnings.get(0);
        }
        Kind kind = fb.level() == ApplyFeedback.Level.WARN || (warnings != null && !warnings.isEmpty()) ? Kind.WARN : Kind.OK;
        add(new KveToast(kind, Lang.get("gui.kve.toast.applied_title"), msg, APPLIED_MS, APPLIED_W));
        return fb;
    }

    public static ApplyFeedback.Feedback applied(PendingChangeManager.ApplyResult result) {
        return applied(result, List.of());
    }

    private static void add(KveToast t) {
        String key = t.kind + "\u0000" + t.title + "\u0000" + t.message;
        long now = System.currentTimeMillis();
        if (key.equals(lastKey) && now - lastAt < DEDUPE_MS) return;
        lastKey = key;
        lastAt = now;
        try {
            Minecraft.getInstance().getToasts().addToast(t);
        } catch (Throwable ignored) {
        }
    }

    private static float scale() { return Math.max(0.5f, KveGuiStyle.uiTextScale()); }

    private int lineH() { return Math.round(Minecraft.getInstance().font.lineHeight * scale()) + 1; }

    /** Message lines already wrapped to the width; rebuilt if the Settings text size changes. */
    private List<String> lines() {
        float s = scale();
        if (lines == null || s != linesScale) {
            linesScale = s;
            Font font = Minecraft.getInstance().font;
            int wrapW = Math.max(20, Math.round((w - PAD_X - 4) / s));
            lines = new ArrayList<>();
            for (var seq : font.split(Component.literal(message), wrapW)) {
                StringBuilder sb = new StringBuilder();
                seq.accept((idx, style, cp) -> { sb.appendCodePoint(cp); return true; });
                lines.add(sb.toString());
                if (lines.size() == MAX_LINES) break;
            }
        }
        return lines;
    }

    @Override
    public int width() { return w; }

    @Override
    public int height() { return 9 + lineH() * (1 + Math.max(1, lines().size())) + 5; }

    @Override
    public Visibility render(GuiGraphics g, ToastComponent toasts, long timeSinceVisible) {
        Font font = Minecraft.getInstance().font;
        int accent = switch (kind) {
            case OK -> KveGuiStyle.TEXT_OK;
            case WARN -> KveGuiStyle.TEXT_WARN;
            case INFO -> KveGuiStyle.ACCENT_GOLD;
        };
        int h = height();
        g.fill(0, 0, w, h, KveGuiStyle.BG_PANEL);
        g.fill(0, 0, 3, h, accent);
        g.renderOutline(0, 0, w, h, KveGuiStyle.BORDER_OUTER);
        float s = scale();
        KveGuiStyle.drawText(g, KveGuiStyle.truncate(font, title, Math.round((w - PAD_X - 4) / s)), PAD_X, 6, accent);
        int y = 6 + lineH() + 1;
        for (String line : lines()) {
            KveGuiStyle.drawText(g, line, PAD_X, y, KveGuiStyle.TEXT_PRIMARY);
            y += lineH();
        }
        float left = 1f - Math.min(1f, timeSinceVisible / (float) duration);
        g.fill(3, h - 2, 3 + (int) ((w - 4) * left), h - 1, accent);
        return timeSinceVisible >= duration ? Visibility.HIDE : Visibility.SHOW;
    }
}
