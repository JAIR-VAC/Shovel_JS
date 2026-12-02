package com.kve.client.gui;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * Tooltips at the end of the frame on mod screens, as vanilla does. While a mod screen draws,
 * {@code GuiGraphicsTooltipScaleMixin} stores each tooltip instead of drawing it, and they are all
 * drawn here after the screen, on top of tabs, bars and buttons.
 */
@OnlyIn(Dist.CLIENT)
public final class KveTooltipDefer {

    private KveTooltipDefer() {}

    private static boolean deferring;
    private static final List<Runnable> PENDING = new ArrayList<>();

    /** true while a mod screen is drawing: the tooltip is stored instead of drawn right away. */
    public static boolean isDeferring() { return deferring; }

    public static void defer(Runnable draw) { PENDING.add(draw); }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRenderPre(ScreenEvent.Render.Pre event) {
        PENDING.clear();
        deferring = event.getScreen() != null && event.getScreen().getClass().getName().startsWith("com.kve.");
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRenderPost(ScreenEvent.Render.Post event) {
        deferring = false;
        if (PENDING.isEmpty()) return;
        List<Runnable> draw = new ArrayList<>(PENDING);
        PENDING.clear();
        for (Runnable r : draw) {
            try { r.run(); } catch (RuntimeException ignored) {}
        }
    }
}
