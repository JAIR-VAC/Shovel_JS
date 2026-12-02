package com.kve.common.persist;

import com.kve.CraftEditorMod;
import com.kve.common.kubejs.KubeJSMobExporter;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * Reusable mob templates. Unlike {@code duplicateMob()} (copies the current draft to ONE mob chosen on
 * the spot, nothing saved), this stores a named set of properties on disk to apply later to any mob.
 * <p>
 * The template body is a {@link KubeJSMobExporter.MobEntry}: MobEditorScreen already has
 * {@code buildDraftMobEntry()} (builds a MobEntry from the draft) and {@code loadEntry(MobEntry)}
 * (applies one to the draft WITHOUT touching entityId/selectedType), so a template applies to any mob.
 * <p>
 * Saving is simple and synchronous (no async/debounced pipeline like {@link CraftEditorState}): it is an
 * explicit, infrequent player action.
 */
public class MobTemplateStore {

    private static final Path FILE = Paths.get("kubejs", "config", "shovel_js_mob_templates.json");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting()
            .serializeSpecialFloatingPointValues().create();

    public static class MobTemplate {
        public String name;
        public KubeJSMobExporter.MobEntry data;
    }

    private static List<MobTemplate> templates = null;

    private static void ensureLoaded() {
        if (templates != null) return;
        templates = new ArrayList<>();
        if (!Files.exists(FILE)) return;
        try {
            String json = Files.readString(FILE, StandardCharsets.UTF_8);
            List<MobTemplate> parsed = GSON.fromJson(json, new TypeToken<List<MobTemplate>>() {}.getType());
            if (parsed != null) {
                for (MobTemplate t : parsed) {
                    if (t != null && t.name != null && t.data != null) templates.add(t);
                }
            }
        } catch (Exception e) {
            CraftEditorMod.LOGGER.error("[Shovel JS] No se pudo leer shovel_js_mob_templates.json: {}", e.getMessage());
        }
    }

    private static void writeToDisk() {
        try {
            Path dir = FILE.getParent();
            if (dir != null) Files.createDirectories(dir);
            Files.writeString(FILE, GSON.toJson(templates), StandardCharsets.UTF_8);
        } catch (IOException e) {
            CraftEditorMod.LOGGER.error("[Shovel JS] No se pudo guardar shovel_js_mob_templates.json: {}", e.getMessage());
        }
    }

    /** Read-only list, in disk order (creation order). */
    public static synchronized List<MobTemplate> getAll() {
        ensureLoaded();
        return new ArrayList<>(templates);
    }

    public static synchronized boolean exists(String name) {
        ensureLoaded();
        for (MobTemplate t : templates) if (t.name.equalsIgnoreCase(name)) return true;
        return false;
    }

    /** Creates or overwrites (same name, case-insensitive) the given template. The saved copy's entityId is cleared: a template is a set of properties, not a specific mob, and applying it never uses it (see loadEntry). */
    public static synchronized void saveOrReplace(String name, KubeJSMobExporter.MobEntry entry) {
        ensureLoaded();
        KubeJSMobExporter.MobEntry copy = entry.copy();
        copy.entityId = "";
        templates.removeIf(t -> t.name.equalsIgnoreCase(name));
        MobTemplate t = new MobTemplate();
        t.name = name;
        t.data = copy;
        templates.add(t);
        writeToDisk();
    }

    public static synchronized void delete(String name) {
        ensureLoaded();
        if (templates.removeIf(t -> t.name.equalsIgnoreCase(name))) writeToDisk();
    }
}
