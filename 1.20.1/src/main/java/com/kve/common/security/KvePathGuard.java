package com.kve.common.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Pattern;

public final class KvePathGuard {

    private KvePathGuard() {}

    private static final Pattern DRIVE_PREFIX = Pattern.compile("^[A-Za-z]:.*");

    private static final Pattern WINDOWS_RESERVED = Pattern.compile(
            "^(con|prn|aux|nul|com[1-9]|lpt[1-9])(\\..*)?$", Pattern.CASE_INSENSITIVE);

    /**
     * true if {@code s} works as ONE path component: not empty, not "." or "..", no separators ('/' or
     * '\\'), no ':' (NTFS drive/ADS), no NUL/control chars, no trailing space or dot (Windows drops them
     * silently, so "a." == "a") and not a reserved device name.
     */
    public static boolean isSafeSegment(String s) {
        if (s == null || s.isEmpty()) return false;
        if (s.equals(".") || s.equals("..")) return false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '/' || c == '\\' || c == ':' || c < 0x20 || c == 0x7F) return false;
        }
        char last = s.charAt(s.length() - 1);
        if (last == '.' || last == ' ') return false;
        if (s.charAt(0) == ' ') return false;
        return !WINDOWS_RESERVED.matcher(s).matches();
    }

    public static boolean isSafeRelativePath(String p) {
        if (p == null || p.isEmpty()) return false;
        if (p.charAt(0) == '/' || DRIVE_PREFIX.matcher(p).matches()) return false;
        for (String seg : p.split("/", -1)) {
            if (!isSafeSegment(seg)) return false;
        }
        return true;
    }

    /** A {@code namespace:path} id (already split) is safe if the namespace is ONE safe segment and the path is a safe relative path. */
    public static boolean isSafeResourceId(String namespace, String path) {
        return isSafeSegment(namespace) && isSafeRelativePath(path);
    }

    public static Path resolveContained(Path root, String... parts) {
        if (root == null) throw new IllegalArgumentException("root nulo");
        Path resolved = root;
        for (String part : parts) {
            if (!isSafeRelativePath(part)) {
                throw new IllegalArgumentException("Segmento de ruta invalido: '" + part + "'");
            }
            try {
                resolved = resolved.resolve(part);
            } catch (InvalidPathException ex) {
                throw new IllegalArgumentException("Segmento de ruta invalido: '" + part + "'");
            }
        }
        if (!isContained(root, resolved)) {
            throw new IllegalArgumentException("La ruta escapa de la carpeta permitida: '" + String.join("/", parts) + "'");
        }
        return resolved;
    }

    public static Path resolveResource(Path root, String namespace, String path, String suffix, String... middle) {
        if (!isSafeSegment(namespace)) {
            throw new IllegalArgumentException("Namespace invalido: '" + namespace + "'");
        }
        if (!isSafeRelativePath(path)) {
            throw new IllegalArgumentException("Path invalido: '" + path + "'");
        }
        Path resolved = root.resolve(namespace);
        for (String m : middle) resolved = resolved.resolve(m);
        try {
            resolved = resolved.resolve(path + (suffix == null ? "" : suffix));
        } catch (InvalidPathException ex) {
            throw new IllegalArgumentException("Path invalido: '" + path + "'");
        }
        if (!isContained(root, resolved)) {
            throw new IllegalArgumentException("La ruta escapa de la carpeta permitida: '" + namespace + ":" + path + "'");
        }
        return resolved;
    }

    /**
     * true if {@code candidate} is inside {@code root} (or is {@code root}). Two layers:
     * <ol>
     *   <li><b>Lexical</b>: both paths made absolute + normalized; the candidate must
     *       {@code startsWith(root)}. Stops "..", absolute paths, etc.</li>
     *   <li><b>Physical</b> (symlinks): the DEEPEST existing ancestor of the candidate is resolved with
     *       {@code toRealPath()} and must stay inside root's {@code toRealPath()}. Stops a symlink/junction
     *       inside kubejs/ that points outside. Skipped if {@code root} doesn't exist yet (nothing inside it
     *       can point out).</li>
     * </ol>
     */
    public static boolean isContained(Path root, Path candidate) {
        if (root == null || candidate == null) return false;
        try {
            Path absRoot = root.toAbsolutePath().normalize();
            Path absCand = candidate.toAbsolutePath().normalize();
            if (!absCand.startsWith(absRoot)) return false;

            if (!Files.exists(absRoot)) return true;
            Path realRoot = absRoot.toRealPath();
            Path probe = absCand;
            while (probe != null && !Files.exists(probe, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                probe = probe.getParent();
            }
            if (probe == null) return true;
            Path realProbe = probe.toRealPath();
            return realProbe.startsWith(realRoot);
        } catch (IOException | InvalidPathException | SecurityException ex) {
            return false;
        }
    }

    /**
     * Deletes {@code recordedPath} ONLY if, resolved against the game's cwd, it falls inside {@code root} and
     * is a regular file (never a directory, never a symlink elsewhere). Used by the manifest-based exporters.
     *
     * @return true if something was deleted; false if the path was rejected, didn't exist or wasn't a
     *         regular file. A rejection does NOT throw: a hostile manifest must not break Apply for the
     *         other entries (the caller may log it).
     */
    public static boolean deleteRecordedFile(Path root, String recordedPath) throws IOException {
        if (recordedPath == null || recordedPath.isBlank()) return false;
        Path candidate;
        try {
            candidate = java.nio.file.Paths.get(recordedPath);
        } catch (InvalidPathException ex) {
            return false;
        }
        if (!isContained(root, candidate)) return false;
        Path abs = candidate.toAbsolutePath().normalize();
        if (!Files.isRegularFile(abs, java.nio.file.LinkOption.NOFOLLOW_LINKS)) return false;
        return Files.deleteIfExists(abs);
    }

    /** Lowercase extension without the dot ("" if none). For extension allowlists. */
    public static String extensionOf(String fileName) {
        if (fileName == null) return "";
        int dot = fileName.lastIndexOf('.');
        return dot < 0 ? "" : fileName.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
