package com.kve.common.kubejs;

import com.google.gson.JsonParser;
import com.kve.common.recipe.RecipeData;
import com.kve.common.recipetype.RecipeTypeDescriptorRegistry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Shape of Twilight Forest 1.21.1 data maps (CrumbledBlock and EntityTransformation from the 4.8 jar). */
class TwilightDataMapExporterTest {

    @BeforeEach
    void noModsLoaded() {
        RecipeTypeDescriptorRegistry.setModLoadedCheckForTests(m -> false);
        RecipeTypeDescriptorRegistry.reload();
    }

    @AfterEach
    void restore() {
        RecipeTypeDescriptorRegistry.setModLoadedCheckForTests(null);
    }

    private static RecipeData recipe(String type, ItemStack in, ItemStack out, String extra) {
        RecipeData r = new RecipeData();
        r.recipeId = "t";
        r.type = RecipeData.RecipeType.CUSTOM_MACHINE;
        r.customTypeId = type;
        r.customExtraJson = extra;
        RecipeData.MachineSlot a = new RecipeData.MachineSlot();
        a.type = RecipeData.MachineSlotType.ITEM;
        a.item = in;
        RecipeData.MachineSlot b = new RecipeData.MachineSlot();
        b.type = RecipeData.MachineSlotType.ITEM;
        b.item = out;
        r.machineInputs.add(a);
        r.machineOutputs.add(b);
        return r;
    }

    @Test
    void crumbleHornWritesBlockDataMap() {
        RecipeData r = recipe(TwilightDataMapExporter.CRUMBLE, new ItemStack(Items.STONE), new ItemStack(Items.COBBLESTONE), "{\"chance\": 0.5}");
        assertEquals(JsonParser.parseString("{\"values\":{\"minecraft:stone\":{\"crumble_to\":\"minecraft:cobblestone\",\"crumble_chance\":0.5}}}"),
                TwilightDataMapExporter.buildJson(TwilightDataMapExporter.CRUMBLE, List.of(r)));
        assertFalse(KubeJSExporter.previewRecipeJS(r).contains("event.custom("), "no es una receta: no debe salir como event.custom");
    }

    @Test
    void transformationPowderAddsReverseWhenReversible() {
        RecipeData r = recipe(TwilightDataMapExporter.TRANSFORM, new ItemStack(Items.COW_SPAWN_EGG), new ItemStack(Items.PIG_SPAWN_EGG), "{\"reversible\": true}");
        assertEquals(JsonParser.parseString("{\"values\":{\"minecraft:cow\":{\"transform_to\":\"minecraft:pig\"},\"minecraft:pig\":{\"transform_to\":\"minecraft:cow\"}}}"),
                TwilightDataMapExporter.buildJson(TwilightDataMapExporter.TRANSFORM, List.of(r)));

        RecipeData oneWay = recipe(TwilightDataMapExporter.TRANSFORM, new ItemStack(Items.COW_SPAWN_EGG), new ItemStack(Items.PIG_SPAWN_EGG), "{\"reversible\": false}");
        assertEquals(1, TwilightDataMapExporter.buildJson(TwilightDataMapExporter.TRANSFORM, List.of(oneWay)).getAsJsonObject("values").size());
    }
}
