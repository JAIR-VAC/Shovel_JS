package com.kve.client.gui.settings;

import com.kve.client.gui.KveUiScale;

import com.kve.client.gui.recipe.CraftEditorScreen;
import com.kve.client.gui.KveConfirmScreen;
import com.kve.client.gui.KveGuiStyle;
import com.kve.client.gui.KvePlateButton;
import com.kve.client.gui.KveScaledEditBox;
import com.kve.client.gui.pack.PackToolsScreen;
import com.kve.client.gui.ScrollBar;

import com.kve.common.Lang;
import com.kve.client.gui.studio.KveStudioShell;
import com.kve.client.gui.studio.KveStudioTab;
import com.kve.client.keybind.KveShellKeybinds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class KveSettingsScreen extends Screen implements KveStudioTab {

    private static final int W = 220;
    private static final int SECTION_HEADER_H = 13;
    private static final int ROW_H = 18;
    private static final int ROW_STEP = ROW_H + 4;
    private static final int CONTENT_START_Y = 22;
    private static final int FOOTER_PAD = 10;

    private static final float[] TEXT_SCALE_PRESETS = {0.5f, 0.6f, 0.7f, 0.8f, 0.9f, 1.0f, 1.1f, 1.25f};

    private final Screen parent;
    private final Runnable onCerrarHosted;

    // Same hosted/hostedX/hostedY/hostedW/hostedH pattern as LootTableEditorScreen/TagEditorScreen
    // (see KveStudioShell#reclaimIfHosted()): any internal refresh
    // (cycleTheme()/cycleTextScale()/toggleConfirmDiscards()) must recompute cx/cy against the
    // rectangle the shell assigned, not Screen#width/height (0 while hosted).
    private boolean hosted = false;
    private int hostedX, hostedY, hostedW, hostedH;

    private int headerAppearanceY;
    private int headerWorkflowY;
    private int headerKeybindsY;
    private int headerBetaY;
    private int cx, cy, winW, windowH;

    private ScrollBar contentScrollBar;
    private int viewportTop, viewportBottom;

    private KveShellKeybinds.Action capturingAction = null;

    private EditBox fCustomColor;
    private int customColorRowY;
    private String flashMsg = "";
    private long   flashAt  = 0;

    /** Standalone mode (MainMenuScreen button). */
    public KveSettingsScreen(Screen parent) {
        super(Lang.c("gui.kve.settings.title"));
        this.parent = parent;
        this.onCerrarHosted = null;
    }

    /** Shell tab mode - see KveStudioShell#KveStudioShell(), TabEntry "gui.kve.studio.tab.settings". */
    public KveSettingsScreen(Screen parent, Runnable onCerrarHosted) {
        super(Lang.c("gui.kve.settings.title"));
        this.parent = parent;
        this.onCerrarHosted = onCerrarHosted;
    }

    private static int computeContentHeight() {
        KveGuiStyle.Layout layout = new KveGuiStyle.Layout(0, CONTENT_START_Y, ROW_STEP);
        layout.row(SECTION_HEADER_H);
        layout.row();
        layout.row();
        layout.row();
        layout.row();
        layout.row();
        layout.row();
        layout.gap(KveGuiStyle.SECTION_GAP);
        layout.row(SECTION_HEADER_H);
        layout.row();
        layout.row();
        layout.row();
        layout.row();
        layout.row();
        layout.row();
        layout.row();
        layout.gap(KveGuiStyle.SECTION_GAP);
        layout.row(SECTION_HEADER_H);
        layout.row();
        layout.gap(KveGuiStyle.SECTION_GAP);
        layout.row(SECTION_HEADER_H);
        for (int i = 0; i < KveShellKeybinds.Action.values().length; i++) layout.row();
        int lastRowY = layout.row();
        return lastRowY + ROW_H + FOOTER_PAD;
    }

    @Override
    protected void init() {
        if (KveStudioShell.reclaimIfHosted(this, parent)) return;
        hosted = false;
        buildWidgets();
    }

    // Overload required by KveStudioTab. Unlike the other tabs (which grow GUI_W but keep a fixed
    // GUI_H), this screen fills the WHOLE rectangle the shell offers, as a full-page panel instead of
    // the small floating window of standalone mode; it has no scrollable content that this would break.
    @Override
    public void init(int x0, int y0, int w, int h) {
        if (this.minecraft == null) {
            this.minecraft = Minecraft.getInstance();
            this.font = this.minecraft.font;
        }
        hosted = true;
        hostedX = x0; hostedY = y0; hostedW = w; hostedH = h;
        buildWidgets();
    }

    private void refresh() {
        buildWidgets();
    }

    private void buildWidgets() {
        clearWidgets();
        setFocused(null);

        winW = hosted ? Math.max(W, hostedW) : W;
        int contentH = computeContentHeight();
        windowH = hosted ? hostedH : Math.min(contentH, Math.max(120, height - 24));
        cx = hosted ? hostedX : (width - winW) / 2;
        cy = hosted ? hostedY : (height - windowH) / 2;
        int fullW = winW - 16 - 10;

        viewportTop = cy + CONTENT_START_Y;
        viewportBottom = cy + windowH;
        int viewportH = Math.max(1, viewportBottom - viewportTop);
        int scrollableH = Math.max(0, contentH - CONTENT_START_Y);
        if (contentScrollBar == null) {
            contentScrollBar = new ScrollBar(cx + winW - 8, viewportTop, viewportH, scrollableH, viewportH);
        } else {
            contentScrollBar.setPosition(cx + winW - 8, viewportTop);
            contentScrollBar.setTotals(scrollableH, viewportH);
        }
        int scrollOffset = contentScrollBar.getScroll();

        KveGuiStyle.Layout layout = new KveGuiStyle.Layout(cx + 8, cy + CONTENT_START_Y - scrollOffset, ROW_STEP);

        headerAppearanceY = layout.row(SECTION_HEADER_H);
        rowLabels.clear();
        int labelW = Math.min(150, fullW / 3);
        int ctrlX = cx + 8 + labelW, ctrlW = fullW - labelW;

        int themeY = layout.row();
        if (rowVisible(themeY, ROW_H) && !buildThemeSwatches(themeY, ctrlX, ctrlW))
            addRenderableWidget(new KvePlateButton(cx + 8, themeY, fullW, ROW_H,
                    Component.literal(themeButtonLabel()), b -> cycleTheme()));
        else if (rowVisible(themeY, ROW_H)) rowLabels.add(new Object[]{Lang.get("gui.kve.settings.theme_label"), cx + 8, themeY});

        int scaleY = layout.row();
        if (rowVisible(scaleY, ROW_H)) {
            java.util.List<String> lbls = new java.util.ArrayList<>();
            for (float f : TEXT_SCALE_PRESETS) lbls.add(Math.round(f * 100) + "%");
            if (!segmentRow(scaleY, ctrlX, ctrlW, Lang.get("gui.kve.settings.text_label"), lbls, nearestTextScale(),
                    i -> setTextScale(TEXT_SCALE_PRESETS[i]), null))
                addRenderableWidget(new KvePlateButton(cx + 8, scaleY, fullW, ROW_H,
                        Component.literal(textScaleButtonLabel()), b -> cycleTextScale()));
        }
        int uiScaleY = layout.row();
        if (rowVisible(uiScaleY, ROW_H)) {
            String[] modes = KveUiScale.MODES;
            java.util.List<String> lbls = new java.util.ArrayList<>();
            for (String m : modes) lbls.add(switch (m) {
                case "auto" -> Lang.get("gui.kve.settings.ui_scale.auto_short");
                case "game" -> Lang.get("gui.kve.settings.ui_scale.game_short");
                default -> m + "\u00d7";
            });
            int sel = Math.max(0, java.util.Arrays.asList(modes).indexOf(com.kve.common.config.KVEConfig.uiScale));
            if (!segmentRow(uiScaleY, ctrlX, ctrlW, Lang.get("gui.kve.settings.ui_scale_label"), lbls, sel,
                    i -> setUiScale(modes[i]), Lang.c("gui.kve.settings.ui_scale.tooltip"))) {
                KvePlateButton uiScaleBtn = new KvePlateButton(cx + 8, uiScaleY, fullW, ROW_H,
                        Component.literal(uiScaleButtonLabel()), b -> cycleUiScale());
                uiScaleBtn.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Lang.c("gui.kve.settings.ui_scale.tooltip")));
                addRenderableWidget(uiScaleBtn);
            }
        }
        // "Hide inventory button": hides the "[CE]" button ToggleButtonOverlay draws over the inventory/
        // creative screen to open the mod. Default false (visible); see
        // KveClientSettings#HIDE_INVENTORY_BUTTON for why it is a separate key from the session keybind.
        int hideInvY = layout.row();
        toggleRow(hideInvY, fullW, Lang.get("gui.kve.settings.hide_inventory_button"), KveClientSettings.getOrDefault(KveClientSettings.HIDE_INVENTORY_BUTTON, false), this::toggleHideInventoryButton, null);
        int hideViewerY = layout.row();
        toggleRow(hideViewerY, fullW, Lang.get("gui.kve.settings.hide_viewer_button"), KveClientSettings.getOrDefault(KveClientSettings.HIDE_VIEWER_BUTTON, false), this::toggleHideViewerButton, null);

        customColorRowY = layout.row();
        if (rowVisible(customColorRowY, ROW_H)) {
            int clearW = 40, applyW = 40, gapW = 3;
            int fieldW = fullW - applyW - clearW - gapW * 2;
            fCustomColor = new KveScaledEditBox(font, cx + 8, customColorRowY + 3, fieldW, 12, Component.empty());
            fCustomColor.setMaxLength(7);
            fCustomColor.setHint(Component.literal("#RRGGBB"));
            String activeHex = KveGuiStyle.customAccentHex();
            if (!activeHex.isEmpty()) fCustomColor.setValue("#" + activeHex);
            addRenderableWidget(fCustomColor);
            addRenderableWidget(new KvePlateButton(cx + 8 + fieldW + gapW, customColorRowY, applyW, ROW_H,
                    Component.literal(Lang.get("gui.kve.settings.custom_accent.apply")), b -> applyCustomColorField()));
            addRenderableWidget(new KvePlateButton(cx + 8 + fieldW + gapW * 2 + applyW, customColorRowY, clearW, ROW_H,
                    Component.literal(Lang.get("gui.kve.settings.custom_accent.clear")), b -> clearCustomColorField()));
        }

        layout.gap(KveGuiStyle.SECTION_GAP);
        headerWorkflowY = layout.row(SECTION_HEADER_H);
        // Back to the welcome screen (profile + first steps with their state).
        int personaY = layout.row();
        if (rowVisible(personaY, ROW_H)) {
            UserPersona persona = UserPersona.current();
            String personaName = persona == null ? Lang.get("gui.kve.persona.none") : Lang.get(persona.labelKey());
            addRenderableWidget(new KvePlateButton(cx + 8, personaY, fullW, ROW_H,
                    Component.literal(Lang.get("gui.kve.settings.persona", personaName)),
                    b -> minecraft.setScreen(new StudioOnboardingScreen(parent))));
        }
        int confirmY = layout.row();
        toggleRow(confirmY, fullW, Lang.get("gui.kve.settings.confirm_discards"), KveClientSettings.getOrDefault(KveClientSettings.CONFIRM_DISCARDS, false), this::toggleConfirmDiscards, null);
        // "Auto reload": KveStudioShell#doApplyPending reads KveClientSettings.AUTO_RELOAD and sends
        // /reload only when the apply didn't need a restart. Same pattern as
        // confirmDiscardsLabel()/toggleConfirmDiscards() above; default false.
        int autoReloadY = layout.row();
        toggleRow(autoReloadY, fullW, Lang.get("gui.kve.settings.auto_reload"), KveClientSettings.getOrDefault(KveClientSettings.AUTO_RELOAD, false), this::toggleAutoReload, null);
        int powerY = layout.row();
        toggleRow(powerY, fullW, Lang.get("gui.kve.settings.power_saver"), KveClientSettings.getOrDefault(KveClientSettings.EDITOR_POWER_SAVER, true), this::togglePowerSaver, Lang.c("gui.kve.settings.power_saver.tip"));
        int fpsY = layout.row();
        toggleRow(fpsY, fullW, Lang.get("gui.kve.settings.fps_limit", KveGuiStyle.EDITOR_FPS_CAP), KveClientSettings.getOrDefault(KveClientSettings.EDITOR_FPS_LIMIT, true), this::toggleFpsLimit, Lang.c("gui.kve.settings.fps_limit.tip", KveGuiStyle.EDITOR_FPS_CAP));
        int wasHintY = layout.row();
        toggleRow(wasHintY, fullW, Lang.get("gui.kve.settings.was_hint"), KveClientSettings.getOrDefault(KveClientSettings.SHOW_WAS_HINT, true), this::toggleShowWasHint, null);
        int inlineIconsY = layout.row();
        toggleRow(inlineIconsY, fullW, Lang.get("gui.kve.settings.inline_icons"), KveClientSettings.getOrDefault(KveClientSettings.INLINE_ICONS, true), this::toggleInlineIcons, null);
        int reviewY = layout.row();
        toggleRow(reviewY, fullW, Lang.get("gui.kve.settings.review_before_apply"), KveClientSettings.getOrDefault(KveClientSettings.REVIEW_BEFORE_APPLY, false), this::toggleReviewBeforeApply, null);
        int packToolsY = layout.row();
        if (rowVisible(packToolsY, ROW_H)) addRenderableWidget(new KvePlateButton(cx + 8, packToolsY, fullW, ROW_H,
                Component.literal(Lang.get("gui.kve.pack_tools.settings_btn")), b -> minecraft.setScreen(new PackToolsScreen(minecraft.screen))));

        layout.gap(KveGuiStyle.SECTION_GAP);
        headerBetaY = layout.row(SECTION_HEADER_H);
        int betaEventsY = layout.row();
        if (rowVisible(betaEventsY, ROW_H)) toggleRow(betaEventsY, fullW, Lang.get("gui.kve.settings.beta_events"),
                KveClientSettings.betaEventsEnabled(), this::toggleBetaEvents, Lang.c("gui.kve.settings.beta_events.tip"));

        layout.gap(KveGuiStyle.SECTION_GAP);
        headerKeybindsY = layout.row(SECTION_HEADER_H);
        for (KveShellKeybinds.Action action : KveShellKeybinds.Action.values()) {
            boolean capturingThis = capturingAction == action;
            String label = capturingThis
                    ? Lang.get(action.labelKey) + ": " + Lang.get("gui.kve.studio.keybind.press_key")
                    : Lang.get(action.labelKey) + ": " + action.displayString();
            int actionY = layout.row();
            if (rowVisible(actionY, ROW_H)) addRenderableWidget(new KvePlateButton(cx + 8, actionY, fullW, ROW_H,
                    Component.literal(label), b -> { capturingAction = action; refresh(); }));
        }
        int resetY = layout.row();
        if (rowVisible(resetY, ROW_H)) addRenderableWidget(new KvePlateButton(cx + 8, resetY, fullW, ROW_H,
                Component.literal(Lang.get("gui.kve.studio.keybind.reset_all")), b -> resetKeybinds()));

    }

    /** Row labels drawn in render: {text, x, y}. */
    private final java.util.List<Object[]> rowLabels = new java.util.ArrayList<>();

    /** On/off setting: a switch with its name; the state shows in the switch, not in the text. */
    private void toggleRow(int y, int fullW, String label, boolean on, Runnable flip, Component tip) {
        if (!rowVisible(y, ROW_H)) return;
        com.kve.client.gui.KveToggle t = new com.kve.client.gui.KveToggle(cx + 8, y + (ROW_H - KveGuiStyle.BTN_H) / 2,
                fullW, Component.literal(com.kve.client.gui.KveToggle.labelOf(label)), on, v -> flip.run());
        if (tip != null) t.setTooltip(net.minecraft.client.gui.components.Tooltip.create(tip));
        addRenderableWidget(t);
    }

    /** One choice out of a few, with its label on the left. False when it doesn't fit (caller falls back). */
    private boolean segmentRow(int y, int x, int w, String label, java.util.List<String> labels, int selected,
                               java.util.function.IntConsumer onSelect, Component tip) {
        int natural = com.kve.client.gui.KveSegmented.naturalWidth(labels);
        if (natural > w) return false;
        com.kve.client.gui.KveSegmented seg = new com.kve.client.gui.KveSegmented(x, y + (ROW_H - KveGuiStyle.BTN_H) / 2,
                Math.min(w, Math.max(natural, w / 2)), labels, selected, onSelect);
        if (tip != null) seg.setTooltip(net.minecraft.client.gui.components.Tooltip.create(tip));
        addRenderableWidget(seg);
        rowLabels.add(new Object[]{label, cx + 8, y});
        return true;
    }

    private int nearestTextScale() {
        float current = KveGuiStyle.uiTextScale();
        int nearest = 0;
        float best = Float.MAX_VALUE;
        for (int i = 0; i < TEXT_SCALE_PRESETS.length; i++) {
            float d = Math.abs(TEXT_SCALE_PRESETS[i] - current);
            if (d < best) { best = d; nearest = i; }
        }
        return nearest;
    }

    private void setTextScale(float s) {
        KveGuiStyle.setUiTextScale(s);
        com.kve.common.config.KVEConfig.uiTextScale = s;
        com.kve.common.config.KVEConfig.save();
        refresh();
    }

    private void setUiScale(String mode) {
        com.kve.common.config.KVEConfig.uiScale = mode;
        com.kve.common.config.KVEConfig.save();
        KveUiScale.reapply();
        refresh();
    }

    /**
     * One swatch per theme (its own colors) plus the saved custom colors: a click applies it and the
     * whole screen repaints in it. False when they don't fit (caller falls back to the cycle button).
     */
    private boolean buildThemeSwatches(int y, int x, int w) {
        var themes = KveGuiStyle.Theme.values();
        var saved = com.kve.common.config.KVEConfig.savedAccentColors;
        int n = themes.length + saved.size();
        int gap = 3;
        int sw = Math.min(70, (w - gap * (n - 1)) / Math.max(1, n));
        if (sw < 30) return false;
        String custom = KveGuiStyle.customAccentHex();
        for (int i = 0; i < n; i++) {
            int idx = i;
            boolean isTheme = i < themes.length;
            String name;
            int fill, stripe;
            boolean selected;
            if (isTheme) {
                var t = themes[i];
                name = t.name().substring(0, 1) + t.name().substring(1).toLowerCase(java.util.Locale.ROOT);
                fill = t.palette != null ? KveGuiStyle.opaque(t.palette.bgPanel) : KveGuiStyle.mix(KveGuiStyle.opaque(t.border), 0xFF000000, 0.72f);
                stripe = KveGuiStyle.opaque(t.gold);
                selected = custom.isEmpty() && t == KveGuiStyle.currentTheme();
            } else {
                String hex = saved.get(i - themes.length);
                Integer rgb = KveGuiStyle.parseHexColor(hex);
                int c = rgb == null ? KveGuiStyle.ACCENT_GOLD : KveGuiStyle.opaque(rgb);
                name = "#" + hex;
                fill = KveGuiStyle.mix(c, 0xFF000000, 0.65f);
                stripe = c;
                selected = hex.equalsIgnoreCase(custom);
            }
            ThemeSwatch s = new ThemeSwatch(x + i * (sw + gap), y, sw, ROW_H, name, fill, stripe, selected, () -> applyThemeIndex(idx));
            s.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.literal(name)));
            addRenderableWidget(s);
        }
        return true;
    }

    /** Swatch of a theme: its background with its accent as a stripe; the active one framed. */
    private static final class ThemeSwatch extends net.minecraft.client.gui.components.Button {
        private final int fill, stripe;
        private final boolean selected;

        ThemeSwatch(int x, int y, int w, int h, String name, int fill, int stripe, boolean selected, Runnable onPress) {
            super(x, y, w, h, Component.literal(name), b -> onPress.run(), DEFAULT_NARRATION);
            this.fill = fill; this.stripe = stripe; this.selected = selected;
        }

        @Override
        public void renderWidget(GuiGraphics g, int mx, int my, float pt) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            g.fill(x, y, x + w, y + h, fill);
            g.fill(x, y + h - 4, x + w, y + h, stripe);
            int text = KveGuiStyle.onColor(fill);
            var font = Minecraft.getInstance().font;
            String label = KveGuiStyle.truncate(font, getMessage().getString(), Math.max(1, Math.round((w - 4) / KveGuiStyle.uiTextScale())));
            KveGuiStyle.drawCenteredTextSafe(g, label, x + w / 2, y + (h - 4 - Math.round(8 * KveGuiStyle.uiTextScale())) / 2, text);
            if (selected) {
                g.renderOutline(x - 1, y - 1, w + 2, h + 2, KveGuiStyle.ACCENT_GOLD);
                g.renderOutline(x, y, w, h, KveGuiStyle.ACCENT_GOLD);
            } else if (isHoveredOrFocused()) {
                g.renderOutline(x, y, w, h, KveGuiStyle.TEXT_STRONG);
            }
        }
    }

    private boolean rowVisible(int y, int h) {
        return y + h > viewportTop && y < viewportBottom;
    }



    private String themeButtonLabel() {
        String custom = KveGuiStyle.customAccentHex();
        if (!custom.isEmpty()) return Lang.get("gui.kve.theme.btn", "#" + custom);
        var t = KveGuiStyle.currentTheme();
        String name = t.name().substring(0, 1) + t.name().substring(1).toLowerCase(java.util.Locale.ROOT);
        return Lang.get("gui.kve.theme.btn", name);
    }

    private void cycleTheme() {
        var themes = KveGuiStyle.Theme.values();
        var saved = com.kve.common.config.KVEConfig.savedAccentColors;
        int idx = 0;
        int savedIdx = saved.indexOf(KveGuiStyle.customAccentHex());
        if (savedIdx >= 0) {
            idx = themes.length + savedIdx;
        } else {
            for (int i = 0; i < themes.length; i++) if (themes[i] == KveGuiStyle.currentTheme()) idx = i;
        }
        applyThemeIndex((idx + 1) % (themes.length + saved.size()));
    }

    /** Index over themes, then saved custom colors (same order as the swatches). */
    private void applyThemeIndex(int nextIdx) {
        var themes = KveGuiStyle.Theme.values();
        var saved = com.kve.common.config.KVEConfig.savedAccentColors;
        if (nextIdx >= themes.length) {
            String hex = saved.get(nextIdx - themes.length);
            if (KveGuiStyle.applyCustomAccentColor(hex)) {
                com.kve.common.config.KVEConfig.customAccentColor = KveGuiStyle.customAccentHex();
                com.kve.common.config.KVEConfig.save();
            }
            refresh();
            return;
        }
        var next = themes[nextIdx];
        KveGuiStyle.applyTheme(next);
        com.kve.common.config.KVEConfig.theme = next.name().toLowerCase(java.util.Locale.ROOT);
        if (!KveGuiStyle.customAccentHex().isEmpty()) {
            KveGuiStyle.clearCustomAccentColor();
            com.kve.common.config.KVEConfig.customAccentColor = "";
        }
        com.kve.common.config.KVEConfig.save();
        refresh();
    }

    private void applyCustomColorField() {
        String raw = fCustomColor.getValue();
        if (!KveGuiStyle.applyCustomAccentColor(raw)) {
            flash(Lang.get("gui.kve.settings.custom_accent.invalid"));
            return;
        }
        com.kve.common.config.KVEConfig.customAccentColor = KveGuiStyle.customAccentHex();
        com.kve.common.config.KVEConfig.addSavedAccentColor(KveGuiStyle.customAccentHex());
        com.kve.common.config.KVEConfig.save();
        fCustomColor.setValue("#" + KveGuiStyle.customAccentHex());
        flash(Lang.get("gui.kve.settings.custom_accent.applied_saved"));
        refresh();
    }

    private void clearCustomColorField() {
        com.kve.common.config.KVEConfig.savedAccentColors.remove(KveGuiStyle.customAccentHex());
        KveGuiStyle.clearCustomAccentColor();
        com.kve.common.config.KVEConfig.customAccentColor = "";
        com.kve.common.config.KVEConfig.save();
        fCustomColor.setValue("");
        flash(Lang.get("gui.kve.settings.custom_accent.cleared"));
        refresh();
    }

    private void flash(String m) { flashMsg = m; flashAt = System.currentTimeMillis(); }

    private String uiScaleButtonLabel() {
        String mode = com.kve.common.config.KVEConfig.uiScale;
        String value = switch (mode == null ? "auto" : mode) {
            case "auto" -> Lang.get("gui.kve.settings.ui_scale.auto");
            case "game" -> Lang.get("gui.kve.settings.ui_scale.game");
            default -> mode + "x";
        };
        return Lang.get("gui.kve.settings.ui_scale", value);
    }

    private void cycleUiScale() {
        String[] modes = KveUiScale.MODES;
        int idx = java.util.Arrays.asList(modes).indexOf(com.kve.common.config.KVEConfig.uiScale);
        com.kve.common.config.KVEConfig.uiScale = modes[(idx + 1) % modes.length];
        com.kve.common.config.KVEConfig.save();
        KveUiScale.reapply();
        refresh();
    }

    private String textScaleButtonLabel() {
        int pct = Math.round(KveGuiStyle.uiTextScale() * 100f);
        return Lang.get("gui.kve.textscale.btn", pct);
    }

    private void cycleTextScale() {
        float current = KveGuiStyle.uiTextScale();
        int nearest = 0;
        float nearestDist = Float.MAX_VALUE;
        for (int i = 0; i < TEXT_SCALE_PRESETS.length; i++) {
            float dist = Math.abs(TEXT_SCALE_PRESETS[i] - current);
            if (dist < nearestDist) { nearestDist = dist; nearest = i; }
        }
        float next = TEXT_SCALE_PRESETS[(nearest + 1) % TEXT_SCALE_PRESETS.length];
        KveGuiStyle.setUiTextScale(next);
        com.kve.common.config.KVEConfig.uiTextScale = next;
        com.kve.common.config.KVEConfig.save();
        refresh();
    }

    private String hideInventoryButtonLabel() {
        boolean on = KveClientSettings.getOrDefault(KveClientSettings.HIDE_INVENTORY_BUTTON, false);
        return Lang.get("gui.kve.settings.hide_inventory_button") + ": "
                + Lang.get(on ? "gui.kve.item.fire_yes" : "gui.kve.item.fire_no");
    }

    private void toggleHideInventoryButton() {
        boolean current = KveClientSettings.getOrDefault(KveClientSettings.HIDE_INVENTORY_BUTTON, false);
        KveClientSettings.put(KveClientSettings.HIDE_INVENTORY_BUTTON, !current);
        refresh();
    }

    private String betaEventsLabel() {
        return Lang.get("gui.kve.settings.beta_events") + ": "
                + Lang.get(KveClientSettings.betaEventsEnabled() ? "gui.kve.item.fire_yes" : "gui.kve.item.fire_no");
    }

    private void toggleBetaEvents() {
        KveClientSettings.put(KveClientSettings.BETA_EVENTS, !KveClientSettings.betaEventsEnabled());
        if (minecraft != null && minecraft.screen instanceof com.kve.client.gui.studio.KveStudioShell shell) {
            shell.rebuildTabsForBeta();
        }
        refresh();
    }

    private String hideViewerButtonLabel() {
        boolean on = KveClientSettings.getOrDefault(KveClientSettings.HIDE_VIEWER_BUTTON, false);
        return Lang.get("gui.kve.settings.hide_viewer_button") + ": "
                + Lang.get(on ? "gui.kve.item.fire_yes" : "gui.kve.item.fire_no");
    }

    private void toggleHideViewerButton() {
        boolean current = KveClientSettings.getOrDefault(KveClientSettings.HIDE_VIEWER_BUTTON, false);
        KveClientSettings.put(KveClientSettings.HIDE_VIEWER_BUTTON, !current);
        refresh();
    }

    private String confirmDiscardsLabel() {
        boolean on = KveClientSettings.getOrDefault(KveClientSettings.CONFIRM_DISCARDS, false);
        return Lang.get("gui.kve.settings.confirm_discards") + ": "
                + Lang.get(on ? "gui.kve.item.fire_yes" : "gui.kve.item.fire_no");
    }

    private void toggleConfirmDiscards() {
        boolean current = KveClientSettings.getOrDefault(KveClientSettings.CONFIRM_DISCARDS, false);
        KveClientSettings.put(KveClientSettings.CONFIRM_DISCARDS, !current);
        refresh();
    }

    private String powerSaverLabel() {
        boolean on = KveClientSettings.getOrDefault(KveClientSettings.EDITOR_POWER_SAVER, true);
        return Lang.get("gui.kve.settings.power_saver") + ": " + Lang.get(on ? "gui.kve.item.fire_yes" : "gui.kve.item.fire_no");
    }

    private void togglePowerSaver() {
        boolean on = KveClientSettings.getOrDefault(KveClientSettings.EDITOR_POWER_SAVER, true);
        KveClientSettings.put(KveClientSettings.EDITOR_POWER_SAVER, !on);
        refresh();
    }

    private String fpsLimitLabel() {
        boolean on = KveClientSettings.getOrDefault(KveClientSettings.EDITOR_FPS_LIMIT, true);
        return Lang.get("gui.kve.settings.fps_limit", KveGuiStyle.EDITOR_FPS_CAP) + ": " + Lang.get(on ? "gui.kve.item.fire_yes" : "gui.kve.item.fire_no");
    }

    private void toggleFpsLimit() {
        boolean on = KveClientSettings.getOrDefault(KveClientSettings.EDITOR_FPS_LIMIT, true);
        KveClientSettings.put(KveClientSettings.EDITOR_FPS_LIMIT, !on);
        refresh();
    }

    private String autoReloadLabel() {
        boolean on = KveClientSettings.getOrDefault(KveClientSettings.AUTO_RELOAD, false);
        return Lang.get("gui.kve.settings.auto_reload") + ": "
                + Lang.get(on ? "gui.kve.item.fire_yes" : "gui.kve.item.fire_no");
    }

    private void toggleAutoReload() {
        boolean current = KveClientSettings.getOrDefault(KveClientSettings.AUTO_RELOAD, false);
        KveClientSettings.put(KveClientSettings.AUTO_RELOAD, !current);
        refresh();
    }

    private String showWasHintLabel() {
        boolean on = KveClientSettings.getOrDefault(KveClientSettings.SHOW_WAS_HINT, true);
        return Lang.get("gui.kve.settings.was_hint") + ": "
                + Lang.get(on ? "gui.kve.item.fire_yes" : "gui.kve.item.fire_no");
    }

    private void toggleShowWasHint() {
        boolean current = KveClientSettings.getOrDefault(KveClientSettings.SHOW_WAS_HINT, true);
        KveClientSettings.put(KveClientSettings.SHOW_WAS_HINT, !current);
        refresh();
    }

    private String inlineIconsLabel() {
        boolean on = KveClientSettings.getOrDefault(KveClientSettings.INLINE_ICONS, true);
        return Lang.get("gui.kve.settings.inline_icons") + ": "
                + Lang.get(on ? "gui.kve.item.fire_yes" : "gui.kve.item.fire_no");
    }

    private void toggleInlineIcons() {
        boolean current = KveClientSettings.getOrDefault(KveClientSettings.INLINE_ICONS, true);
        KveClientSettings.put(KveClientSettings.INLINE_ICONS, !current);
        refresh();
    }

    private String reviewBeforeApplyLabel() {
        boolean on = KveClientSettings.getOrDefault(KveClientSettings.REVIEW_BEFORE_APPLY, false);
        return Lang.get("gui.kve.settings.review_before_apply") + ": "
                + Lang.get(on ? "gui.kve.item.fire_yes" : "gui.kve.item.fire_no");
    }

    private void toggleReviewBeforeApply() {
        boolean current = KveClientSettings.getOrDefault(KveClientSettings.REVIEW_BEFORE_APPLY, false);
        KveClientSettings.put(KveClientSettings.REVIEW_BEFORE_APPLY, !current);
        refresh();
    }

    @Override
    public void onClose() {
        if (hosted && onCerrarHosted != null) { onCerrarHosted.run(); return; }
        minecraft.setScreen(parent);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        if (hosted) {
            int wantW = Math.max(W, hostedW);
            int wantH = hostedH;
            int wantCx = hostedX, wantCy = hostedY;
            if (wantW != winW || wantH != windowH || wantCx != cx || wantCy != cy) refresh();
        }
        if (!hosted) renderTransparentBackground(g);
        KveGuiStyle.drawWindow(g, cx, cy, winW, windowH, Lang.get("gui.kve.settings.title"));
        if (rowVisible(headerAppearanceY, SECTION_HEADER_H))
            KveGuiStyle.drawTextSafe(g, Lang.get("gui.kve.settings.section.appearance"), cx + 8, headerAppearanceY, winW - 16, KveGuiStyle.ACCENT_GOLD);
        if (rowVisible(headerWorkflowY, SECTION_HEADER_H))
            KveGuiStyle.drawTextSafe(g, Lang.get("gui.kve.settings.section.workflow"), cx + 8, headerWorkflowY, winW - 16, KveGuiStyle.ACCENT_GOLD);
        if (rowVisible(headerBetaY, SECTION_HEADER_H))
            KveGuiStyle.drawTextSafe(g, Lang.get("gui.kve.settings.section.beta"), cx + 8, headerBetaY, winW - 16, KveGuiStyle.ACCENT_GOLD);
        if (rowVisible(headerKeybindsY, SECTION_HEADER_H))
            KveGuiStyle.drawTextSafe(g, Lang.get("gui.kve.settings.section.keybinds"), cx + 8, headerKeybindsY, winW - 16, KveGuiStyle.ACCENT_GOLD);
        for (Object[] rl : rowLabels) {
            int ry = (int) rl[2];
            if (rowVisible(ry, ROW_H)) KveGuiStyle.drawTextSafe(g, (String) rl[0], (int) rl[1], ry + (ROW_H - 8) / 2,
                    Math.min(150, winW / 3) - 6, KveGuiStyle.TEXT_LABEL);
        }
        KveGuiStyle.renderWidgets(this, g, mx, my, pt);
        if (contentScrollBar != null) contentScrollBar.render(g, mx, my);
        if (flashAt > 0 && System.currentTimeMillis() - flashAt < 5000 && rowVisible(customColorRowY, ROW_H))
            KveGuiStyle.drawTextSafe(g, flashMsg, cx + 8, customColorRowY + ROW_H + 2, winW - 16, KveGuiStyle.TEXT_OK);
    }

    /**
     * Configurable keybinds: while {@link #capturingAction} is not null, THIS screen takes the NEXT key as
     * the new binding for that action instead of passing it to the widgets/ESC. Any key (ESC included)
     * during capture becomes the binding and ends the capture; the player can click the row again to
     * retry.
     */
    @Override
    public boolean keyPressed(int key, int scancode, int mods) {
        if (capturingAction != null) {
            capturingAction.rebind(key, mods);
            KveShellKeybinds.saveToConfig();
            com.kve.common.config.KVEConfig.save();
            capturingAction = null;
            refresh();
            return true;
        }
        return super.keyPressed(key, scancode, mods);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (contentScrollBar != null && contentScrollBar.mouseClicked(mx, my, button)) {
            refresh();
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    /** KveStudioTab requires an explicit mouseDragged() (the default inherited from Screen is not enough) - see KveStudioTab#mouseDragged(). */
    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (contentScrollBar != null && contentScrollBar.mouseDragged(mx, my, button, dx, dy)) {
            refresh();
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (contentScrollBar != null) contentScrollBar.mouseReleased(mx, my, button);
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double delta) {
        if (contentScrollBar != null) {
            contentScrollBar.scrollBy(-(int) Math.signum(delta) * ROW_STEP);
            refresh();
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, delta);
    }

    private void resetKeybinds() {
        for (KveShellKeybinds.Action a : KveShellKeybinds.Action.values()) a.resetToDefault();
        KveShellKeybinds.saveToConfig();
        com.kve.common.config.KVEConfig.save();
        flash(Lang.get("gui.kve.studio.keybind.reset_all.done"));
        refresh();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
