package com.kve.common.search;

import com.kve.common.customitem.CustomBlockDraft;
import com.kve.common.customitem.CustomBlockState;
import com.kve.common.customitem.CustomItemDraft;
import com.kve.common.customitem.CustomItemState;
import com.kve.common.kubejs.KveScriptPaths;
import com.kve.common.kubejs.TagExporter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Ids the project itself declares and that therefore are NOT (yet) in the game registries: items/blocks
 * made with the item creator, anything registered by an {@code event.create('...')} in startup_scripts
 * (exists only after a restart), recipe ids ({@code .id('crafteditor:...')}) and tags created in the tag
 * editor. The file validator and the broken-ids diagnosis treat them as known.
 */
public final class DeclaredIds {
    private DeclaredIds() {}

    private static final Set<String> OWN_NAMESPACES = Set.of("shovel_js", "kubejs");

    private static final Pattern CREATE = Pattern.compile("\\.create\\(\\s*['\"]([a-z0-9_.\\-]+(?::[a-z0-9_./\\-]+)?)['\"]");
    private static final Pattern RECIPE_ID = Pattern.compile("\\.id\\(\\s*['\"]([a-z0-9_.\\-]+:[a-z0-9_./\\-]+)['\"]");

    public static boolean isOwnNamespace(String id) {
        if (id == null) return false;
        String s = id.startsWith("#") ? id.substring(1) : id;
        int c = s.indexOf(':');
        return c > 0 && OWN_NAMESPACES.contains(s.substring(0, c));
    }

    /** Ids declared inside a script (no namespace = {@code kubejs:}, as KubeJS does). */
    public static Set<String> scanScript(String js) {
        Set<String> out = new HashSet<>();
        if (js == null || js.isEmpty()) return out;
        Matcher m = CREATE.matcher(js);
        while (m.find()) out.add(normalize(m.group(1)));
        m = RECIPE_ID.matcher(js);
        while (m.find()) out.add(m.group(1));
        return out;
    }

    /** true if the id is in {@code localScript} (the file being edited) or in the rest of the project (see {@link #projectIds()}). */
    public static boolean isDeclared(String id, Set<String> localScript) {
        if (id == null || id.isEmpty()) return false;
        String s = id.startsWith("#") ? id.substring(1) : id;
        if (isOwnNamespace(s)) return true;
        if (localScript != null && localScript.contains(s)) return true;
        return projectIds().contains(s);
    }

    public static boolean isDeclared(String id) { return isDeclared(id, null); }

    private static final long TTL_MS = 5000;
    private static Set<String> cache = Collections.emptySet();
    private static long cacheAt = 0;

    public static synchronized Set<String> projectIds() {
        long now = System.currentTimeMillis();
        if (now - cacheAt < TTL_MS) return cache;
        Set<String> out = new HashSet<>();
        try {
            CustomItemState.loadIfNeeded();
            for (CustomItemDraft d : CustomItemState.getDrafts()) addDraft(out, d.path());
        } catch (Throwable ignored) { }
        try {
            CustomBlockState.loadIfNeeded();
            for (CustomBlockDraft d : CustomBlockState.getDrafts()) addDraft(out, d.path());
        } catch (Throwable ignored) { }
        try {
            for (TagExporter.TagEntry e : TagExporter.getEntries()) {
                if (e.tagId != null && !e.tagId.isEmpty()) out.add(e.tagId.startsWith("#") ? e.tagId.substring(1) : e.tagId);
            }
        } catch (Throwable ignored) { }
        scanTree(out, KveScriptPaths.STARTUP_ROOT.getParent());
        scanTree(out, KveScriptPaths.SERVER_ROOT.getParent());
        cache = Collections.unmodifiableSet(out);
        cacheAt = now;
        return cache;
    }

    /** Forces a recompute on the next query (after saving an item/tag). */
    public static synchronized void invalidate() { cacheAt = 0; }

    private static void addDraft(Set<String> out, String path) {
        if (path == null || path.isEmpty()) return;
        out.add("kubejs:" + path);
        out.add("shovel_js:" + path);
    }

    private static void scanTree(Set<String> out, Path root) {
        if (root == null || !Files.isDirectory(root)) return;
        try (Stream<Path> files = Files.walk(root, 8)) {
            files.filter(p -> p.toString().endsWith(".js")).limit(2000).forEach(p -> {
                try {
                    if (Files.size(p) > 2_000_000) return;
                    out.addAll(scanScript(Files.readString(p)));
                } catch (IOException | RuntimeException ignored) { }
            });
        } catch (IOException | RuntimeException ignored) { }
    }

    private static String normalize(String raw) {
        String s = raw.toLowerCase(Locale.ROOT);
        return s.indexOf(':') >= 0 ? s : "kubejs:" + s;
    }
}
