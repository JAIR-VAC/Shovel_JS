package com.kve.integration.viewer;

import com.kve.CraftEditorMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.resources.ResourceLocation;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;

/**
 * "Open in Shovel JS" button on EMI's recipe screen.
 * <p>
 * Doesn't use {@code EmiRecipeDecorator}: EMI only draws decorators with the {@code show-recipe-decorators}
 * option, which defaults to "development environment", i.e. off for players. Instead the visible recipes
 * of {@code RecipeScreen} are read via reflection (their coordinates are absolute) and the button is
 * drawn next to each; click and tooltip are handled by {@link KveViewerOverlay} with the same screen
 * events as JEI.
 * <p>
 * If another EMI version renames these internals, the button just stops showing (logged once) instead of
 * breaking the screen.
 */
final class EmiRecipeScreenCompat {

    private EmiRecipeScreenCompat() {}

    private static final String RECIPE_SCREEN = "dev.emi.emi.screen.RecipeScreen";

    private static boolean disabled;
    private static Field currentPage;
    private static Field groupRecipe;
    private static Method groupX, groupY, recipeId;

    static void drawButtons(Screen screen, GuiGraphics g, int mx, int my) {
        if (disabled || screen == null || !RECIPE_SCREEN.equals(screen.getClass().getName())) return;
        try {
            if (currentPage == null) resolve(screen.getClass());
            List<?> groups = (List<?>) currentPage.get(screen);
            if (groups == null) return;
            for (Object group : groups) {
                Object recipe = groupRecipe.get(group);
                if (recipe == null) continue;
                if (!(recipeId.invoke(recipe) instanceof ResourceLocation id) || !KveViewerOverlay.isEditable(id)) continue;
                int x = (int) groupX.invoke(group) + KveViewerOverlay.BTN_X;
                int y = (int) groupY.invoke(group) + KveViewerOverlay.BTN_Y;
                boolean hovered = mx >= x && mx < x + KveViewerOverlay.BTN_W && my >= y && my < y + KveViewerOverlay.BTN_H;
                KveViewerOverlay.drawButton(g, x, y, hovered);
                KveViewerOverlay.recordHit(x, y, id);
            }
        } catch (Throwable t) {
            disabled = true;
            CraftEditorMod.LOGGER.warn("[Shovel JS] Boton de EMI desactivado: esta version de EMI no expone lo esperado ({})", t.toString());
        }
    }

    private static void resolve(Class<?> screenClass) throws ReflectiveOperationException {
        ClassLoader loader = screenClass.getClassLoader();
        currentPage = screenClass.getDeclaredField("currentPage");
        currentPage.setAccessible(true);
        Class<?> widgetGroup = Class.forName("dev.emi.emi.screen.WidgetGroup", false, loader);
        groupRecipe = widgetGroup.getField("recipe");
        groupX = widgetGroup.getMethod("x");
        groupY = widgetGroup.getMethod("y");
        recipeId = Class.forName("dev.emi.emi.api.recipe.EmiRecipe", false, loader).getMethod("getId");
    }
}
