package com.kve.common.recipe;

import com.kve.common.kubejs.KubeJSExporter;
import com.kve.common.recipetype.RecipeTypeDescriptorRegistry;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.Locale;

public final class RecipeGridRules {
    private RecipeGridRules() {}

    /** Cap for the manual "+/-" resize, same as EC_TABLE ULTIMATE (9x9). */
    public static final int MANUAL_GRID_MIN = 1;
    public static final int MANUAL_GRID_MAX = 9;

    public static boolean isCustomMod(RecipeData.RecipeType t) { return t == RecipeData.RecipeType.CUSTOM_JSON; }

    public static boolean isCombo(RecipeData.RecipeType t) { return t == RecipeData.RecipeType.EC_COMBINATION; }

    public static boolean isEcTableType(RecipeData.RecipeType t) {
        return t == RecipeData.RecipeType.EC_TABLE_SHAPED || t == RecipeData.RecipeType.EC_TABLE_SHAPELESS;
    }

    public static boolean isEcType(RecipeData.RecipeType t) {
        return t == RecipeData.RecipeType.EC_TABLE_SHAPED
            || t == RecipeData.RecipeType.EC_TABLE_SHAPELESS
            || t == RecipeData.RecipeType.EC_ENDER_SHAPED
            || t == RecipeData.RecipeType.EC_ENDER_SHAPELESS
            || t == RecipeData.RecipeType.EC_FLUX_SHAPED
            || t == RecipeData.RecipeType.EC_FLUX_SHAPELESS
            || t == RecipeData.RecipeType.EC_COMBINATION;
    }

    /**
     * CUSTOM_JSON types whose cells are POSITIONAL (smithing: template/base/addition;
     * create:mechanical_crafting and twilightforest:uncrafting: pattern/key). Saving them as shapeless would
     * compact the empty cells and move items around on reopen. The list lives in
     * {@link KubeJSExporter#isPositionalCustomType()} (shared with validation).
     */
    public static boolean isPositionalCustomJson(RecipeData.RecipeType t, String customTypeId) {
        if (t != RecipeData.RecipeType.CUSTOM_JSON) return false;
        return KubeJSExporter.isPositionalCustomType(lower(customTypeId));
    }

    public static boolean isShapeless(RecipeData.RecipeType t, String customTypeId) {
        return t == RecipeData.RecipeType.VANILLA_SHAPELESS
            || t == RecipeData.RecipeType.EC_TABLE_SHAPELESS
            || t == RecipeData.RecipeType.EC_ENDER_SHAPELESS
            || t == RecipeData.RecipeType.EC_FLUX_SHAPELESS
            || (t == RecipeData.RecipeType.CUSTOM_JSON && !isPositionalCustomJson(t, customTypeId));
    }

    public static int[] fixedCustomDims(String customTypeId) {
        var descriptor = RecipeTypeDescriptorRegistry.find(customTypeId);
        if (descriptor.isPresent() && descriptor.get().hasCustomGrid()) {
            return new int[]{descriptor.get().gridWidth, descriptor.get().gridHeight};
        }
        String t = lower(customTypeId);
        if (t.contains("stonecutting")) return new int[]{1, 1};
        if (t.contains("smelting") || t.contains("blasting")
                || t.contains("smoking") || t.contains("campfire")) return new int[]{1, 1};
        if (t.contains("smithing")) return new int[]{3, 1};
        return null;
    }

    /** CUSTOM_JSON without a fixed size (e.g. create:mechanical_crafting, up to 9x9): shows the row/column +/- buttons. */
    public static boolean isVariableGridCustomJson(RecipeData.RecipeType t, String customTypeId) {
        return t == RecipeData.RecipeType.CUSTOM_JSON && fixedCustomDims(customTypeId) == null;
    }

    public static int[] dims(RecipeData.RecipeType type, RecipeData.ECTableTier tier, String customTypeId,
                             RecipeData editing, int maxCols) {
        return switch (type) {
            case VANILLA_SHAPED, VANILLA_SHAPELESS -> new int[]{3, 3};
            case EC_TABLE_SHAPED, EC_TABLE_SHAPELESS -> switch (tier) {
                case BASIC    -> new int[]{3, 3};
                case ADVANCED -> new int[]{5, 5};
                case ELITE    -> new int[]{7, 7};
                case ULTIMATE -> new int[]{9, 9};
            };
            case EC_ENDER_SHAPED, EC_ENDER_SHAPELESS,
                 EC_FLUX_SHAPED,  EC_FLUX_SHAPELESS -> new int[]{3, 3};
            case EC_COMBINATION -> new int[]{0, 0};
            case CUSTOM_JSON -> customJsonDims(customTypeId, editing, maxCols);
            // CUSTOM_MACHINE is edited in MachineRecipeEditScreen, never in this grid.
            case CUSTOM_MACHINE -> new int[]{0, 0};
        };
    }

    static int[] customJsonDims(String customTypeId, RecipeData editing, int maxCols) {
        int[] fixed = fixedCustomDims(customTypeId);
        if (fixed != null) return fixed;
        int[] hint = existingRecipeGridHint(customTypeId, KubeJSExporter.getAddedRecipes(), editing, maxCols);
        return hint != null ? hint : new int[]{3, 3};
    }

    /**
     * Shape of the first saved CUSTOM_JSON recipe of the same type: shaped (detected by non-empty
     * {@code ingredients}; gridWidth/gridHeight alone don't work, RecipeData sets them to 3/3 even for
     * shapeless) or shapeless with more than 9 ingredients. null if there is none.
     */
    public static int[] existingRecipeGridHint(String customTypeId, Iterable<RecipeData> recipes,
                                               RecipeData exclude, int maxCols) {
        if (customTypeId == null || customTypeId.isBlank()) return null;
        for (RecipeData r : recipes) {
            if (r == exclude) continue;
            if (r.type != RecipeData.RecipeType.CUSTOM_JSON) continue;
            if (!customTypeId.equals(r.customTypeId)) continue;
            if (r.ingredients != null && !r.ingredients.isEmpty() && r.gridWidth > 0 && r.gridHeight > 0) {
                return new int[]{r.gridWidth, r.gridHeight};
            }
            if (r.shapelessIngredients != null && r.shapelessIngredients.size() > 9) {
                return shapelessGridDims(r.shapelessIngredients.size(), maxCols);
            }
        }
        return null;
    }

    public static int[] shapelessGridDims(int count, int maxCols) {
        if (count <= maxCols) return new int[]{count, 1};
        int cols = Math.max(1, maxCols);
        int rows = (count + cols - 1) / cols;
        return new int[]{cols, rows};
    }

    /** Manual +/- resize that keeps content by row/column. Returns null if shrinking would cut off a cell with an item (items are never lost silently). Sizes are clamped to 1..9. */
    public static ItemStack[] resizeGrid(ItemStack[] slots, int oldW, int oldH, int newW, int newH) {
        newW = clampManual(newW);
        newH = clampManual(newH);
        if (newW < oldW || newH < oldH) {
            for (int row = 0; row < oldH; row++) {
                for (int col = 0; col < oldW; col++) {
                    boolean outside = col >= newW || row >= newH;
                    if (outside && !slots[row * oldW + col].isEmpty()) return null;
                }
            }
        }
        ItemStack[] out = new ItemStack[Math.max(1, newW * newH)];
        Arrays.fill(out, ItemStack.EMPTY);
        for (int row = 0; row < Math.min(oldH, newH); row++) {
            for (int col = 0; col < Math.min(oldW, newW); col++) {
                out[row * newW + col] = slots[row * oldW + col];
            }
        }
        return out;
    }

    /**
     * The editor grid as a vanilla crafting table's 3x3, to look for conflicts with existing recipes
     * (RecipeConflictFinder): shaped keeps row/column, shapeless is compacted in order. Counts set to 1.
     * null if it isn't vanilla crafting or the grid is larger than 3x3.
     */
    public static java.util.List<ItemStack> craftingGrid9(RecipeData.RecipeType type, ItemStack[] slots, int w, int h) {
        if (type != RecipeData.RecipeType.VANILLA_SHAPED && type != RecipeData.RecipeType.VANILLA_SHAPELESS) return null;
        if (w > 3 || h > 3) return null;
        java.util.List<ItemStack> grid9 = new java.util.ArrayList<>();
        for (int i = 0; i < 9; i++) grid9.add(ItemStack.EMPTY);
        if (type == RecipeData.RecipeType.VANILLA_SHAPED) {
            for (int r = 0; r < h; r++)
                for (int c = 0; c < w; c++) {
                    ItemStack st = slots[r * w + c];
                    if (st != null && !st.isEmpty()) grid9.set(r * 3 + c, st.copyWithCount(1));
                }
        } else {
            int k = 0;
            for (ItemStack st : slots) if (st != null && !st.isEmpty() && k < 9) grid9.set(k++, st.copyWithCount(1));
        }
        return grid9;
    }

    public static int clampManual(int v) {
        return Math.max(MANUAL_GRID_MIN, Math.min(MANUAL_GRID_MAX, v));
    }

    /**
     * True if an already SAVED recipe should open in MachineRecipeEditScreen (typed slots / ritual view)
     * instead of the plain grid: its type has a slotLayout. This also covers recipes whose type gained a
     * slotLayout after they were saved (e.g. goety:ritual).
     */
    public static boolean shouldRouteToMachineEditor(RecipeData d) {
        if (d.type == RecipeData.RecipeType.CUSTOM_MACHINE) return false;
        if (d.customTypeId == null || d.customTypeId.isBlank()) return false;
        var found = RecipeTypeDescriptorRegistry.find(d.customTypeId);
        return found.isPresent() && found.get().hasSlotLayout();
    }

    /**
     * One-time conversion for {@link #shouldRouteToMachineEditor()}: flattens the grid and outputs into
     * machineInputs/machineOutputs (row by row, no gaps) so the machine editor shows what the player had
     * entered. Mutates {@code d}. Doesn't run if machine data already exists; assignment to named slots
     * isn't guaranteed.
     */
    public static void migrateForMachineEditor(RecipeData d) {
        if (!d.machineInputs.isEmpty() || !d.machineOutputs.isEmpty()) return;
        for (ItemStack s : d.ingredients) addMachineSlot(d.machineInputs, s);
        for (ItemStack s : d.shapelessIngredients) addMachineSlot(d.machineInputs, s);
        addMachineSlot(d.machineOutputs, d.output);
        addMachineSlot(d.machineOutputs, d.secondaryOutput);
    }

    private static void addMachineSlot(java.util.List<RecipeData.MachineSlot> into, ItemStack s) {
        if (s == null || s.isEmpty()) return;
        RecipeData.MachineSlot slot = new RecipeData.MachineSlot();
        String tag = TagIngredient.tagOf(s);
        if (tag != null) {
            slot.type = RecipeData.MachineSlotType.TAG;
            slot.tagId = tag;
            slot.tagCount = Math.max(1, s.getCount());
        } else {
            slot.item = s.copy();
        }
        into.add(slot);
    }

    private static String lower(String s) {
        return s == null ? "" : s.toLowerCase(Locale.ROOT);
    }
}
