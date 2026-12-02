package com.kve.integration.viewer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.bus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public final class KveViewerOverlay {

    private KveViewerOverlay() {}

    /** Button size and position relative to the recipe's top-left corner: on the left, outside, top-aligned. */
    public static final int BTN_W = 14, BTN_H = 14;
    public static final int BTN_X = -BTN_W - 2, BTN_Y = 0;

    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath("shovel_js", "textures/gui/shovel_14.png");

    private record Hit(Screen screen, int x, int y, ResourceLocation recipeId) {}

    private static final List<Hit> hits = new ArrayList<>();

    /** Drawing shared by JEI and EMI, in the coordinates the caller already has applied. */
    public static void drawButton(GuiGraphics g, int x, int y, boolean hovered) {
        g.blit(ICON, x, y, BTN_W, BTN_H, 0, 0, 14, 14, 14, 14);
        if (hovered) g.fill(x + 2, y + 2, x + BTN_W - 2, y + BTN_H - 2, 0x38FFFFFF);
    }

    /** True if the recipe exists in the client's RecipeManager; {@link RecipeEditorBridge} can't open anything else (EMI synthetic ids, JEI "info" recipes, etc.). */
    public static boolean isEditable(ResourceLocation recipeId) {
        if (com.kve.client.gui.settings.KveClientSettings.getOrDefault(com.kve.client.gui.settings.KveClientSettings.HIDE_VIEWER_BUTTON, false)) return false;
        Minecraft mc = Minecraft.getInstance();
        return recipeId != null && mc.level != null && mc.level.getRecipeManager().byKey(recipeId).isPresent();
    }

    /** Called by the JEI and EMI buttons while drawing: stores where the button ended up on screen for {@link #onClick()}. */
    public static void recordHit(int screenX, int screenY, ResourceLocation recipeId) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen != null) hits.add(new Hit(screen, screenX, screenY, recipeId));
    }

    @SubscribeEvent
    public static void onRenderPre(ScreenEvent.Render.Pre event) {
        hits.clear();
    }

    /** Button tooltip text, shared by JEI and EMI. */
    public static net.minecraft.network.chat.Component tooltip() {
        return com.kve.common.Lang.c("gui.kve.viewer.open_tooltip");
    }

    /** Button tooltip. JEI decorators have no tooltip hook and EMI doesn't pass the mouse to widgets outside the recipe rectangle, so it's drawn after the screen using the position {@link #recordHit} stores for the click. */
    @SubscribeEvent
    public static void onRenderPost(ScreenEvent.Render.Post event) {
        Screen screen = event.getScreen();
        int mx = event.getMouseX(), my = event.getMouseY();
        EmiRecipeScreenCompat.drawButtons(screen, event.getGuiGraphics(), mx, my);
        if (hits.isEmpty()) return;
        for (Hit h : hits) {
            if (h.screen() != screen) continue;
            if (mx >= h.x() && mx < h.x() + BTN_W && my >= h.y() && my < h.y() + BTN_H) {
                event.getGuiGraphics().renderTooltip(Minecraft.getInstance().font, tooltip(), mx, my);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (hits.isEmpty() || event.getButton() != 0) return;
        Screen screen = event.getScreen();
        double mx = event.getMouseX(), my = event.getMouseY();
        for (Hit h : hits) {
            if (h.screen() != screen) continue;
            if (mx >= h.x() && mx < h.x() + BTN_W && my >= h.y() && my < h.y() + BTN_H) {
                RecipeEditorBridge.openRecipeInEditor(h.recipeId(), screen);
                event.setCanceled(true);
                return;
            }
        }
    }
}
