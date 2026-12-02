package com.kve.common.mobrules;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public final class EnemyRequirements {

    private EnemyRequirements() {}

    private static final Map<String, Set<String>> ENEMIES = new LinkedHashMap<>();

    /** Registers {@code entityId} as always attacking {@code enemyEntityId} on sight (and, per {@link #areEnemies()}, the reverse too, whichever side registered it). Adds to what's already registered; call {@link #clear(String)}/{@link #clearAll()} first to replace. */
    public static void register(String entityId, String enemyEntityId) {
        if (entityId == null || entityId.isBlank()) return;
        if (enemyEntityId == null || enemyEntityId.isBlank()) return;
        if (entityId.equals(enemyEntityId)) return;
        ENEMIES.computeIfAbsent(entityId, k -> new LinkedHashSet<>()).add(enemyEntityId);
    }

    /** Removes every enemy relationship registered FROM {@code entityId} (not {@code entityId} from other mobs' lists; {@link #areEnemies()} checks both directions). */
    public static void clear(String entityId) {
        ENEMIES.remove(entityId);
    }

    public static void clearAll() {
        ENEMIES.clear();
    }

    /**
     * True if {@code a} and {@code b} are forced enemies in EITHER direction. Symmetric on purpose, like
     * {@link AllyRequirements#areAllies}: the GUI edits one mob at a time, so a relationship typed into
     * either mob's entry forces the fight both ways.
     */
    public static boolean areEnemies(String a, String b) {
        if (a == null || b == null) return false;
        Set<String> enemiesOfA = ENEMIES.get(a);
        if (enemiesOfA != null && enemiesOfA.contains(b)) return true;
        Set<String> enemiesOfB = ENEMIES.get(b);
        return enemiesOfB != null && enemiesOfB.contains(a);
    }

    /**
     * Every entity id registered as an enemy of {@code entityId}, in both directions (its own list plus
     * every entry that lists {@code entityId}): the targets {@link EnemyEnforcer}'s scan looks for. Empty
     * set (never null) when nothing is registered.
     */
    public static Set<String> enemiesOf(String entityId) {
        if (entityId == null) return Set.of();
        Set<String> direct = ENEMIES.get(entityId);
        Set<String> result = direct == null ? new LinkedHashSet<>() : new LinkedHashSet<>(direct);
        for (Map.Entry<String, Set<String>> entry : ENEMIES.entrySet()) {
            if (entry.getValue().contains(entityId)) result.add(entry.getKey());
        }
        return result;
    }

    /** Whether any entity has enemy relationships registered, so the enforcer's scan can return immediately when the feature is unused. */
    public static boolean anyRegistered() {
        return !ENEMIES.isEmpty();
    }
}
