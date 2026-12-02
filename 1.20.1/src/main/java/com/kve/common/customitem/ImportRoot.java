package com.kve.common.customitem;

import com.kve.CraftEditorMod;
import com.kve.common.config.KVEConfig;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Browsing root for the in-game file picker: it never gives access to the user's whole filesystem. It
 * is anchored to a fixed folder, `..` is disabled, and paths are always resolved with Path.normalize()
 * plus a startsWith(root) check before anything is read.
 * <p>
 * No client/Minecraft dependency, so this security property is covered by a fast plain JUnit test with
 * a temp directory.
 */
public final class ImportRoot {

    private ImportRoot() {}

    /** Files.walk depth cap: a flat "drop your PNGs here" folder doesn't need unbounded recursion, and this bounds the walk cost on a folder the player fully controls. */
    private static final int MAX_DEPTH = 4;

    /** Folder the in-game browser is anchored to - {@link KVEConfig#filePickerImportDir}, relative to the game/run directory (the same base kubejs/ and config/ use). */
    public static Path root() {
        String dir = KVEConfig.filePickerImportDir;
        if (dir == null || dir.isBlank()) dir = "shovel_js_import";
        return Paths.get(dir);
    }

    public static void ensureExists() {
        try {
            Files.createDirectories(root());
        } catch (IOException ex) {
            CraftEditorMod.LOGGER.warn("[Shovel JS] Could not create import folder {}: {}", root(), ex.getMessage());
        }
    }

    /**
     * Resolves {@code relativeOrAbsolute} (picked from {@link #listPngFiles()}, or typed/pasted by the
     * player) against {@code root}, and returns it ONLY if the normalized result is still inside
     * {@code root}. This is the traversal guard: an input like {@code "../../config/kve.properties"} or an
     * absolute path elsewhere normalizes outside root and comes back empty before any {@code Files} call.
     */
    public static Optional<Path> resolveSafe(Path root, String relativeOrAbsolute) {
        if (root == null || relativeOrAbsolute == null || relativeOrAbsolute.isBlank()) return Optional.empty();
        Path normalizedRoot = root.toAbsolutePath().normalize();
        Path candidate;
        try {
            candidate = Paths.get(relativeOrAbsolute);
        } catch (Exception ex) {
            return Optional.empty();
        }
        Path resolved = candidate.isAbsolute() ? candidate : root.resolve(candidate);
        Path normalized = resolved.toAbsolutePath().normalize();
        if (!normalized.startsWith(normalizedRoot)) return Optional.empty();
        return Optional.of(normalized);
    }

    /**
     * Every {@code *.png} under {@code root} (depth-capped), as root-relative display strings with forward
     * slashes on every OS. Returns an empty list (never throws) if {@code root} doesn't exist yet or can't be
     * listed; the screen shows its own "no files yet" hint.
     */
    public static List<String> listPngFiles(Path root) {
        List<String> out = new ArrayList<>();
        if (root == null) return out;
        Path normalizedRoot = root.toAbsolutePath().normalize();
        if (!Files.isDirectory(normalizedRoot)) return out;
        try (Stream<Path> walk = Files.walk(normalizedRoot, MAX_DEPTH)) {
            walk.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png"))
                    .forEach(p -> out.add(normalizedRoot.relativize(p).toString().replace('\\', '/')));
        } catch (IOException ex) {
            CraftEditorMod.LOGGER.warn("[Shovel JS] Could not list import folder {}: {}", normalizedRoot, ex.getMessage());
        }
        Collections.sort(out);
        return out;
    }
}
