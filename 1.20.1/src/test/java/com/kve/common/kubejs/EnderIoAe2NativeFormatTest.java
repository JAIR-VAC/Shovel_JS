package com.kve.common.kubejs;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.kve.common.recipe.RecipeData;
import com.kve.common.recipetype.RecipeTypeDescriptorRegistry;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Each case builds, from the editor slots, a recipe with the same shape as a real one from the jar
 * (EnderIO-1.20.1-6.2.18-beta, appliedenergistics2-forge-15.4.12; path in each test) and compares the
 * exported JSON.
 */
class EnderIoAe2NativeFormatTest {

    @BeforeEach
    void noModsLoaded() {
        RecipeTypeDescriptorRegistry.setModLoadedCheckForTests(m -> false);
        RecipeTypeDescriptorRegistry.reload();
    }

    @AfterEach
    void restore() {
        RecipeTypeDescriptorRegistry.setModLoadedCheckForTests(null);
    }

    private static RecipeData machine(String type) {
        RecipeData r = new RecipeData();
        r.recipeId = "native_test";
        r.type = RecipeData.RecipeType.CUSTOM_MACHINE;
        r.customTypeId = type;
        return r;
    }

    private static RecipeData.MachineSlot item(ItemStack s) {
        RecipeData.MachineSlot m = new RecipeData.MachineSlot();
        m.item = s;
        return m;
    }

    private static RecipeData.MachineSlot item(ItemStack s, double chance) {
        RecipeData.MachineSlot m = item(s);
        m.chance = chance;
        return m;
    }

    private static RecipeData.MachineSlot fluid(String id, int amount) {
        RecipeData.MachineSlot m = new RecipeData.MachineSlot();
        m.type = RecipeData.MachineSlotType.FLUID;
        m.fluidId = id;
        m.fluidAmount = amount;
        return m;
    }

    private static JsonObject exported(RecipeData r) {
        String js = KubeJSExporter.previewRecipeJS(r);
        int start = js.indexOf("event.custom(");
        int end = js.lastIndexOf(").id('shovel_js:");
        assertTrue(start >= 0 && end > start, "no event.custom(...) in:\n" + js);
        return JsonParser.parseString(js.substring(start + "event.custom(".length(), end)).getAsJsonObject();
    }

    private static void assertJson(String expected, JsonObject actual) {
        JsonObject e = JsonParser.parseString(expected).getAsJsonObject();
        assertEquals(e, actual, "\nexpected: " + e + "\nactual:   " + actual);
    }

    /** data/enderio/recipes/alloy_smelting/cake_base.json */
    @Test
    void enderIoAlloySmelting() {
        RecipeData r = machine("enderio:alloy_smelting");
        r.machineInputs.add(item(new ItemStack(Items.WHEAT, 3)));
        r.machineInputs.add(item(new ItemStack(Items.EGG)));
        r.machineOutputs.add(item(new ItemStack(Items.CAKE, 2)));
        r.customExtraJson = "{\"energy\": 2000, \"experience\": 0.3}";
        assertJson("{\"type\":\"enderio:alloy_smelting\",\"energy\":2000,\"experience\":0.3,"
                + "\"inputs\":[{\"count\":3,\"ingredient\":{\"item\":\"minecraft:wheat\"}},{\"count\":1,\"ingredient\":{\"item\":\"minecraft:egg\"}}],"
                + "\"result\":{\"count\":2,\"item\":\"minecraft:cake\"}}", exported(r));
    }

    /** data/enderio/recipes/sag_milling/allium.json; chance and optional are optional in the serializer. */
    @Test
    void enderIoSagMillingWithChances() {
        RecipeData r = machine("enderio:sag_milling");
        r.machineInputs.add(item(new ItemStack(Items.ALLIUM)));
        r.machineOutputs.add(item(new ItemStack(Items.MAGENTA_DYE), 0.8));
        r.machineOutputs.add(item(new ItemStack(Items.MAGENTA_DYE)));
        assertJson("{\"type\":\"enderio:sag_milling\",\"energy\":2400,\"input\":{\"item\":\"minecraft:allium\"},"
                + "\"outputs\":[{\"chance\":0.8,\"item\":{\"item\":\"minecraft:magenta_dye\"}},"
                + "{\"item\":{\"item\":\"minecraft:magenta_dye\"}}]}", exported(r));
    }

    /** data/enderio/recipes/tank_empty/glass_bottle.json */
    @Test
    void enderIoTank() {
        RecipeData r = machine("enderio:tank");
        r.machineInputs.add(item(new ItemStack(Items.EXPERIENCE_BOTTLE)));
        r.machineInputs.add(fluid("minecraft:water", 250));
        r.machineOutputs.add(item(new ItemStack(Items.GLASS_BOTTLE)));
        r.customExtraJson = "{\"is_emptying\": true}";
        assertJson("{\"type\":\"enderio:tank\",\"fluid\":{\"amount\":250,\"fluid\":\"minecraft:water\"},"
                + "\"input\":{\"item\":\"minecraft:experience_bottle\"},\"is_emptying\":true,"
                + "\"output\":{\"item\":\"minecraft:glass_bottle\"}}", exported(r));
    }

    /** data/enderio/recipes/enchanting/aqua_affinity.json */
    @Test
    void enderIoEnchanting() {
        RecipeData r = machine("enderio:enchanting");
        r.machineInputs.add(item(new ItemStack(Items.LILY_PAD)));
        r.customExtraJson = "{\"enchantment\": \"minecraft:aqua_affinity\"}";
        assertJson("{\"type\":\"enderio:enchanting\",\"cost_multiplier\":1,\"enchantment\":\"minecraft:aqua_affinity\","
                + "\"input\":{\"count\":1,\"ingredient\":{\"item\":\"minecraft:lily_pad\"}}}", exported(r));
    }

    /** data/enderio/recipes/soulbinding/animal_token.json: in 1.20.1 the experience goes in "exp". */
    @Test
    void enderIoSoulBindingUsesExp() {
        RecipeData r = machine("enderio:soul_binding");
        r.machineInputs.add(item(new ItemStack(Items.IRON_INGOT)));
        r.machineOutputs.add(item(new ItemStack(Items.GOLD_INGOT)));
        r.customExtraJson = "{\"mob_category\": \"creature\"}";
        assertJson("{\"type\":\"enderio:soul_binding\",\"energy\":12800,\"exp\":1,\"input\":{\"item\":\"minecraft:iron_ingot\"},"
                + "\"mob_category\":\"creature\",\"output\":{\"item\":\"minecraft:gold_ingot\"}}", exported(r));
    }

    /** data/ae2/recipes/inscriber/calculation_processor.json */
    @Test
    void ae2InscriberPress() {
        RecipeData r = machine("ae2:inscriber");
        r.machineInputs.add(item(new ItemStack(Items.DIAMOND)));
        r.machineInputs.add(item(new ItemStack(Items.REDSTONE)));
        r.machineInputs.add(item(new ItemStack(Items.QUARTZ)));
        r.machineOutputs.add(item(new ItemStack(Items.EMERALD)));
        r.customExtraJson = "{\"mode\": \"press\"}";
        assertJson("{\"type\":\"ae2:inscriber\",\"ingredients\":{\"bottom\":{\"item\":\"minecraft:quartz\"},"
                + "\"middle\":{\"item\":\"minecraft:redstone\"},\"top\":{\"item\":\"minecraft:diamond\"}},\"mode\":\"press\","
                + "\"result\":{\"item\":\"minecraft:emerald\"}}", exported(r));
    }

    /** data/ae2/recipes/entropy/cool/stone_cobblestone.json */
    @Test
    void ae2EntropyBlockToBlock() {
        RecipeData r = machine("ae2:entropy");
        r.machineInputs.add(item(new ItemStack(Items.STONE)));
        r.machineOutputs.add(item(new ItemStack(Items.COBBLESTONE)));
        assertJson("{\"type\":\"ae2:entropy\",\"input\":{\"block\":{\"id\":\"minecraft:stone\"}},\"mode\":\"cool\","
                + "\"output\":{\"block\":{\"id\":\"minecraft:cobblestone\"}}}", exported(r));
    }

    /** data/ae2/recipes/matter_cannon/matter_ball.json */
    @Test
    void ae2MatterCannonAmmo() {
        RecipeData r = machine("ae2:matter_cannon");
        r.machineInputs.add(item(new ItemStack(Items.IRON_NUGGET)));
        assertJson("{\"type\":\"ae2:matter_cannon\",\"ammo\":{\"item\":\"minecraft:iron_nugget\"},\"weight\":32.0}", exported(r));
        assertTrue(KubeJSExporter.validateRecipe(r).isEmpty(), KubeJSExporter.validateRecipe(r).toString());
    }
}
