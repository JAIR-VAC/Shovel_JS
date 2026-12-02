package com.kve.common.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/** Recipe editor helpers with no screen code: material cost, suggested id, reverse recipe and furnace variants. */
public final class RecipeHelpers {
    private RecipeHelpers() {}

    /** Ingredient key for the summary: "#tag" or item id. */
    public static String ingredientKey(ItemStack s) {
        String tag = TagIngredient.tagOf(s);
        if (tag != null) return "#" + tag;
        ResourceLocation k = BuiltInRegistries.ITEM.getKey(s.getItem());
        return k == null ? "?" : k.toString();
    }

    /** How many of each ingredient the recipe needs, in order of appearance. */
    public static Map<String, Integer> cost(List<ItemStack> ingredients) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (ItemStack s : ingredients) {
            if (s == null || s.isEmpty()) continue;
            out.merge(ingredientKey(s), Math.max(1, s.getCount()), Integer::sum);
        }
        return out;
    }

    /** "4× iron_ingot, 1× #forge:rods": no minecraft namespace so it fits on one line. */
    public static String describeCost(Map<String, Integer> cost) {
        List<String> parts = new ArrayList<>();
        cost.forEach((k, n) -> parts.add(n + "× " + (k.startsWith("minecraft:") ? k.substring(10) : k)));
        return String.join(", ", parts);
    }

    /** Readable id from the result ("create:brass_ingot" -> "brass_ingot"), with a _2, _3... suffix if taken, so the script and JEI show which recipe it is. */
    public static String suggestId(String outputId, Predicate<String> inUse) {
        String base = outputId == null || outputId.isBlank() ? "recipe"
                : outputId.substring(outputId.indexOf(':') + 1).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_./-]", "_");
        String id = base;
        for (int n = 2; inUse.test(id); n++) id = base + "_" + n;
        return id;
    }

    /**
     * The recipe that undoes this one: if every ingredient is the SAME item (typical storage block: 9 ingots
     * -> 1 block) and the output is 1, returns a shapeless draft "output -> N ingredients". null otherwise
     * (mixed items, tags, or multiple output).
     */
    public static RecipeData reverseOf(RecipeData d) {
        if (d.output == null || d.output.isEmpty() || d.output.getCount() != 1) return null;
        List<ItemStack> ings = new ArrayList<>();
        if (d.type == RecipeData.RecipeType.VANILLA_SHAPED) ings.addAll(d.ingredients);
        else if (d.type == RecipeData.RecipeType.VANILLA_SHAPELESS) ings.addAll(d.shapelessIngredients);
        else return null;
        ItemStack first = null;
        int count = 0;
        for (ItemStack s : ings) {
            if (s == null || s.isEmpty()) continue;
            if (TagIngredient.isTag(s)) return null;
            if (first == null) first = s;
            else if (!ItemStack.isSameItemSameComponents(first, s)) return null;
            count++;
        }
        if (first == null || count < 2 || count > 64) return null;
        RecipeData r = new RecipeData();
        r.type = RecipeData.RecipeType.VANILLA_SHAPELESS;
        r.shapelessIngredients = new ArrayList<>(List.of(d.output.copyWithCount(1)));
        r.output = first.copyWithCount(count);
        r.category = d.category;
        return r;
    }

    /** Vanilla cooking types and their default time (ticks), as in the vanilla recipes. */
    public static final Map<String, Integer> COOKING_TYPES = new LinkedHashMap<>();
    static {
        COOKING_TYPES.put("minecraft:smelting", 200);
        COOKING_TYPES.put("minecraft:blasting", 100);
        COOKING_TYPES.put("minecraft:smoking", 100);
        COOKING_TYPES.put("minecraft:campfire_cooking", 600);
    }

    public static boolean isCooking(RecipeData d) {
        return d.type == RecipeData.RecipeType.CUSTOM_JSON && d.customTypeId != null && COOKING_TYPES.containsKey(d.customTypeId);
    }

    /**
     * Copy of a furnace recipe for another cooking type, with {@code cookingtime} scaled in the same ratio
     * as vanilla (the blast furnace takes half). Experience and the rest of the extra JSON are kept. null
     * if {@code d} isn't a cooking recipe or is already that type.
     */
    public static RecipeData cookingVariant(RecipeData d, String targetType) {
        if (!isCooking(d) || !COOKING_TYPES.containsKey(targetType) || targetType.equals(d.customTypeId)) return null;
        JsonObject extra = new JsonObject();
        if (d.customExtraJson != null && !d.customExtraJson.isBlank()) {
            String raw = d.customExtraJson.trim();
            try {
                extra = JsonParser.parseString(raw.startsWith("{") ? raw : "{" + raw + "}").getAsJsonObject();
            } catch (Exception ex) {
                return null;
            }
        }
        int srcDefault = COOKING_TYPES.get(d.customTypeId);
        int dstDefault = COOKING_TYPES.get(targetType);
        int srcTime = extra.has("cookingtime") ? extra.get("cookingtime").getAsInt() : srcDefault;
        extra.addProperty("cookingtime", Math.max(1, Math.round(srcTime * (float) dstDefault / srcDefault)));
        RecipeData r = new RecipeData();
        r.type = RecipeData.RecipeType.CUSTOM_JSON;
        r.customTypeId = targetType;
        r.customExtraJson = extra.toString();
        r.shapelessIngredients = new ArrayList<>();
        for (ItemStack s : d.shapelessIngredients) r.shapelessIngredients.add(s.copy());
        r.output = d.output.copy();
        r.category = d.category;
        return r;
    }
}
