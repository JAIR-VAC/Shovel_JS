package com.kve.client.gui;

import com.kve.common.config.KVEConfig;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Own GUI scale for Shovel JS screens. The editors need {@link #MIN_W}x{@link #MIN_H} GUI units; at a
 * high game scale (Auto at 1080p gives 480x270) they don't fit. While a mod screen is open, the
 * largest scale that doesn't exceed the player's and fits the whole interface is used; on leaving,
 * the player's comes back.
 * <p>
 * Applied when the screen opens ({@link ScreenEvent.Opening}, before its init) and corrected on tick
 * if the window was resized (that path restores the game scale without firing any event).
 */
@OnlyIn(Dist.CLIENT)
public final class KveUiScale {

    private KveUiScale() {}

    /** Minimum area in GUI units the Studio and the large editors need. */
    public static final int MIN_W = 640, MIN_H = 340;

    /** Option values: "auto", "game" or a fixed scale "1".."4". */
    public static final String[] MODES = {"auto", "game", "1", "2", "3", "4"};

    private static boolean applied;

    public static boolean isKveScreen(Screen s) {
        return s != null && s.getClass().getName().startsWith("com.kve.");
    }

    private static int playerScale(Minecraft mc) {
        return mc.getWindow().calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode());
    }

    /** The scale mod screens get with the current option and window. */
    public static int desiredScale(Minecraft mc) {
        Window win = mc.getWindow();
        int player = playerScale(mc);
        String mode = KVEConfig.uiScale == null ? "auto" : KVEConfig.uiScale;
        switch (mode) {
            case "game":
                return player;
            case "auto": {
                int s = player;
                while (s > 1 && (win.getWidth() / (double) s < MIN_W || win.getHeight() / (double) s < MIN_H)) s--;
                return s;
            }
            default:
                try { return win.calculateScale(Integer.parseInt(mode), mc.isEnforceUnicode()); }
                catch (NumberFormatException e) { return player; }
        }
    }

    private static void setScale(Minecraft mc, int scale) {
        Window win = mc.getWindow();
        if ((int) win.getGuiScale() == scale) return;
        win.setGuiScale(scale);
    }

    private static void restore(Minecraft mc) {
        if (!applied) return;
        applied = false;
        setScale(mc, playerScale(mc));
    }

    @SubscribeEvent
    public static void onOpening(ScreenEvent.Opening event) {
        Minecraft mc = Minecraft.getInstance();
        if (isKveScreen(event.getNewScreen())) {
            setScale(mc, desiredScale(mc));
            applied = true;
        } else {
            restore(mc);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        Screen s = mc.screen;
        if (!isKveScreen(s)) { restore(mc); return; }
        int want = desiredScale(mc);
        if ((int) mc.getWindow().getGuiScale() != want) {
            setScale(mc, want);
            applied = true;
            s.resize(mc, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
        }
    }

    /** After changing the option in Settings: rebuilds the open screen with the new scale. */
    public static void reapply() {
        Minecraft mc = Minecraft.getInstance();
        if (!isKveScreen(mc.screen)) return;
        setScale(mc, desiredScale(mc));
        applied = true;
        mc.screen.resize(mc, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
    }
}
