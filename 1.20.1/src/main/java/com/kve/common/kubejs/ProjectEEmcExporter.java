package com.kve.common.kubejs;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.kve.CraftEditorMod;
import com.kve.common.recipe.RecipeData;
import com.kve.common.util.SafeFiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * ProjectE EMC values without the kubejs-projecte addon. {@code projecte:emc_value} is not a recipe:
 * ProjectE reads its values from datapack files {@code data/<ns>/pe_custom_conversions/*.json}
 * (CustomConversionMapper). {@code kubejs/data} is a datapack, so KVE writes a file there.
 *
 * <p>Format (FixedValuesDeserializer in the ProjectE jar):
 * {@code {"values": {"before": {id: emc}, "after": {id: emc}}}}. {@code before} sets the value before it
 * propagates through recipes (items crafted from it inherit EMC); {@code after} forces it at the end.
 * Keys can be an item or a tag ({@code #forge:ingots/iron}); the minimum value is 1.
 */
public final class ProjectEEmcExporter {
    private ProjectEEmcExporter() {}

    public static final String TYPE = "projecte:emc_value";

    /** File KVE writes (own namespace: doesn't overwrite ProjectE's or the modpacker's). */
    public static Path file() {
        return Paths.get("kubejs", "data", "shovel_js", "pe_custom_conversions", "shovel_js_emc.json");
    }

    public static boolean handles(RecipeData r) {
        return r != null && TYPE.equals(r.customTypeId);
    }

    /** One value: item/tag, EMC, and whether it goes "before" propagation. null + reason if something is missing. */
    record Entry(String key, long emc, boolean before) {}

    static Entry entryOf(RecipeData r, StringBuilder whyNot) {
        JsonObject extra = KubeJSExporter.parseExtraJsonSafe(r.customExtraJson);
        String item = str(extra, "item");
        if (item.isEmpty() && r.output != null && !r.output.isEmpty()) {
            String id = KubeJSExporter.itemId(r.output);
            if (id != null) item = id;
        }
        if (!item.matches("#?[a-z0-9_.-]+:[a-z0-9_./-]+")) { whyNot.append("falta el item (o no es un id valido)"); return null; }
        long emc;
        try {
            emc = Long.parseLong(str(extra, "emc").trim());
        } catch (NumberFormatException ex) {
            whyNot.append("el EMC no es un numero"); return null;
        }
        if (emc < 1) { whyNot.append("ProjectE exige EMC >= 1"); return null; }
        boolean before = Boolean.parseBoolean(str(extra, "setBefore"));
        return new Entry(item, emc, before);
    }

    private static String str(JsonObject o, String k) {
        if (o == null) return "";
        JsonElement e = o.get(k);
        return e == null || e.isJsonNull() ? "" : (e.isJsonPrimitive() ? e.getAsString() : e.toString());
    }

    static String jsComment(RecipeData r) {
        StringBuilder why = new StringBuilder();
        Entry e = entryOf(r, why);
        if (e == null) {
            return "  // ==== NO EXPORTADO: " + r.recipeId + " [" + TYPE + "] - " + why + "\n";
        }
        return "  // " + r.recipeId + " [" + TYPE + "] " + e.key() + " = " + e.emc() + " EMC ("
                + (e.before() ? "before" : "after") + ")\n"
                + "  // -> se escribe en " + file().toString().replace('\\', '/')
                + " (formato nativo de ProjectE, sin addon de KubeJS; se aplica con /reload)\n";
    }

    static JsonObject buildJson(List<RecipeData> recipes) {
        Map<String, Long> before = new TreeMap<>(), after = new TreeMap<>();
        for (RecipeData r : recipes) {
            if (!handles(r) || !r.enabled) continue;
            Entry e = entryOf(r, new StringBuilder());
            if (e == null) continue;
            (e.before() ? before : after).put(e.key(), e.emc());
        }
        if (before.isEmpty() && after.isEmpty()) return null;
        JsonObject values = new JsonObject();
        if (!before.isEmpty()) {
            JsonObject b = new JsonObject();
            before.forEach(b::addProperty);
            values.add("before", b);
        }
        if (!after.isEmpty()) {
            JsonObject a = new JsonObject();
            after.forEach(a::addProperty);
            values.add("after", a);
        }
        JsonObject root = new JsonObject();
        root.addProperty("comment", "Shovel JS - valores de EMC (AUTO-GENERATED, no editar a mano)");
        root.add("values", values);
        return root;
    }

    static void write(List<RecipeData> recipes) {
        Path f = file();
        try {
            JsonObject json = buildJson(recipes);
            if (json == null) {
                Files.deleteIfExists(f);
                return;
            }
            SafeFiles.writeAtomic(f, new GsonBuilder().setPrettyPrinting().create().toJson(json) + "\n");
        } catch (IOException ex) {
            CraftEditorMod.LOGGER.error("[Shovel JS] ProjectE: no se pudo escribir {}: {}", f, ex.toString());
        }
    }
}
