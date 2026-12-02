package com.kve.integration.kubejs;

import com.kve.integration.kubejs.MenuSlotProber;
import com.kve.common.blockrules.ExactToolRequirements;
import com.kve.common.kubejs.KubeJSExporter;
import com.kve.common.kubejs.KubeJSMobExporter;
import com.kve.common.mobrules.AllyRequirements;
import com.kve.common.mobrules.EnemyRequirements;
import com.kve.common.mobrules.MobBehaviorTypeFlags;
import com.kve.common.mobrules.AttackEffectRequirements;
import com.kve.common.mobrules.AttackEffectRule;
import com.kve.common.recipe.RecipeData;
import com.kve.common.worldgen.OreFeatureExporter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Global script binding registered as "ShovelAPI" by KveKubeJSPlugin. Each method is something a KubeJS
 * script can't do on its own, because KubeJS's API doesn't expose it or the logic lives inside one of
 * KVE's screens.
 *
 * Only loaded as a consequence of KveKubeJSPlugin#registerBindings, so importing NBT/etc classes here is
 * safe even though KVE doesn't hard-depend on KubeJS (see KveIntegrations).
 */
public class KveScriptAPI {

    private KveScriptAPI() {}

    public static CompoundTag mergeNbt(CompoundTag base, CompoundTag patch) {
        if (base == null || patch == null) return base;
        for (String key : patch.getAllKeys()) {
            Tag patchValue = patch.get(key);
            Tag baseValue = base.get(key);
            if (patchValue instanceof CompoundTag patchCompound && baseValue instanceof CompoundTag baseCompound) {
                mergeNbt(baseCompound, patchCompound);
            } else {
                base.put(key, patchValue.copy());
            }
        }
        return base;
    }

    public static boolean isValidEquipSlot(String slot) {
        return KubeJSMobExporter.isValidSlot(slot);
    }

    /**
     * Adds a new ore vein feature to world gen. Returns a list of
     * validation problems (empty = success, the datapack files were
     * written). Example:
     * <pre>
     * startup_scripts or server_scripts - either works, see caveat above
     * let errors = ShovelAPI.addOreFeature('kve:ruby_ore', 'kve:ruby_ore', 8, 6, -48, 32)
     * if (errors.length) console.error(errors.join(', '))
     * </pre>
     * @param id            namespaced id for the feature, e.g. "kve:ruby_ore"
     * @param oreBlock      the block placed by the vein, e.g. "kve:ruby_ore"
     * @param veinSize      blocks per vein (vanilla iron=9, diamond=8)
     * @param veinsPerChunk placement attempts per chunk (not a guaranteed count)
     * @param minY          lowest Y the vein can generate at
     * @param maxY          highest Y the vein can generate at
     */
    public static List<String> addOreFeature(String id, String oreBlock, int veinSize, int veinsPerChunk, int minY, int maxY) {
        OreFeatureExporter.OreFeature f = new OreFeatureExporter.OreFeature();
        f.id = id;
        f.oreBlock = oreBlock;
        f.veinSize = veinSize;
        f.veinsPerChunk = veinsPerChunk;
        f.minY = minY;
        f.maxY = maxY;
        return OreFeatureExporter.addOreFeature(f);
    }

    /** Same as the 6-arg {@link #addOreFeature()}, with control over the biome filter, replaceable-block tag, and air-exposure discard chance. */
    public static List<String> addOreFeature(String id, String oreBlock, int veinSize, int veinsPerChunk, int minY, int maxY,
                                              String biomeFilter, String replaceableTarget, double discardChanceOnAirExposure) {
        OreFeatureExporter.OreFeature f = new OreFeatureExporter.OreFeature();
        f.id = id;
        f.oreBlock = oreBlock;
        f.veinSize = veinSize;
        f.veinsPerChunk = veinsPerChunk;
        f.minY = minY;
        f.maxY = maxY;
        f.biomeFilter = biomeFilter;
        f.replaceableTarget = replaceableTarget;
        f.discardChanceOnAirExposure = discardChanceOnAirExposure;
        return OreFeatureExporter.addOreFeature(f);
    }

    public static List<String> addOreFeature(String id, String oreBlock, int veinSize, int veinsPerChunk, int minY, int maxY,
                                              String biomeFilter, String replaceableTarget, double discardChanceOnAirExposure,
                                              String heightDistribution, List<String> biomeFilters,
                                              String deepslateOreBlock, String deepslateReplaceableTarget) {
        OreFeatureExporter.OreFeature f = new OreFeatureExporter.OreFeature();
        f.id = id;
        f.oreBlock = oreBlock;
        f.veinSize = veinSize;
        f.veinsPerChunk = veinsPerChunk;
        f.minY = minY;
        f.maxY = maxY;
        f.biomeFilter = biomeFilter;
        f.replaceableTarget = replaceableTarget;
        f.discardChanceOnAirExposure = discardChanceOnAirExposure;
        if ("trapezoid".equalsIgnoreCase(heightDistribution)) {
            f.heightDistribution = OreFeatureExporter.OreFeature.HeightDistribution.TRAPEZOID;
        }
        if (biomeFilters != null && !biomeFilters.isEmpty()) {
            f.biomeFilters = new ArrayList<>(biomeFilters);
        }
        if (deepslateOreBlock != null && !deepslateOreBlock.isBlank()) {
            OreFeatureExporter.OreTarget extra = new OreFeatureExporter.OreTarget();
            extra.oreBlock = deepslateOreBlock;
            if (deepslateReplaceableTarget != null && !deepslateReplaceableTarget.isBlank()) {
                extra.replaceableTarget = deepslateReplaceableTarget;
            }
            f.extraTargets = List.of(extra);
        }
        return OreFeatureExporter.addOreFeature(f);
    }

    public static void removeOreFeature(String id) {
        OreFeatureExporter.removeOreFeature(id);
    }

    /**
     * From now on, {@code blockId} can only be broken (with drops) by a player holding exactly {@code itemId};
     * any other item is treated as "wrong tool" (very slow, no drops), whatever its tags. Re-registering the
     * same block replaces its requirement. Meant to be called every time the script runs; see
     * {@link #clearExactToolRequirements()} to clear old entries first.
     * <pre>
     * ShovelAPI.requireExactTool('kve:sealed_vault_door', 'kve:vault_key')
     * </pre>
     */
    public static void requireExactTool(String blockId, String itemId) {
        ExactToolRequirements.register(blockId, itemId);
    }

    public static void requireExactToolAny(String blockId, List<String> itemIds) {
        ExactToolRequirements.register(blockId, itemIds);
    }

    public static void removeExactToolRequirement(String blockId) {
        ExactToolRequirements.unregister(blockId);
    }

    /** Clears every exact-tool requirement. Call it at the top of the registration script before re-adding, so a line removed from the script takes effect on the next reload. */
    public static void clearExactToolRequirements() {
        ExactToolRequirements.clearAll();
    }

    /**
     * From now on, {@code blockId} can only be broken (with drops) by a player holding a netherite-tier tool,
     * enforced via Forge hooks ({@code NetheriteTierEnforcer}), like {@link #requireExactTool(String, String)}.
     * <pre>
     * ShovelAPI.requireNetheriteTier('kve:reinforced_vault_wall')
     * </pre>
     */
    public static void requireNetheriteTier(String blockId) {
        com.kve.common.blockrules.NetheriteTierRequirements.register(blockId);
    }

    public static void removeNetheriteTierRequirement(String blockId) {
        com.kve.common.blockrules.NetheriteTierRequirements.unregister(blockId);
    }

    /** Clears every netherite-tier requirement - same reload reasoning as {@link #clearExactToolRequirements()}. */
    public static void clearNetheriteTierRequirements() {
        com.kve.common.blockrules.NetheriteTierRequirements.clearAll();
    }

    // -----------------------------------------------------------------
    // Modded machine recipes WITHOUT that mod's KubeJS addon.
    //
    // A recipe for e.g. Mekanism's crusher or Create's mixer normally needs the mod's KubeJS addon (KubeJS
    // Mekanism, KubeJS Create...), which provides the typed builder (event.recipes.mekanism.crushing(...)).
    // Without it you hand-write raw JSON with event.custom({...}), with no helpers or validation.
    //
    // This uses the same engine as the GUI's Machine Recipe editor (RecipeType.CUSTOM_MACHINE + typed
    // MachineSlot inputs/outputs + KubeJSExporter's validation). It works for ANY recipe serializer id,
    // because it writes a datapack-style JSON through event.custom(), which is what the addon's builder
    // produces in the end. If a recipe_types descriptor (kubejs/data/kve/recipe_types/*.json) exists for
    // recipeTypeId, extraJson is validated against it; otherwise extraJson is accepted unchecked.
    // -----------------------------------------------------------------

    /** An ITEM slot for {@link #addMachineRecipe()}. Returns null (logged, not thrown, so a script loop building many slots doesn't stop at the first typo) if itemId isn't a registered item. */
    public static RecipeData.MachineSlot itemSlot(String itemId, int count) {
        ResourceLocation rl = ResourceLocation.tryParse(itemId);
        if (rl == null || !BuiltInRegistries.ITEM.containsKey(rl)) {
            com.kve.CraftEditorMod.LOGGER.error("[Shovel JS] ShovelAPI.itemSlot: unknown item id '{}'", itemId);
            return null;
        }
        Item item = BuiltInRegistries.ITEM.get(rl);
        RecipeData.MachineSlot slot = new RecipeData.MachineSlot();
        slot.type = RecipeData.MachineSlotType.ITEM;
        slot.item = new ItemStack(item, Math.max(1, count));
        return slot;
    }

    /** A FLUID slot for {@link #addMachineRecipe()}. fluidId's existence is checked when the recipe is saved, not here (as the GUI's SemanticValidator does). */
    public static RecipeData.MachineSlot fluidSlot(String fluidId, int amountMb) {
        RecipeData.MachineSlot slot = new RecipeData.MachineSlot();
        slot.type = RecipeData.MachineSlotType.FLUID;
        slot.fluidId = fluidId;
        slot.fluidAmount = amountMb;
        return slot;
    }

    /** A TAG slot for {@link #addMachineRecipe()} - {@code tagId} without the leading '#', e.g. "forge:ingots/gold". */
    public static RecipeData.MachineSlot tagSlot(String tagId, int count) {
        RecipeData.MachineSlot slot = new RecipeData.MachineSlot();
        slot.type = RecipeData.MachineSlotType.TAG;
        slot.tagId = tagId;
        slot.tagCount = Math.max(1, count);
        return slot;
    }

    /**
     * Adds (or replaces, if recipeId exists) a recipe for any modded machine's recipe type, addon or not.
     * Returns validation errors (empty = success; the recipe is live immediately, like any KubeJS recipe).
     * <pre>
     * ShovelAPI.addMachineRecipe(
     *     'kve:ruby_from_crushing',
     *     'mekanism:crushing',
     *     [ShovelAPI.itemSlot('kve:raw_ruby', 1)],
     *     [ShovelAPI.itemSlot('kve:ruby_dust', 4)]
     * )
     * </pre>
     * @param recipeId     namespaced id for the new recipe
     * @param recipeTypeId the modded recipe serializer id, e.g. "mekanism:crushing"
     * @param inputs       slots built with {@link #itemSlot()}/{@link #fluidSlot()}/{@link #tagSlot()} - null entries (a bad id) are skipped
     * @param outputs      same as inputs, for the result side
     */
    public static List<String> addMachineRecipe(String recipeId, String recipeTypeId, List<RecipeData.MachineSlot> inputs, List<RecipeData.MachineSlot> outputs) {
        return addMachineRecipe(recipeId, recipeTypeId, inputs, outputs, "");
    }

    /** Same as the 4-arg {@link #addMachineRecipe()}, plus a raw JSON object (as a string) merged into the recipe for fields the addon's builder would set: processing time, energy, chances, anything beyond ingredients/results. Validated against a recipe_types descriptor for recipeTypeId if one is registered. */
    public static List<String> addMachineRecipe(String recipeId, String recipeTypeId, List<RecipeData.MachineSlot> inputs, List<RecipeData.MachineSlot> outputs, String extraJson) {
        RecipeData d = new RecipeData();
        d.recipeId = recipeId;
        d.type = RecipeData.RecipeType.CUSTOM_MACHINE;
        d.customTypeId = recipeTypeId;
        d.customExtraJson = extraJson == null ? "" : extraJson;
        d.machineInputs = new ArrayList<>();
        if (inputs != null) for (RecipeData.MachineSlot s : inputs) if (s != null) d.machineInputs.add(s);
        d.machineOutputs = new ArrayList<>();
        if (outputs != null) for (RecipeData.MachineSlot s : outputs) if (s != null) d.machineOutputs.add(s);

        List<String> errors = KubeJSExporter.validateRecipe(d);
        if (!errors.isEmpty()) return errors;
        KubeJSExporter.saveRecipe(d);
        return List.of();
    }

    public static void removeMachineRecipe(String recipeId) {
        KubeJSExporter.deleteRecipe(recipeId);
    }

    /**
     * Registers one attack effect for {@code entityId}: whatever that mob hits in melee has {@code chance}
     * probability of receiving {@code effectId} for {@code durationTicks} at {@code amplifier}. Adds to what's
     * registered (a mob can have several, like the Mob Editor list); call {@link #clearAttackEffects(String)}
     * first to replace instead of accumulating on every reload.
     * <pre>
     * ShovelAPI.addAttackEffect('minecraft:zombie', 'minecraft:poison', 100, 0, 1.0)
     * </pre>
     * @param entityId      the attacking mob's entity id, e.g. "minecraft:zombie"
     * @param effectId      the potion effect id, e.g. "minecraft:poison"
     * @param durationTicks how long the effect lasts, in ticks (20 = 1 second)
     * @param amplifier     0 = level I, 1 = level II, etc.
     * @param chance        0.0-1.0 probability the effect is applied on any given hit
     */
    public static void addAttackEffect(String entityId, String effectId, int durationTicks, int amplifier, float chance) {
        AttackEffectRequirements.register(entityId, new AttackEffectRule(effectId, durationTicks, amplifier, chance));
    }

    public static void clearAttackEffects(String entityId) {
        AttackEffectRequirements.clear(entityId);
    }

    /** Clears every attack effect for every mob. Call it at the top of the registration script before re-adding, same reasoning as {@link #clearExactToolRequirements()}. */
    public static void clearAllAttackEffects() {
        AttackEffectRequirements.clearAll();
    }

    /**
     * Registers {@code allyEntityId} as an ally of {@code entityId}: neither can damage the other (checked
     * both ways, see {@code AllyRequirements#areAllies}). Adds to what's registered (a mob can have several,
     * like the Mob Editor's "Allies" list); call {@link #clearAllies(String)} first to replace instead of
     * accumulating on every reload.
     * <pre>
     * ShovelAPI.addAlly('minecraft:wolf', 'minecraft:fox')
     * </pre>
     * @param entityId     the mob's entity id, e.g. "minecraft:wolf"
     * @param allyEntityId the entity id it should never fight, e.g. "minecraft:fox"
     */
    public static void addAlly(String entityId, String allyEntityId) {
        AllyRequirements.register(entityId, allyEntityId);
    }

    /** Removes every ally relationship registered FROM {@code entityId}. */
    public static void clearAllies(String entityId) {
        AllyRequirements.clear(entityId);
    }

    /** Clears every ally relationship for every mob. Call it at the top of the registration script before re-adding, same reasoning as {@link #clearAllAttackEffects()}. */
    public static void clearAllAllies() {
        AllyRequirements.clearAll();
    }

    /**
     * Registers {@code enemyEntityId} as an enemy of {@code entityId}: either one always attacks the other on
     * sight (checked both ways, see {@code EnemyRequirements#areEnemies}). Adds to what's registered (a mob
     * can have several, like the Mob Editor's "Enemies" list); call {@link #clearEnemies(String)} first to
     * replace instead of accumulating on every reload.
     * <pre>
     * ShovelAPI.addEnemy('minecraft:cow', 'minecraft:zombie')
     * </pre>
     * @param entityId      the mob's entity id, e.g. "minecraft:cow"
     * @param enemyEntityId the entity id it should always attack on sight, e.g. "minecraft:zombie"
     */
    public static void addEnemy(String entityId, String enemyEntityId) {
        EnemyRequirements.register(entityId, enemyEntityId);
    }

    /** Removes every enemy relationship registered FROM {@code entityId}. */
    public static void clearEnemies(String entityId) {
        EnemyRequirements.clear(entityId);
    }

    /** Clears every enemy relationship for every mob. Call it at the top of the registration script before re-adding, same reasoning as {@link #clearAllAllies()}. */
    public static void clearAllEnemies() {
        EnemyRequirements.clearAll();
    }

    /**
     * Sets the extended behavior flags of {@code entityId} (see {@code MobBehaviorFlagsEnforcer} for the valid
     * list and what each does). Replaces whatever was set for that entityId instead of accumulating.
     * <pre>
     * ShovelAPI.setMobBehaviorFlags('minecraft:cow', ['HOSTILE', 'RANGED_ATTACK'])
     * </pre>
     * @param entityId the mob's entityId, e.g. "minecraft:cow"
     * @param flags    list of flags (String[] or JS array) - valid values:
     *                 GRIEFS, HOSTILE, NEUTRAL, PASSIVE, FLEES_PLAYER, RANGED_ATTACK
     */
    public static void setMobBehaviorFlags(String entityId, String[] flags) {
        MobBehaviorTypeFlags.clear(entityId);
        if (flags == null) return;
        MobBehaviorTypeFlags.register(entityId, new java.util.LinkedHashSet<>(java.util.Arrays.asList(flags)));
    }

    /** Removes every extended behavior flag of {@code entityId}. */
    public static void clearMobBehaviorFlags(String entityId) {
        MobBehaviorTypeFlags.clear(entityId);
    }

    /** Clears every extended behavior flag for every mob. Call it at the top of the registration script before re-adding, same reasoning as {@link #clearAllEnemies()}. */
    public static void clearAllMobBehaviorFlags() {
        MobBehaviorTypeFlags.clearAll();
    }

    /**
     * Probes {@code menuTypeId} (the addon's registered {@code MenuType} id, e.g. {@code "mekanism:crushing"};
     * not necessarily the recipe serializer id) and returns what it found as a plain script-friendly object:
     * <pre>
     * {
     *   success: boolean,
     *   reason: string | null,       // only set when success is false
     * slots: [ { x: int, y: int, role: "input"|"output" },... ]
     * }
     * </pre>
     * Always a PROPOSAL: this call writes nothing. Example:
     * <pre>
     * let probe = ShovelAPI.probeMenuSlots('mekanism:crushing')
     * if (probe.success) probe.slots.forEach(s => console.log(`${s.role} @ ${s.x},${s.y}`))
     * else console.log('could not probe: ' + probe.reason)
     * </pre>
     */
    public static Map<String, Object> probeMenuSlots(String menuTypeId) {
        MenuSlotProber.ProbeResult result = MenuSlotProber.probeMenuSlots(menuTypeId);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", result.success);
        out.put("reason", result.failureReason);

        List<Map<String, Object>> slots = new ArrayList<>();
        for (MenuSlotProber.ProbedSlot s : result.slots) {
            Map<String, Object> slotMap = new LinkedHashMap<>();
            slotMap.put("x", s.x);
            slotMap.put("y", s.y);
            slotMap.put("role", s.probableRole);
            slots.add(slotMap);
        }
        out.put("slots", slots);
        return out;
    }

    /** Clears every pack rule (and undoes the compostables); the script calls it first on every load. */
    public static void clearPackRules() {
        com.kve.common.packrules.PackRulesRuntime.clear();
    }

    /**
     * Makes an item compostable with {@code chance} (0-1) of raising one level, or removes it from the
     * compostables with 0.
     * <pre>ShovelAPI.setCompostable('minecraft:rotten_flesh', 0.3)</pre>
     */
    public static void setCompostable(String itemId, float chance) {
        com.kve.common.packrules.PackRulesRuntime.setCompostable(itemId, chance);
    }

    /**
     * Stops a mob from spawning. Empty {@code dimensionsCsv} = every dimension; {@code naturalOnly} = only the
     * world's natural spawning (spawners, eggs, commands and raids still work).
     * <pre>ShovelAPI.blockSpawn('minecraft:phantom', '', true)</pre>
     */
    public static void blockSpawn(String entityId, String dimensionsCsv, boolean naturalOnly) {
        com.kve.common.packrules.PackRulesRuntime.blockSpawn(entityId, dimensionsCsv, naturalOnly);
    }

    /**
     * Gamerule every world of the pack starts with. Applied once per world: if an admin changes it later
     * with /gamerule, it isn't reset.
     * <pre>ShovelAPI.defaultGameRule('doInsomnia', 'false')</pre>
     */
    public static void defaultGameRule(String rule, String value) {
        com.kve.common.packrules.PackRulesRuntime.defaultGameRule(rule, value);
    }
}
