package com.kve.common.kubejs;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.kve.CraftEditorMod;
import com.kve.common.recipe.RecipeData;
import com.kve.common.recipetype.RecipeTypeDescriptor;
import com.kve.common.recipetype.RecipeTypeDescriptorRegistry;
import com.kve.common.util.SafeFiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;

/**
 * Crumble Horn y Transformation Powder de Twilight Forest. En 1.21.1 no son recetas sino
 * data maps de NeoForge: {@code data/twilightforest/data_maps/block/crumble_horn.json}
 * ({@code crumble_to}, {@code crumble_chance}) y
 * {@code data/twilightforest/data_maps/entity_type/transformation_powder.json} ({@code transform_to}).
 * Los data maps de varios datapacks se combinan, así que estas entradas se suman a las del mod.
 */
public final class TwilightDataMapExporter {
    private TwilightDataMapExporter() {}

    public static final String CRUMBLE = "twilightforest:crumble_horn";
    public static final String TRANSFORM = "twilightforest:transformation_powder";

    public static boolean handles(RecipeData r) {
        return r != null && (CRUMBLE.equals(r.customTypeId) || TRANSFORM.equals(r.customTypeId));
    }

    static Path file(String type) {
        return CRUMBLE.equals(type)
                ? Paths.get("kubejs", "data", "twilightforest", "data_maps", "block", "crumble_horn.json")
                : Paths.get("kubejs", "data", "twilightforest", "data_maps", "entity_type", "transformation_powder.json");
    }

    private static RawJsonTemplate.Result render(RecipeData r) {
        Optional<RecipeTypeDescriptor> d = RecipeTypeDescriptorRegistry.find(r.customTypeId);
        if (d.isEmpty() || !d.get().hasRawJson()) return null;
        return RawJsonTemplate.render(r, d.get());
    }

    private static String str(JsonObject o, String k) {
        JsonElement e = o.get(k);
        return e == null || !e.isJsonPrimitive() ? "" : e.getAsString();
    }

    static String jsComment(RecipeData r) {
        RawJsonTemplate.Result res = render(r);
        if (res == null || !res.ok()) {
            String why = res == null ? "tipo desconocido" : String.join(", ", res.missing);
            return "  // ==== NO EXPORTADO: " + r.recipeId + " [" + r.customTypeId + "] - faltan: " + why + "\n";
        }
        return "  // " + r.recipeId + " [" + r.customTypeId + "] " + str(res.json, "from") + " -> " + str(res.json, "to") + "\n"
                + "  // -> se escribe en " + file(r.customTypeId).toString().replace('\\', '/')
                + " (data map de Twilight Forest; se aplica con /reload)\n";
    }

    static JsonObject buildJson(String type, List<RecipeData> recipes) {
        JsonObject values = new JsonObject();
        for (RecipeData r : recipes) {
            if (r == null || !type.equals(r.customTypeId) || !r.enabled) continue;
            RawJsonTemplate.Result res = render(r);
            if (res == null || !res.ok()) continue;
            String from = str(res.json, "from");
            String to = str(res.json, "to");
            if (from.isEmpty() || to.isEmpty()) continue;
            JsonObject entry = new JsonObject();
            if (CRUMBLE.equals(type)) {
                entry.addProperty("crumble_to", to);
                JsonElement chance = res.json.get("chance");
                entry.addProperty("crumble_chance", chance != null && chance.isJsonPrimitive() ? chance.getAsDouble() : 0.2);
                values.add(from, entry);
            } else {
                entry.addProperty("transform_to", to);
                values.add(from, entry);
                JsonElement rev = res.json.get("reversible");
                if (rev == null || !rev.isJsonPrimitive() || rev.getAsBoolean()) {
                    JsonObject back = new JsonObject();
                    back.addProperty("transform_to", from);
                    if (!values.has(to)) values.add(to, back);
                }
            }
        }
        if (values.isEmpty()) return null;
        JsonObject root = new JsonObject();
        root.add("values", values);
        return root;
    }

    static void write(List<RecipeData> recipes) {
        for (String type : List.of(CRUMBLE, TRANSFORM)) {
            Path f = file(type);
            try {
                JsonObject json = buildJson(type, recipes);
                if (json == null) {
                    Files.deleteIfExists(f);
                    continue;
                }
                SafeFiles.writeAtomic(f, new GsonBuilder().setPrettyPrinting().create().toJson(json) + "\n");
            } catch (IOException ex) {
                CraftEditorMod.LOGGER.error("[Shovel JS] Twilight Forest: no se pudo escribir {}: {}", f, ex.toString());
            }
        }
    }
}
