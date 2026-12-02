package com.kve.common.code;

import com.kve.common.util.SafeFiles;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Draft autosave for the code editor. While a tab has unsaved changes, its text is copied every few
 * seconds to {@code config/kve/code_drafts/}; if the game closes or crashes before saving, reopening
 * that file offers to recover it.
 * <p>
 * Never touches the real script: the draft lives apart and is deleted as soon as the file is saved or
 * the changes are discarded. One file per script, named by a hash of its path (paths may contain
 * characters that are invalid in file names).
 */
public final class CodeDraftStore {

    private static final Gson GSON = new Gson();

    private final Path dir;

    public CodeDraftStore(Path dir) {
        this.dir = dir;
    }

    /** A recovered draft: the text and when it was saved (epoch ms). */
    public record Draft(String text, long savedAtMillis) {}

    private Path fileFor(Path script) {
        String key = script.toAbsolutePath().normalize().toString();
        try {
            byte[] h = MessageDigest.getInstance("SHA-1").digest(key.getBytes(StandardCharsets.UTF_8));
            return dir.resolve(HexFormat.of().formatHex(h) + ".json");
        } catch (Exception ex) {
            return dir.resolve(Integer.toHexString(key.hashCode()) + ".json");
        }
    }

    /** Saves (or replaces) the draft of {@code script}. Atomic write through a temp file. */
    public void save(Path script, String text) {
        try {
            Files.createDirectories(dir);
            JsonObject o = new JsonObject();
            o.addProperty("path", script.toAbsolutePath().normalize().toString());
            o.addProperty("savedAt", System.currentTimeMillis());
            o.addProperty("text", text);
            Path target = fileFor(script);
            SafeFiles.writeAtomic(target, GSON.toJson(o));
        } catch (IOException ignored) {
        }
    }

    /** Draft of {@code script}, if it exists and is readable. */
    public Optional<Draft> load(Path script) {
        Path f = fileFor(script);
        if (!Files.isRegularFile(f)) return Optional.empty();
        try {
            JsonObject o = GSON.fromJson(Files.readString(f, StandardCharsets.UTF_8), JsonObject.class);
            if (o == null || !o.has("text")) return Optional.empty();
            long at = o.has("savedAt") ? o.get("savedAt").getAsLong() : 0L;
            return Optional.of(new Draft(o.get("text").getAsString(), at));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    /** Deletes the draft of {@code script} (after saving or discarding). */
    public void clear(Path script) {
        try {
            Files.deleteIfExists(fileFor(script));
        } catch (IOException ignored) {}
    }
}
