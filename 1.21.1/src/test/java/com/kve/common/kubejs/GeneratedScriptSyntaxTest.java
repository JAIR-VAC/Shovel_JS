package com.kve.common.kubejs;

import com.google.gson.JsonObject;
import com.kve.common.customitem.CustomBlockDraft;
import com.kve.common.customitem.CustomBlockExporter;
import com.kve.common.customitem.CustomFluidDraft;
import com.kve.common.customitem.CustomFluidExporter;
import com.kve.common.customitem.CustomItemDraft;
import com.kve.common.customitem.CustomItemExporter;
import com.kve.common.recipe.RecipeData;
import com.kve.common.recipetype.RecipeTypeDescriptor;
import com.kve.common.recipetype.RecipeTypeDescriptorRegistry;
import com.kve.integration.kubejs.RhinoSyntaxCheck;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Todo script que escribe Shovel JS tiene que parsear en Rhino: un error de sintaxis tira el archivo entero de KubeJS. */
class GeneratedScriptSyntaxTest {

    private static final String TRICKY = "It's \"raro\" \\ y\nsalto";

    @AfterEach
    void restore() {
        RecipeTypeDescriptorRegistry.setModLoadedCheckForTests(null);
    }

    private static void assertParses(String what, String js) {
        var problems = RhinoSyntaxCheck.check(js, what);
        assertTrue(problems.isEmpty(), what + " -> " + problems + "\n" + js);
    }

    private static RecipeData.MachineSlot slotFor(RecipeTypeDescriptor.SlotDef def) {
        RecipeData.MachineSlot m = new RecipeData.MachineSlot();
        if ("fluid".equalsIgnoreCase(def.type)) {
            m.type = RecipeData.MachineSlotType.FLUID;
            m.fluidId = "minecraft:water";
            m.fluidAmount = 1000;
        } else {
            m.item = new ItemStack(def.isOutput() ? Items.DIAMOND : Items.COW_SPAWN_EGG);
        }
        return m;
    }

    private static RecipeData sample(RecipeTypeDescriptor d) {
        RecipeData r = new RecipeData();
        r.recipeId = "syntax_" + d.recipeSerializer.replace(':', '_');
        r.type = RecipeData.RecipeType.CUSTOM_MACHINE;
        r.customTypeId = d.recipeSerializer;
        if (d.slotLayout != null && !d.slotLayout.slots.isEmpty()) {
            for (RecipeTypeDescriptor.SlotDef def : d.slotLayout.slots) {
                (def.isOutput() ? r.machineOutputs : r.machineInputs).add(slotFor(def));
            }
        } else {
            r.machineInputs.add(slotFor(new RecipeTypeDescriptor.SlotDef()));
            RecipeTypeDescriptor.SlotDef out = new RecipeTypeDescriptor.SlotDef();
            out.role = "output";
            r.machineOutputs.add(slotFor(out));
        }
        JsonObject extra = new JsonObject();
        for (RecipeTypeDescriptor.ExtraField f : d.extraFields) {
            String v = f.defaultValue == null || f.defaultValue.isBlank() ? null : f.defaultValue;
            switch (f.type == null ? "string" : f.type) {
                case "int", "long" -> extra.addProperty(f.key, v == null ? 1 : Double.valueOf(v).longValue());
                case "float", "double" -> extra.addProperty(f.key, v == null ? 1.0 : Double.parseDouble(v));
                case "boolean" -> extra.addProperty(f.key, v != null && Boolean.parseBoolean(v));
                default -> extra.addProperty(f.key, v == null ? "minecraft:stone" : v);
            }
        }
        r.customExtraJson = extra.toString();
        return r;
    }

    private static void checkAllRecipeTypes(boolean modsLoaded) {
        RecipeTypeDescriptorRegistry.setModLoadedCheckForTests(m -> modsLoaded);
        RecipeTypeDescriptorRegistry.reload();
        List<String> failures = new ArrayList<>();
        int checked = 0;
        for (RecipeTypeDescriptor d : RecipeTypeDescriptorRegistry.all()) {
            if (d.recipeSerializer == null || d.recipeSerializer.isBlank()) continue;
            String body = KubeJSExporter.previewRecipeJS(sample(d));
            String js = "ServerEvents.recipes(event => {\n" + body + "\n})\n";
            var problems = RhinoSyntaxCheck.check(js, d.recipeSerializer);
            if (!problems.isEmpty()) failures.add(d.recipeSerializer + " (mods=" + modsLoaded + "): " + problems + "\n" + body);
            checked++;
        }
        assertTrue(checked > 100, "solo se revisaron " + checked + " tipos");
        assertTrue(failures.isEmpty(), String.join("\n\n", failures));
    }

    @Test
    void checkerDetectsBrokenScripts() {
        assertFalse(RhinoSyntaxCheck.check("event.create('a'', 'b')", "broken").isEmpty(), "el parser no detecta errores: el resto de los tests no valdría nada");
        assertFalse(RhinoSyntaxCheck.check("ServerEvents.recipes(event => {\n  event.custom({\"a\": 1)\n})", "broken").isEmpty());
    }

    @Test
    void everyRecipeTypeWithNativeJson() {
        checkAllRecipeTypes(false);
    }

    @Test
    void everyRecipeTypeWithModsAndAddons() {
        checkAllRecipeTypes(true);
    }

    @Test
    void everyCustomItemTypeWithAllOptions() {
        for (String type : CustomItemDraft.TYPES) {
            CustomItemDraft d = new CustomItemDraft();
            d.id = "shovel_js:syntax_" + type;
            d.displayName = TRICKY;
            d.itemType = type;
            d.maxStackSize = 16;
            d.maxDamage = 100;
            d.fireResistant = true;
            d.rarityIdx = 2;
            d.glow = true;
            d.burnTime = 200;
            d.tooltip = TRICKY;
            d.tags = "minecraft:planks, c:ingots";
            d.containerItem = "minecraft:bucket";
            d.attackDamage = 4.5f;
            d.attackSpeed = -2.8f;
            d.food = true;
            d.foodAlwaysEdible = true;
            d.foodFast = true;
            d.foodEffect = "minecraft:speed";
            assertParses("item " + type, CustomItemExporter.previewJs(d));
        }
    }

    @Test
    void customBlockAndFluidWithTrickyNames() {
        CustomBlockDraft b = new CustomBlockDraft();
        b.id = "shovel_js:syntax_block";
        b.displayName = TRICKY;
        assertParses("block", CustomBlockExporter.previewJs(b));

        CustomFluidDraft f = new CustomFluidDraft();
        f.id = "shovel_js:syntax_fluid";
        f.displayName = TRICKY;
        assertParses("fluid", CustomFluidExporter.previewJs(f));
    }
}
