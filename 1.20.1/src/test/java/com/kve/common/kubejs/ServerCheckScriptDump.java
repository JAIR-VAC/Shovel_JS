package com.kve.common.kubejs;

import com.google.gson.JsonObject;
import com.kve.common.recipe.RecipeData;
import com.kve.common.recipetype.RecipeTypeDescriptor;
import com.kve.common.recipetype.RecipeTypeDescriptorRegistry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Writes a KubeJS script with one sample recipe per type of the given mods, to load on a real server and
 * check that each mod accepts it. Only runs with KVE_SERVER_CHECK_DIR.
 */
@EnabledIfEnvironmentVariable(named = "KVE_SERVER_CHECK_DIR", matches = ".+")
class ServerCheckScriptDump {

    /** Mods to test: KVE_SERVER_CHECK_MODS (comma-separated, or "all"); defaults to Mekanism, Ender IO and AE2. */
    private static boolean wanted(String mod) {
        String env = System.getenv("KVE_SERVER_CHECK_MODS");
        if (env == null || env.isBlank()) return Set.of("mekanism", "enderio", "ae2").contains(mod);
        if (env.trim().equals("all")) return true;
        return Set.of(env.replace(" ", "").split(",")).contains(mod);
    }

    /** Chemicals and fluids from each mod's real recipes, by type and slot. */
    private static final Map<String, String> CHEMICALS = Map.ofEntries(
            Map.entry("mekanism:chemical_infusing/left_gas_input", "mekanism:hydrogen"),
            Map.entry("mekanism:chemical_infusing/right_gas_input", "mekanism:chlorine"),
            Map.entry("mekanism:chemical_infusing/gas_output", "mekanism:hydrogen_chloride"),
            Map.entry("mekanism:crystallizing/gas_or_slurry_input", "mekanism:clean_copper"),
            Map.entry("mekanism:dissolution/gas_input", "mekanism:sulfuric_acid"),
            Map.entry("mekanism:dissolution/gas_or_slurry_output", "mekanism:dirty_copper"),
            Map.entry("mekanism:rotary/fluid_input", "mekanism:brine"),
            Map.entry("mekanism:rotary/gas_input", "mekanism:brine"),
            Map.entry("mekanism:rotary/gas_output", "mekanism:brine"),
            Map.entry("mekanism:rotary/fluid_output", "mekanism:brine"),
            Map.entry("mekanism:washing/fluid_input", "minecraft:water"),
            Map.entry("mekanism:washing/dirty_slurry_input", "mekanism:dirty_copper"),
            Map.entry("mekanism:washing/clean_slurry_output", "mekanism:clean_copper"),
            Map.entry("mekanism:separating/fluid_input", "mekanism:brine"),
            Map.entry("mekanism:separating/left_gas_output", "mekanism:sodium"),
            Map.entry("mekanism:separating/right_gas_output", "mekanism:chlorine"),
            Map.entry("mekanism:oxidizing/gas_output", "mekanism:sulfur_dioxide"),
            Map.entry("mekanism:painting/pigment_input", "mekanism:black"),
            Map.entry("mekanism:pigment_extracting/pigment_output", "mekanism:cyan"),
            Map.entry("mekanism:pigment_mixing/left_pigment_input", "mekanism:aqua"),
            Map.entry("mekanism:pigment_mixing/right_pigment_input", "mekanism:yellow"),
            Map.entry("mekanism:pigment_mixing/pigment_output", "mekanism:lime"),
            Map.entry("mekanism:reaction/fluid_input", "minecraft:water"),
            Map.entry("mekanism:reaction/gas_input", "mekanism:plutonium"),
            Map.entry("mekanism:reaction/gas_output", "mekanism:spent_nuclear_waste"),
            Map.entry("mekanism:centrifuging/gas_input", "mekanism:nuclear_waste"),
            Map.entry("mekanism:centrifuging/gas_output", "mekanism:plutonium"),
            Map.entry("mekanism:nucleosynthesizing/antiproton_gas_input", "mekanism:antimatter"),
            Map.entry("mekanism:activating/gas_input", "mekanism:nuclear_waste"),
            Map.entry("mekanism:activating/gas_output", "mekanism:polonium"),
            Map.entry("mekanism:evaporating/fluid_input", "minecraft:water"),
            Map.entry("mekanism:evaporating/fluid_output", "mekanism:brine"),
            Map.entry("mekanism:chemical_conversion/gas_output", "mekanism:bio"),
            Map.entry("mekanism:gas_conversion/gas_output", "mekanism:hydrogen"),
            Map.entry("mekanism:infusion_conversion/infuse_output", "mekanism:redstone"),
                        Map.entry("enderio:tank/fluid", "minecraft:water"));

    private static RecipeData.MachineSlot slotFor(String type, RecipeTypeDescriptor.SlotDef def) {
        RecipeData.MachineSlot m = new RecipeData.MachineSlot();
        if ("fluid".equalsIgnoreCase(def.type)) {
            m.type = RecipeData.MachineSlotType.FLUID;
            m.fluidId = CHEMICALS.getOrDefault(type + "/" + def.id, "minecraft:water");
            m.fluidAmount = 100;
        } else {
            String hint = (def.id + " " + (def.label == null ? "" : def.label)).toLowerCase(java.util.Locale.ROOT);
            // mob slots (summon, transformation): a spawn egg; the rest, blocks that are also items
            m.item = hint.contains("mob") || hint.contains("entity") || hint.contains("egg") || hint.contains("huevo")
                    ? new ItemStack(Items.COW_SPAWN_EGG)
                    : new ItemStack(def.isOutput() ? Items.STONE : Items.COBBLESTONE);
        }
        return m;
    }

    /** Types with their own editor (grid or steps): built the way that editor saves them. */
    private static RecipeData gridSample(RecipeTypeDescriptor d) {
        String t = d.recipeSerializer;
        if (!t.equals("create:mechanical_crafting") && !t.equals("twilightforest:uncrafting") && !t.equals("create:sequenced_assembly")) return null;
        RecipeData r = new RecipeData();
        r.recipeId = "check_" + t.replace(':', '_');
        r.type = RecipeData.RecipeType.CUSTOM_JSON;
        r.customTypeId = t;
        if (t.equals("create:sequenced_assembly")) {
            r.shapelessIngredients = new ArrayList<>(List.of(new ItemStack(Items.IRON_INGOT)));
            r.customExtraJson = "{\"transitionalItem\": {\"item\":\"create:incomplete_precision_mechanism\"}, \"loops\": 2,"
                    + "\"sequence\": [{\"type\":\"create:pressing\",\"ingredients\":[{\"item\":\"create:incomplete_precision_mechanism\"}],"
                    + "\"results\":[{\"item\":\"create:incomplete_precision_mechanism\"}]}],"
                    + "\"results\": [{\"item\":\"minecraft:gold_ingot\",\"chance\":1.0}]}";
            r.output = ItemStack.EMPTY;
            return r;
        }
        r.gridWidth = 3;
        r.gridHeight = 3;
        r.ingredients = new ArrayList<>();
        for (int i = 0; i < 9; i++) r.ingredients.add(i == 4 ? ItemStack.EMPTY : new ItemStack(Items.ARROW));
        r.output = new ItemStack(Items.TIPPED_ARROW, 8);
        if (t.equals("twilightforest:uncrafting")) r.customExtraJson = "{\"cost\": 4}";
        return r;
    }

    private static RecipeData sample(RecipeTypeDescriptor d) {
        RecipeData g = gridSample(d);
        if (g != null) return g;
        RecipeData r = new RecipeData();
        r.recipeId = "check_" + d.recipeSerializer.replace(':', '_');
        r.type = RecipeData.RecipeType.CUSTOM_MACHINE;
        r.customTypeId = d.recipeSerializer;
        if (d.slotLayout != null && !d.slotLayout.slots.isEmpty()) {
            for (RecipeTypeDescriptor.SlotDef def : d.slotLayout.slots) {
                (def.isOutput() ? r.machineOutputs : r.machineInputs).add(slotFor(d.recipeSerializer, def));
            }
        } else {
            // without a layout the editor uses the generic grid: one input and, if the type uses one, one output
            r.machineInputs.add(slotFor(d.recipeSerializer, new RecipeTypeDescriptor.SlotDef()));
            r.machineInputs.add(slotFor(d.recipeSerializer, new RecipeTypeDescriptor.SlotDef()));
            if (!d.noOutput) {
                RecipeTypeDescriptor.SlotDef out = new RecipeTypeDescriptor.SlotDef();
                out.role = "output";
                r.machineOutputs.add(slotFor(d.recipeSerializer, out));
            }
        }
        JsonObject extra = new JsonObject();
        for (RecipeTypeDescriptor.ExtraField f : d.extraFields) {
            if (f.defaultValue != null && !f.defaultValue.isBlank()) extra.addProperty(f.key, f.defaultValue);
        }
        if ("enderio:enchanting".equals(d.recipeSerializer)) extra.addProperty("enchantment", "minecraft:sharpness");
        r.customExtraJson = extra.toString();
        return r;
    }

    @Test
    void dump() throws Exception {
        Path dir = Path.of(System.getenv("KVE_SERVER_CHECK_DIR"));
        RecipeTypeDescriptorRegistry.setModLoadedCheckForTests(m -> false);
        RecipeTypeDescriptorRegistry.reload();
        StringBuilder js = new StringBuilder("// Shovel JS - prueba de recetas en servidor real\nServerEvents.recipes(event => {\n");
        List<String> ids = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (RecipeTypeDescriptor d : RecipeTypeDescriptorRegistry.all()) {
            if (d.unsupported || !wanted(d.effectiveModId())) continue;
            RecipeData r = sample(d);
            String body = KubeJSExporter.previewRecipeJS(r);
            if (!body.contains("event.custom(")) { skipped.add(d.recipeSerializer + ": " + body.trim().replace('\n', ' ')); continue; }
            js.append("  try {\n").append(body).append("  } catch (e) { console.error('SHOVEL_CHECK SCRIPT_ERROR ").append(d.recipeSerializer).append(" ' + e) }\n");
            java.util.regex.Matcher idm = java.util.regex.Pattern.compile("\\.id\\('([^']+)'\\)").matcher(body);
            ids.add((idm.find() ? idm.group(1) : "shovel_js:" + KubeJSExporter.sanitizeId(r.recipeId)) + "|" + d.recipeSerializer);
        }
        js.append("})\n\nServerEvents.loaded(event => {\n  const rm = event.server.recipeManager\n  const ids = [\n");
        for (String id : ids) js.append("    '").append(id).append("',\n");
        js.append("  ]\n  let ok = 0\n  ids.forEach(pair => {\n    const [id, type] = pair.split('|')\n"
                + "    if (rm.byKey(id).isPresent()) { ok++; console.info('SHOVEL_CHECK OK ' + type) }\n"
                + "    else console.error('SHOVEL_CHECK MISSING ' + type + ' (' + id + ')')\n  })\n"
                + "  console.info('SHOVEL_CHECK RESUMEN ' + ok + '/' + ids.length)\n})\n");
        Files.createDirectories(dir);
        Files.writeString(dir.resolve("shovel_check.js"), js.toString(), StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("shovel_check_skipped.txt"), String.join("\n", skipped), StandardCharsets.UTF_8);
        RecipeTypeDescriptorRegistry.setModLoadedCheckForTests(null);
    }
}
