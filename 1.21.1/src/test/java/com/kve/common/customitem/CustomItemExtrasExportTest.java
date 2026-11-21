package com.kve.common.customitem;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Métodos de KubeJS 7 (kubejs-neoforge 2101.7.2): ArmorItemBuilder.material, HandheldItemBuilder, FoodBuilder.effect. */
class CustomItemExtrasExportTest {

    private static CustomItemDraft draft(String type) {
        CustomItemDraft d = new CustomItemDraft();
        d.id = "shovel_js:test";
        d.displayName = "Test";
        d.itemType = type;
        return d;
    }

    @Test
    void armorUsesMaterialHolder() {
        CustomItemDraft d = draft("chestplate");
        d.armorMaterial = "diamond";
        String js = CustomItemExporter.previewJs(d);
        assertTrue(js.contains("event.create('test', 'chestplate')"), js);
        assertTrue(js.contains(".material('minecraft:diamond')"), js);
        assertFalse(js.contains(".tier("), js);
        assertTrue(d.isArmor() && d.isEquipment() && !d.isTool());
    }

    @Test
    void toolStatsOnlyWhenSet() {
        CustomItemDraft d = draft("sword");
        assertFalse(CustomItemExporter.previewJs(d).contains("Baseline"));
        d.attackDamage = 5f;
        d.attackSpeed = -2f;
        String js = CustomItemExporter.previewJs(d);
        assertTrue(js.contains(".attackDamageBaseline(5"), js);
        assertTrue(js.contains(".speedBaseline(-2"), js);
    }

    @Test
    void containerAndFoodEffect() {
        CustomItemDraft d = draft("basic");
        d.containerItem = "minecraft:bucket";
        d.food = true;
        d.foodEffect = "minecraft:speed";
        d.foodEffectSeconds = 30;
        d.foodEffectLevel = 2;
        String js = CustomItemExporter.previewJs(d);
        assertTrue(js.contains(".containerItem('minecraft:bucket')"), js);
        assertTrue(js.contains(".effect('minecraft:speed', 600, 1, 1.0)"), js);
        assertTrue(d.validateDraft().isEmpty(), d.validateDraft().toString());
    }

    @Test
    void invalidIdsAreRejected() {
        CustomItemDraft d = draft("basic");
        d.containerItem = "Not An Id";
        d.food = true;
        d.foodEffect = "bad id";
        assertEquals(2, d.validateDraft().size(), d.validateDraft().toString());
    }

    @Test
    void copyKeepsNewFields() {
        CustomItemDraft d = draft("helmet");
        d.armorMaterial = "gold";
        d.containerItem = "minecraft:bowl";
        d.foodEffect = "minecraft:regeneration";
        d.foodEffectLevel = 3;
        CustomItemDraft c = d.copy();
        assertEquals("gold", c.armorMaterial);
        assertEquals("minecraft:bowl", c.containerItem);
        assertEquals("minecraft:regeneration", c.foodEffect);
        assertEquals(3, c.foodEffectLevel);
    }
}
