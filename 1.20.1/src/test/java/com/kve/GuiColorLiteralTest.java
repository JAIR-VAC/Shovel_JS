package com.kve;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The player picks the colors (themes in Settings), so GUI code paints with KveGuiStyle tokens
 * (TEXT_OK, errorSoft(), hoverOverlay()...) and never with a color literal.
 */
class GuiColorLiteralTest {

    private static final Path GUI = Path.of(System.getProperty("kve.projectDir", "."), "src", "main", "java", "com", "kve", "client", "gui");

    /** 8-digit hex not followed by L (long masks) and not inside the legacy th(...). */
    private static final Pattern LITERAL = Pattern.compile("(?<!th\\()(?<![\\w])0x([0-9A-Fa-f]{8})(?![0-9A-Fa-fLl\\w])");
    private static final Pattern LEGACY_TH = Pattern.compile("th\\(0x[0-9A-Fa-f]{8}\\)");

    /** Data colors that don't depend on the theme: ore swatches, energy bar, flame, sky. */
    private static final Map<String, Set<String>> DATA_COLORS = Map.of(
            "recipe/MachineRecipeEditScreen.java", Set.of("FF1A1D26", "FF3A1414", "FFFF5A3C", "FFB01E1E",
                    "FFE0402A", "FFFFA000", "FFFF5A1F", "FFFFFFFF"),
            "worldgen/WorldGenEditorScreen.java", Set.of("FF5DECF5", "FF17DD62", "FFFCEE4B", "FFD8AF93",
                    "FFE77C56", "FF3A3A3A", "FFE02020", "FF2F5FD0", "FFEAE5DE", "FF7A5A48", "FF4A1E1E",
                    "FF55555E", "FF161A22"));

    /** th(0x...) maps old literals to the theme; it may only shrink. Lower it when screens migrate. */
    private static final int LEGACY_TH_MAX = 200;

    @Test
    void guiPaintsWithThemeTokens() throws IOException {
        List<String> violations = new ArrayList<>();
        int legacy = 0;
        try (Stream<Path> files = Files.walk(GUI)) {
            for (Path f : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                String rel = GUI.relativize(f).toString().replace('\\', '/');
                if (rel.equals("KveGuiStyle.java")) continue;
                Set<String> allowed = DATA_COLORS.getOrDefault(rel, Set.of());
                String[] lines = Files.readString(f, StandardCharsets.UTF_8).split("\n", -1);
                for (int i = 0; i < lines.length; i++) {
                    String line = lines[i];
                    String t = line.trim();
                    if (t.startsWith("*") || t.startsWith("//") || t.startsWith("/*")) continue;
                    Matcher lm = LEGACY_TH.matcher(line);
                    while (lm.find()) legacy++;
                    Matcher m = LITERAL.matcher(line);
                    while (m.find()) {
                        String v = m.group(1).toUpperCase(Locale.ROOT);
                        if (v.endsWith("000000") || v.equals("FF00FF00") || v.equals("00FFFFFF")) continue;
                        if (allowed.contains(v)) continue;
                        violations.add(rel + ":" + (i + 1) + "  0x" + v);
                    }
                }
            }
        }
        assertTrue(violations.isEmpty(), "Colores escritos a mano en la GUI; usar un token de KveGuiStyle "
                + "(TEXT_OK, TEXT_ERROR, errorSoft(), hoverOverlay(), CAT_*...):\n  " + String.join("\n  ", violations));
        assertTrue(legacy <= LEGACY_TH_MAX, "th(0x...) crecio a " + legacy + " (tope " + LEGACY_TH_MAX
                + "); usar un token de KveGuiStyle en vez de un literal nuevo.");
    }
}
