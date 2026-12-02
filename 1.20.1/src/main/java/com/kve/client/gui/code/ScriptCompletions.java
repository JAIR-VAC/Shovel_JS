package com.kve.client.gui.code;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Context-aware autocomplete for the code editor, with no dependency on other mods or VSCode. Pure
 * logic without registries: {@link CodeEditorScreen} passes the lines and ids, so it can be tested
 * without Minecraft.
 * <p>
 * The most useful part is knowing which methods {@code event} has for the event the cursor is in.
 * {@link #enclosingEvent()} finds the {@code XxxEvents.yyy(} call whose parenthesis is still open at
 * the cursor, and {@link #eventMembers()} returns that event's methods. Only calls the editor already
 * used as verified snippets are listed, plus the common getters of entity/player/server events.
 */
public final class ScriptCompletions {

    private ScriptCompletions() {}

    private static final Pattern EVENT_CALL = Pattern.compile("\\b([A-Z][A-Za-z]*Events)\\.([A-Za-z]+)\\s*\\(");

    private static final int MAX_LOOKBACK_LINES = 400;

    private static final Map<String, List<String>> MEMBERS = new LinkedHashMap<>();
    static {
        MEMBERS.put("StartupEvents.registry", List.of(
                "event.create('id')"));
        MEMBERS.put("ServerEvents.recipes", List.of(
                "event.shaped('id', ['XXX', 'XXX', 'XXX'], { X: 'minecraft:stick' })",
                "event.shapeless('id', ['minecraft:stick'])",
                "event.smelting('id', 'minecraft:iron_ingot', 'minecraft:iron_ore')",
                "event.remove({ output: 'minecraft:stick' })",
                "event.custom({ type: 'minecraft:crafting_shaped' })",
                "event.replaceInput({ input: 'minecraft:stick' }, 'minecraft:stick', '#minecraft:saplings')",
                "event.replaceOutput({ output: 'minecraft:stick' }, 'minecraft:stick', 'minecraft:blaze_rod')"));
        MEMBERS.put("ServerEvents.tags", List.of(
                "event.add('forge:ingots/copper', 'minecraft:iron_ingot')",
                "event.remove('forge:ingots/copper', 'minecraft:iron_ingot')",
                "event.removeAll('forge:ingots/copper')"));
        MEMBERS.put("ItemEvents.modification", List.of(
                "event.modify('minecraft:diamond', item => { })"));
        MEMBERS.put("BlockEvents.modification", List.of(
                "event.modify('minecraft:stone', block => { })"));
    }

    private static final List<String> ENTITY_MEMBERS = List.of("event.entity", "event.level", "event.server");
    private static final List<String> PLAYER_MEMBERS = List.of("event.player", "event.level", "event.server");
    private static final List<String> SERVER_MEMBERS = List.of("event.server");

    /**
     * Event ({@code "ServerEvents.recipes"}...) whose callback contains the position {@code (line, col)},
     * or null. Takes the nearest call upward whose opening parenthesis is still open at the cursor, so an
     * event closed further up is not mistaken for the current one.
     */
    public static String enclosingEvent(List<String> lines, int line, int col) {
        if (lines == null || line < 0 || line >= lines.size()) return null;
        int first = Math.max(0, line - MAX_LOOKBACK_LINES);
        StringBuilder text = new StringBuilder();
        for (int i = first; i < line; i++) text.append(lines.get(i)).append('\n');
        String cur = lines.get(line);
        text.append(cur, 0, Math.max(0, Math.min(col, cur.length())));
        String before = text.toString();

        String found = null;
        int foundAt = -1;
        Matcher m = EVENT_CALL.matcher(before);
        while (m.find()) {
            if (parenDepth(before, m.end() - 1) > 0 && m.start() > foundAt) {
                found = m.group(1) + "." + m.group(2);
                foundAt = m.start();
            }
        }
        return found;
    }

    static int parenDepth(String s, int from) {
        int depth = 0;
        char quote = 0;
        for (int i = from; i < s.length(); i++) {
            char c = s.charAt(i);
            if (quote != 0) {
                if (c == '\\') { i++; continue; }
                if (c == quote) quote = 0;
                else if (c == '\n' && quote != '`') quote = 0;
                continue;
            }
            if (c == '/' && i + 1 < s.length() && s.charAt(i + 1) == '/') {
                int nl = s.indexOf('\n', i);
                if (nl < 0) break;
                i = nl;
                continue;
            }
            if (c == '\'' || c == '"' || c == '`') quote = c;
            else if (c == '(') depth++;
            else if (c == ')') depth--;
        }
        return depth;
    }

    /** Methods/properties of {@code event} inside that event; empty if unknown. */
    public static List<String> eventMembers(String event) {
        if (event == null) return List.of();
        List<String> known = MEMBERS.get(event);
        if (known != null) return known;
        if (event.startsWith("EntityEvents.")) return ENTITY_MEMBERS;
        if (event.startsWith("PlayerEvents.")) return PLAYER_MEMBERS;
        if (event.startsWith("ServerEvents.")) return SERVER_MEMBERS;
        return List.of();
    }

    /** True inside {@code ServerEvents.tags}: there the first argument is a tag id without '#'. */
    public static boolean isTagEvent(String event) {
        return "ServerEvents.tags".equals(event);
    }

    public static void addMatching(List<String> out, Iterable<String> ids, String needle, String prefix, int cap) {
        if (ids == null || cap <= 0) return;
        String n = needle == null ? "" : needle.toLowerCase(Locale.ROOT);
        int found = 0;
        for (String id : ids) {
            if (found >= cap) break;
            if (!id.toLowerCase(Locale.ROOT).contains(n)) continue;
            String s = prefix + id;
            if (out.contains(s)) continue;
            out.add(s);
            found++;
        }
    }

    /** Filters {@code candidates} by {@code needle} (contains, case-insensitive). */
    public static List<String> filter(List<String> candidates, String needle) {
        String n = needle == null ? "" : needle.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String c : candidates) if (n.isEmpty() || c.toLowerCase(Locale.ROOT).contains(n)) out.add(c);
        return out;
    }
}
