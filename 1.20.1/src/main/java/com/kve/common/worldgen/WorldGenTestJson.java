package com.kve.common.worldgen;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.Set;

/**
 * JSON to test a world gen rule in the live world (no restart). A normal placed feature references its
 * configured feature by id and has a biome filter; for the test that id isn't in the registry yet
 * (worldgen registries only load when entering the world) and the player's chunk may not be in the rule's
 * biomes. Pure logic, no Minecraft: used by the exporters and tested without the game.
 */
public final class WorldGenTestJson {

    private WorldGenTestJson() {}

    /** Modifiers that are removed: the biome filter (explained above) and rarity (a "every N chunks" vein would almost never show in the test). */
    static final Set<String> STRIPPED = Set.of("minecraft:biome", "minecraft:rarity_filter");

    /** Copy of {@code placed} with {@code configured} inline and without the {@link #STRIPPED} modifiers. */
    public static JsonObject inline(JsonObject placed, JsonObject configured) {
        JsonObject out = placed.deepCopy();
        out.add("feature", configured.deepCopy());
        JsonArray kept = new JsonArray();
        if (out.has("placement") && out.get("placement").isJsonArray()) {
            for (JsonElement m : out.getAsJsonArray("placement")) {
                String type = m.isJsonObject() && m.getAsJsonObject().has("type") ? m.getAsJsonObject().get("type").getAsString() : "";
                if (!STRIPPED.contains(type)) kept.add(m.deepCopy());
            }
        }
        out.add("placement", kept);
        return out;
    }
}
