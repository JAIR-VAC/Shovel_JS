package com.kve.common.recipe;

import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.List;

public class RecipeData {

    public enum RecipeType {
        VANILLA_SHAPED,
        VANILLA_SHAPELESS,
        EC_TABLE_SHAPED,
        EC_TABLE_SHAPELESS,
        EC_ENDER_SHAPED,
        EC_ENDER_SHAPELESS,
        EC_FLUX_SHAPED,
        EC_FLUX_SHAPELESS,
        EC_COMBINATION,
        CUSTOM_JSON,
        CUSTOM_MACHINE
    }

    public enum ECTableTier { BASIC, ADVANCED, ELITE, ULTIMATE }

    public enum MachineSlotType { ITEM, FLUID, TAG }

    /** One input or output slot of a {@link RecipeType#CUSTOM_MACHINE} recipe. Only the fields relevant to {@link #type} are used when exporting. */
    public static class MachineSlot {
        public MachineSlotType type = MachineSlotType.ITEM;

        public ItemStack item = ItemStack.EMPTY;

        public String fluidId = "";
        public int fluidAmount = 1000;

        public String tagId = "";
        public int tagCount = 1;

        public int ringSlot = -1;

        /**
         * Drop chance for OUTPUT slots only, 0.0-1.0 (clamped like {@link RecipeData#secondaryOutputChance}, see
         * {@code KubeJSExporter#clampChance}). 1.0 (the default) means "always drops" and is never emitted (see
         * {@code KubeJSExporter#machineSlotFragment}), so only a slot set below 100% gets a {@code chance} key.
         * Ignored on input slots; it lives on the shared class because {@link MachineSlot} is used for both
         * roles in {@code MachineRecipeEditScreen} and the exporters.
         */
        public double chance = 1.0;

        public MachineSlot copy() {
            MachineSlot c = new MachineSlot();
            c.type = type;
            c.item = item.copy();
            c.fluidId = fluidId; c.fluidAmount = fluidAmount;
            c.tagId = tagId; c.tagCount = tagCount;
            c.ringSlot = ringSlot;
            c.chance = chance;
            return c;
        }
    }

    public String recipeId = "";

    /** Broken tags (no items loaded) that ExistingRecipeLoader replaced with a real item when opening the recipe ("#forge:gems/diamond -> minecraft:diamond"). Only to warn the player; not saved. */
    public transient java.util.List<String> repairedTags = new java.util.ArrayList<>();
    public boolean enabled = true;
    public String  category = "";
    /** Free-form team notes: exported as "// note:" comments above the recipe. */
    public String  notes = "";
    public RecipeType type = RecipeType.VANILLA_SHAPED;
    public ECTableTier ecTier = ECTableTier.BASIC;

    public List<ItemStack> ingredients = new ArrayList<>();
    public int gridWidth  = 3;
    public int gridHeight = 3;

    public List<ItemStack> shapelessIngredients = new ArrayList<>();

    public ItemStack output = ItemStack.EMPTY;

    public long ecPowerRequired = 1_000_000L;
    public int  ecCraftingTime  = 200;

    public ItemStack combinationCenter = ItemStack.EMPTY;
    public List<ItemStack> combinationPedestals = new ArrayList<>();
    public long combinationRfCost = 50_000L;
    public long combinationRfRate = 1_000L;

    public String customTypeId    = "";
    public String customExtraJson = "";

    /**
     * Optional bonus output with a drop chance, emitted as {@code secondaryOutput}/{@code secondaryChance}
     * in the generated raw JSON (the naming the Thermal/Immersive Engineering {@code RecipeTypeDescriptor}s
     * use). Only meaningful for {@link RecipeType#CUSTOM_JSON}: vanilla/EC crafting recipes can't give back
     * a second item.
     */
    public ItemStack secondaryOutput = ItemStack.EMPTY;
    public double    secondaryOutputChance = 0.5;

    /** Typed slots for {@link RecipeType#CUSTOM_MACHINE}; unused by every other type. */
    public List<MachineSlot> machineInputs  = new ArrayList<>();
    public List<MachineSlot> machineOutputs = new ArrayList<>();
}