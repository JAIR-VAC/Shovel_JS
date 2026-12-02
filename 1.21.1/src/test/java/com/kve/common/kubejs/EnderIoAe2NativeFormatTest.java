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
 * (enderio-8.2.14-beta, appliedenergistics2-19.2.20; path in each test) and compares the exported JSON.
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

    private static RecipeData.MachineSlot tag(String id, int count) {
        RecipeData.MachineSlot m = new RecipeData.MachineSlot();
        m.type = RecipeData.MachineSlotType.TAG;
        m.tagId = id;
        m.tagCount = count;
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

    /** data/enderio/recipe/dark_steel_ingot_with_coal.json */
    @Test
    void enderIoAlloySmelting() {
        RecipeData r = machine("enderio:alloy_smelting");
        r.machineInputs.add(tag("c:ingots/iron", 1));
        r.machineInputs.add(item(new ItemStack(Items.COAL, 2)));
        r.machineOutputs.add(item(new ItemStack(Items.NETHERITE_INGOT, 2)));
        r.customExtraJson = "{\"energy\": 3200, \"experience\": 0.3}";
        assertJson("{\"type\":\"enderio:alloy_smelting\",\"energy\":3200,\"experience\":0.3,"
                + "\"inputs\":[{\"count\":1,\"tag\":\"c:ingots/iron\"},{\"count\":2,\"item\":\"minecraft:coal\"}],"
                + "\"output\":{\"count\":2,\"id\":\"minecraft:netherite_ingot\"}}", exported(r));
    }

    /** data/enderio/recipe/sag_milling/allium.json; empty bonus = the mod's default value. */
    @Test
    void enderIoSagMillingWithChances() {
        RecipeData r = machine("enderio:sag_milling");
        r.machineInputs.add(item(new ItemStack(Items.ALLIUM)));
        r.machineOutputs.add(item(new ItemStack(Items.MAGENTA_DYE), 0.8));
        r.machineOutputs.add(item(new ItemStack(Items.MAGENTA_DYE)));
        assertJson("{\"type\":\"enderio:sag_milling\",\"energy\":2400,\"input\":{\"item\":\"minecraft:allium\"},"
                + "\"outputs\":[{\"chance\":0.8,\"item\":{\"count\":1,\"id\":\"minecraft:magenta_dye\"}},"
                + "{\"item\":{\"count\":1,\"id\":\"minecraft:magenta_dye\"}}]}", exported(r));
    }

    /** data/enderio/recipe/tank_empty/glass_bottle.json */
    @Test
    void enderIoTank() {
        RecipeData r = machine("enderio:tank");
        r.machineInputs.add(item(new ItemStack(Items.EXPERIENCE_BOTTLE)));
        r.machineInputs.add(fluid("#c:experience", 250));
        r.machineOutputs.add(item(new ItemStack(Items.GLASS_BOTTLE)));
        r.customExtraJson = "{\"mode\": \"empty\"}";
        assertJson("{\"type\":\"enderio:tank\",\"fluid\":{\"amount\":250,\"tag\":\"c:experience\"},"
                + "\"input\":{\"item\":\"minecraft:experience_bottle\"},\"mode\":\"empty\","
                + "\"output\":{\"count\":1,\"id\":\"minecraft:glass_bottle\"}}", exported(r));
    }

    /** data/enderio/recipe/fermenting/fluid_cloud_seed_concentrated_still.json */
    @Test
    void enderIoVat() {
        RecipeData r = machine("enderio:vat_fermenting");
        r.machineInputs.add(fluid("minecraft:water", 1000));
        r.machineOutputs.add(fluid("minecraft:lava", 500));
        r.customExtraJson = "{\"left_reagent\": \"enderio:lightning_rod\", \"right_reagent\": \"enderio:wind_charges\", \"ticks\": 600}";
        assertJson("{\"type\":\"enderio:vat_fermenting\",\"input\":{\"amount\":1000,\"fluid\":\"minecraft:water\"},"
                + "\"left_reagent\":\"enderio:lightning_rod\",\"output\":{\"amount\":500,\"id\":\"minecraft:lava\"},"
                + "\"right_reagent\":\"enderio:wind_charges\",\"ticks\":600}", exported(r));
    }

    /** data/enderio/recipe/enchanting/aqua_affinity.json */
    @Test
    void enderIoEnchanting() {
        RecipeData r = machine("enderio:enchanting");
        r.machineInputs.add(item(new ItemStack(Items.LILY_PAD)));
        r.customExtraJson = "{\"enchantment\": \"minecraft:aqua_affinity\"}";
        assertJson("{\"type\":\"enderio:enchanting\",\"cost_multiplier\":1,\"enchantment\":\"minecraft:aqua_affinity\","
                + "\"input\":{\"count\":1,\"item\":\"minecraft:lily_pad\"}}", exported(r));
    }

    /** data/enderio/recipe/soulbinding/animal_token.json */
    @Test
    void enderIoSoulBindingOmitsEmptyOptionalFields() {
        RecipeData r = machine("enderio:soul_binding");
        r.machineInputs.add(item(new ItemStack(Items.IRON_INGOT)));
        r.machineOutputs.add(item(new ItemStack(Items.GOLD_INGOT)));
        r.customExtraJson = "{\"mob_category\": \"creature\"}";
        assertJson("{\"type\":\"enderio:soul_binding\",\"energy\":12800,\"experience\":1,\"input\":{\"item\":\"minecraft:iron_ingot\"},"
                + "\"mob_category\":\"creature\",\"output\":{\"count\":1,\"id\":\"minecraft:gold_ingot\"}}", exported(r));
    }

    /** data/ae2/recipe/inscriber/engineering_processor_press.json: no bottom press. */
    @Test
    void ae2InscriberWithoutBottom() {
        RecipeData r = machine("ae2:inscriber");
        r.machineInputs.add(item(new ItemStack(Items.DIAMOND)));
        r.machineInputs.add(item(new ItemStack(Items.IRON_BLOCK)));
        r.machineInputs.add(new RecipeData.MachineSlot());
        r.machineOutputs.add(item(new ItemStack(Items.DIAMOND)));
        assertJson("{\"type\":\"ae2:inscriber\",\"ingredients\":{\"middle\":{\"item\":\"minecraft:iron_block\"},"
                + "\"top\":{\"item\":\"minecraft:diamond\"}},\"mode\":\"inscribe\","
                + "\"result\":{\"count\":1,\"id\":\"minecraft:diamond\"}}", exported(r));
    }

    /** data/ae2/recipe/entropy/cool/stone_cobblestone.json */
    @Test
    void ae2EntropyBlockToBlock() {
        RecipeData r = machine("ae2:entropy");
        r.machineInputs.add(item(new ItemStack(Items.STONE)));
        r.machineOutputs.add(item(new ItemStack(Items.COBBLESTONE)));
        assertJson("{\"type\":\"ae2:entropy\",\"input\":{\"block\":{\"id\":\"minecraft:stone\"}},\"mode\":\"cool\","
                + "\"output\":{\"block\":{\"id\":\"minecraft:cobblestone\"}}}", exported(r));
    }

    /** data/ae2/recipe/matter_cannon/matter_ball.json */
    @Test
    void ae2MatterCannonAmmo() {
        RecipeData r = machine("ae2:matter_cannon");
        r.machineInputs.add(item(new ItemStack(Items.IRON_NUGGET)));
        assertJson("{\"type\":\"ae2:matter_cannon\",\"ammo\":{\"item\":\"minecraft:iron_nugget\"},\"weight\":32.0}", exported(r));
        assertTrue(KubeJSExporter.validateRecipe(r).isEmpty(), KubeJSExporter.validateRecipe(r).toString());
    }

    /** data/ae2/recipe/charger/charged_certus_quartz_crystal.json */
    @Test
    void ae2Charger() {
        RecipeData r = machine("ae2:charger");
        r.machineInputs.add(item(new ItemStack(Items.QUARTZ)));
        r.machineOutputs.add(item(new ItemStack(Items.AMETHYST_SHARD)));
        assertJson("{\"type\":\"ae2:charger\",\"ingredient\":{\"item\":\"minecraft:quartz\"},"
                + "\"result\":{\"count\":1,\"id\":\"minecraft:amethyst_shard\"}}", exported(r));
    }
}
