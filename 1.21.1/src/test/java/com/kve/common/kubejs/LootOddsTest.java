package com.kve.common.kubejs;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LootOddsTest {

    private static LootTableExporter.LootEntryData entry(String id, int weight, int min, int max) {
        LootTableExporter.LootEntryData e = new LootTableExporter.LootEntryData();
        e.itemId = id; e.weight = weight; e.minCount = min; e.maxCount = max;
        return e;
    }

    @Test
    void singleEntryAlwaysDrops() {
        LootTableExporter.LootPoolData p = new LootTableExporter.LootPoolData();
        p.entries.add(entry("minecraft:blaze_rod", 1, 0, 2));
        var rows = LootOdds.summarize(List.of(p));
        assertEquals(1, rows.size());
        assertEquals(1.0, rows.get(0).chance(), 1e-9);
        assertEquals(1.0, rows.get(0).expected(), 1e-9);
        assertFalse(rows.get(0).conditional());
    }

    @Test
    void weightsRollsAndChance() {
        LootTableExporter.LootPoolData p = new LootTableExporter.LootPoolData();
        p.rolls = 2;
        p.condition = LootTableExporter.Condition.RANDOM_CHANCE;
        p.chance = 0.5;
        p.entries.add(entry("a:x", 3, 1, 1));
        p.entries.add(entry("a:y", 1, 1, 1));
        var rows = LootOdds.summarize(List.of(p));
        // x: 0.5 * (1 - 0.25^2) = 0.46875 ; y: 0.5 * (1 - 0.75^2) = 0.21875
        assertEquals("a:x", rows.get(0).itemId());
        assertEquals(0.46875, rows.get(0).chance(), 1e-9);
        assertEquals(0.21875, rows.get(1).chance(), 1e-9);
        assertEquals(0.5 * 2 * 0.75, rows.get(0).expected(), 1e-9);
    }

    @Test
    void sameItemInTwoPoolsCombinesAndPlayerConditionIsMarked() {
        LootTableExporter.LootPoolData a = new LootTableExporter.LootPoolData();
        a.condition = LootTableExporter.Condition.RANDOM_CHANCE;
        a.chance = 0.5;
        a.entries.add(entry("a:x", 1, 1, 1));
        LootTableExporter.LootPoolData b = new LootTableExporter.LootPoolData();
        b.condition = LootTableExporter.Condition.KILLED_BY_PLAYER;
        b.entries.add(entry("a:x", 1, 1, 1));
        b.entries.add(entry("", 5, 1, 1));
        var rows = LootOdds.summarize(List.of(a, b));
        assertEquals(1, rows.size());
        assertEquals(1.0, rows.get(0).chance(), 1e-9);
        assertTrue(rows.get(0).conditional());
    }

    @Test
    void percentFormat() {
        assertEquals("100%", LootOdds.percent(1));
        assertEquals("62%", LootOdds.percent(0.62));
        assertEquals("4.5%", LootOdds.percent(0.045));
        assertEquals("<0.1%", LootOdds.percent(0.0001));
    }
}
