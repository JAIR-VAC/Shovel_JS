package com.kve.common.recipetype;

import java.util.ArrayList;
import java.util.List;

/**
 * Describes ONE recipe serializer/type ("recipeSerializer", e.g. "mekanism:crushing" or "create:mixing")
 * beyond the generic ingredient/output shape KVE understands for CUSTOM_JSON and CUSTOM_MACHINE recipes:
 *
 *   - {@link #extraFields}: the type's extra fields (name, type, default, label), so the editor shows
 *     what's available without the player knowing the addon's JSON schema.
 *   - {@link #dedicatedCall}: if the addon exposes its own KubeJS builder (e.g.
 *     {@code event.recipes.mekanism.crushing(...)}), how to call it, so KVE emits that instead of the
 *     generic {@code event.custom({...})} when the addon is installed, like a hand-written script would.
 *
 * Pure data parsed from JSON by {@link RecipeTypeDescriptorRegistry}: nothing is hardcoded per mod, so
 * supporting a new recipe type is just adding a JSON file (see that class for the format and folders).
 */
public class RecipeTypeDescriptor {

    /** The recipe serializer/type id this describes, e.g. "mekanism:crushing". Matches RecipeData#customTypeId. */
    public String recipeSerializer = "";

    /** Human-friendly name shown in pickers, e.g. "Mekanism - Crushing". Falls back to recipeSerializer if blank. */
    public String displayName = "";

    /** Optional: which mod namespace/modid this belongs to, for grouping in pickers. Defaults to the namespace part of recipeSerializer if blank. */
    public String modId = "";

    /**
     * Optional item id (e.g. {@code "create:spout"}) of the real station this recipe type belongs to, shown
     * as the small icon in {@code CraftEditorScreen} (see {@code drawStationIcon}/{@code stationIcon}).
     * Blank means "not specified": {@code CraftEditorScreen} then guesses from the recipe type's path and
     * searches that mod's items, which fails when the station's name shares nothing with the type (Create's
     * "filling" is done by the "spout"). Set it whenever that happens.
     */
    public String stationItem = "";

    /** Whether {@link #stationItem} was given a value. */
    public boolean hasStationItem() { return stationItem != null && !stationItem.isBlank(); }

    public String stationBlockState = "";

    public List<StationBlock> stationStructure = new ArrayList<>();

    /** One block of {@link #stationStructure}. */
    public static class StationBlock {
        public int x, y, z;
        public String block = "";
        public String state = "";
    }

    /**
     * True for a recipe type whose real shape (checked against the mod's jar/source) doesn't fit KVE's
     * generic ingredient(s)/output raw-JSON model (customJson/customMachineJson in KubeJSExporter) and has no
     * dedicated export method either (e.g. 3+ levels of nesting, an array of sub-recipes, or slot data the
     * editor can't enter). When true, {@link com.kve.common.kubejs.KubeJSExporter} refuses to export any
     * recipe of this type and emits a comment explaining why, so a broken recipe is never written. Default
     * false.
     */
    public boolean unsupported = false;

    /** Human-readable reason shown in the export warning when {@link #unsupported}, e.g. the shape the codec needs and why KVE can't emit it. Shown verbatim, so keep it short and specific. */
    public String unsupportedReason = "";

    /** Whether {@link #unsupported} is set; like {@link #hasStationItem()}/{@link #hasCustomGrid()}. */
    public boolean isUnsupported() { return unsupported; }

    /**
     * The type produces no ITEM: it repairs the input item (aether:repairing), bans placing it (placement
     * bans) or only changes data (apotheosis:spawner_modifier/reforging). When true, CraftEditorScreen
     * doesn't require an output item to save. Default false.
     */
    public boolean noOutput = false;

    public boolean noIngredients = false;

    /**
     * The mod looks its recipe up BY ID, and that id must equal the output item's id. Ars Nouveau's Scribe's
     * Table does this: its UnlockGlyphButton calls {@code RecipeManager.byKey(spellPart.getRegistryName)},
     * so a glyph recipe saved as {@code crafteditor:<x>} loads but is never used. When true, the exporter
     * writes {@code .id('<output id>')}, and because KubeJS adds its recipes after the originals, the mod's
     * own recipe is replaced. Default false.
     */
    public boolean idFromOutput = false;

    public List<ExtraField> extraFields = new ArrayList<>();

    public DedicatedCall dedicatedCall = null;

    public com.google.gson.JsonObject rawJson = null;

    /** Whether {@link #rawJson} was declared (and parsed as an object). */
    public boolean hasRawJson() { return rawJson != null && rawJson.size() > 0; }

    /**
     * Types KVE exports in the mod's native format with its own Java builder (not a rawJson template): they
     * don't need the KubeJS addon. projecte:emc_value isn't even a recipe; it goes to a datapack file (see
     * ProjectEEmcExporter).
     */
    public static final java.util.Set<String> NATIVE_JAVA_TYPES = java.util.Set.of(
            "create:mechanical_crafting", "create:sequenced_assembly",
            "twilightforest:uncrafting", "projecte:emc_value", "projecte:world_transmutation");

    /** Exported natively (rawJson template or own Java builder), without needing a KubeJS addon. */
    public boolean hasNativeExport() { return hasRawJson() || NATIVE_JAVA_TYPES.contains(recipeSerializer); }

    public SlotLayout slotLayout = null;

    public int gridWidth = 0;
    public int gridHeight = 0;

    /** Whether both {@link #gridWidth} and {@link #gridHeight} were given a usable (positive) size. */
    public boolean hasCustomGrid() { return gridWidth > 0 && gridHeight > 0; }

    /**
     * True if this type declares a real {@link SlotLayout} (parsed and validated, see
     * {@code RecipeTypeDescriptorRegistry#parseSlotLayout}). Such a type uses the typed-slot machine editor
     * ({@code MachineRecipeEditScreen}), not the generic ItemStack grid ({@code CraftEditorScreen}), even if
     * it also sets {@link #gridWidth}/{@link #gridHeight}; a type should only rely on one of the two.
     */
    public boolean hasSlotLayout() { return slotLayout != null; }

    /**
     * Optional alternate presentation on top of the type's normal editor ({@link #slotLayout} for
     * {@code MachineRecipeEditScreen}, or the shaped grid for {@code CraftEditorScreen}). Blank = not
     * specified. Known values: {@code "ritual_ring"} (center item + ring of offerings + params panel +
     * output, for ritual/pedestal/altar types like Goety rituals or Ars Nouveau's Enchanting Apparatus, see
     * {@link #isRitualView()}) and {@code "node_grid"} (pannable/zoomable canvas for an open-ended NxN shaped
     * pattern like Create's Mechanical Crafter, see {@link #isNodeGridView()}). An unknown value is treated
     * as blank (see {@code RecipeTypeDescriptorRegistry#parseEditorView}), so a typo only loses the view.
     */
    public String editorView = "";

    /** True if {@link #editorView} is the ritual_ring view (MachineRecipeEditScreen-side, needs {@link #slotLayout}). */
    public boolean isRitualView() { return "ritual_ring".equalsIgnoreCase(editorView); }

    /** Same check, for call sites that just ask "should I use the ritual canvas". */
    public boolean hasRitualView() { return isRitualView(); }

    public boolean isNodeGridView() { return "node_grid".equalsIgnoreCase(editorView); }

    /** Settings for the ritual_ring view (only meaningful when {@link #hasRitualView()}). Never null when {@link #isRitualView()} is true: the registry always fills in defaults. */
    public RitualViewSettings ritualView = null;

    public String effectiveDisplayName() {
        return displayName != null && !displayName.isBlank() ? displayName : recipeSerializer;
    }

    public String effectiveModId() {
        if (modId != null && !modId.isBlank()) return modId;
        int i = recipeSerializer == null ? -1 : recipeSerializer.indexOf(':');
        return i > 0 ? recipeSerializer.substring(0, i) : "";
    }

    /** One extra field a recipe of this type has, beyond the generic ingredient(s)/output KVE already handles. */
    public static class ExtraField {
        public String key = "";
        /** One of: int, float, double, long, boolean, string, item, fluid_id. Informational for the editor UI; not enforced here. Describes ONE element's type - see {@link #repeatable}. */
        public String type = "string";
        /** Default value as a string (e.g. "100", "0.5", "true", "minecraft:iron_ingot"); the GUI parses it per {@link #type}. When {@link #repeatable} is true, this is the default for one element (the skeleton seeds a one-entry list with it). */
        public String defaultValue = "";
        /** Human label shown next to the field, e.g. "Processing Time (ticks)". Falls back to key if blank. */
        public String label = "";
        /** True if a recipe of this type is invalid without this field. Informational only (KVE doesn't block export on it). */
        public boolean required = false;
        public boolean repeatable = false;

        /**
         * For a field that holds a Mekanism chemical (gas, infuse_type, pigment, slurry; pipe-separated), like
         * {@link SlotDef#chemical}. Blank = not a chemical. {@code SemanticValidator} uses it to look the id up
         * in the chemical registry instead of Forge's fluids.
         */
        public String chemical = "";

        public java.util.List<String> options = java.util.List.of();

        /** Whether {@link #options} has at least one suggested value; if so the editor shows a cycle button for this field. */
        public boolean hasOptions() { return options != null && !options.isEmpty(); }

        public String effectiveLabel() {
            return label != null && !label.isBlank() ? label : key;
        }

        /** Whether this field's values are quoted as JSON strings (vs. emitted as bare numeric/boolean literals) based on {@link #type}. */
        public boolean isStringType() {
            return type == null || switch (type) {
                case "int", "float", "double", "long", "boolean" -> false;
                default -> true;
            };
        }

        private String elementLiteral() {
            String val = defaultValue == null ? "" : defaultValue;
            if (!isStringType()) return val.isEmpty() ? "0" : val;
            return "\"" + val + "\"";
        }

        /** The JSON literal to seed the "extra JSON" skeleton with for this field: a single value, or a one-element array if {@link #repeatable}. */
        public String skeletonValueLiteral() {
            return repeatable ? "[ " + elementLiteral() + " ]" : elementLiteral();
        }
    }

    /** Describes the addon's own dedicated KubeJS event builder for this recipe type, preferred over raw JSON when available. */
    public static class DedicatedCall {
        /** Forge modid that must be loaded for this call to be valid, e.g. "mekanism". Checked via ModList; use it when the mod being loaded is proof enough that the call exists (it lives in that jar, or in one always paired with it). */
        public String requiresMod = "";
        /**
         * Label for something that CANNOT be verified via ModList: a separate KubeJS addon jar whose modid isn't
         * confirmed, or a KJSPKG script package (e.g. kubejs-more-recipe-types, plain .js files in kubejs/) with
         * no modid at all. KVE never assumes these are present: the pack maker turns a label on in
         * {@code kubejs/config/kve_addon_flags.json} ({@link com.kve.common.recipetype.KveAddonFlags}), off by
         * default. A descriptor may set requiresMod, requiresAddon or both; with neither, the dedicated call is
         * never used.
         */
        public String requiresAddon = "";
        public String argsTemplate = "";
        /**
         * Optional per-extra-field call fragments, keyed by the extra field's `key`, e.g.
         * {"processingTime": ".processingTime({value})"}. Only fields BOTH present in the recipe's
         * customExtraJson AND listed here are appended (in {@link #extraFields} order) to build {extra} in
         * {@link #argsTemplate}.
         */
        public java.util.Map<String, String> extraFieldCallTemplates = new java.util.LinkedHashMap<>();
        /** If true (default), KVE emits this dedicated call instead of raw JSON whenever its gate(s) pass. If false, it's documentation only and raw JSON is always used. */
        public boolean preferOverRawJson = true;
        public boolean skipAutoId = false;
    }

    /** A custom, addon-shaped slot grid for {@link #slotLayout}. Pure data (an ordered list of {@link SlotDef}s); rendering/hit-testing lives in {@code MachineRecipeEditScreen}. */
    public static class SlotLayout {
        public List<SlotDef> slots = new ArrayList<>();

        public boolean unified = false;

        /**
         * When true, outputs share the same row/origin as inputs (like {@link #unified}) but WITHOUT the
         * pannable/zoomable canvas skin ({@code isStationCanvas} in {@code MachineRecipeEditScreen} depends only
         * on {@link #unified}), and the "Inputs"/"Outputs" labels are hidden. For a simple one-input/one-output
         * machine like {@code create:pressing} this gives a single row (input, render, arrow, output) like the
         * mod's GUI. Set {@link #arrow} explicitly with it: there's no vertical gap to center one in.
         * <p>
         * Ignored (treated as false) when {@link #unified} is also true.
         */
        public boolean sameRow = false;

        /**
         * Decorative only: draws a small fire icon under the {@link MachineStationPreview} render for stations
         * that need an external heat source (Cooking Pot over a campfire). Doesn't affect recipe data or
         * validation. False (the default) draws nothing.
         */
        public boolean heatSourceHint = false;

        /**
         * An icon slot tied to a free-text {@code extraField}, not to a real {@link SlotDef}, for an item that
         * isn't part of the recipe's {@code ingredient}/{@code results} (like {@code farmersdelight:cooking}'s
         * {@code container}, e.g. a bowl). Null (the default) draws nothing. When set,
         * {@code MachineRecipeEditScreen} draws an interactive item slot (click to type/paste the id, right-click
         * to clear) that reads and writes the raw value of {@link ExtraField#key} == {@link #extraFieldKey} in
         * the recipe's extra JSON; the extraField doesn't have to be of type "item".
         */
        public ContainerFieldSlot containerFieldSlot = null;

        /** Optional decorative progress arrow (vanilla furnace-style): never interactive, never affects slot indices. Null (the default) draws nothing. */
        public Arrow arrow = null;

        /**
         * Station canvas tanks whose value is NOT a {@link SlotDef} but a pair of {@link ExtraField}s (id +
         * amount), like {@link #containerFieldSlot} for fluids/chemicals. Several types store their gas/fluid as
         * extra fields (e.g. Mekanism compressing: "inputGas"/"inputGasAmount") referenced by their dedicated
         * call templates via {field:KEY}, so the canvas shows the machine's tank (click = pick, scroll = amount)
         * without changing the data model or the templates. Empty by default.
         */
        public List<FieldTank> fieldTanks = new ArrayList<>();

        /**
         * Decorative energy bar at the real position in the machine's GUI (Mekanism/Powah/Industrial Foregoing),
         * so an electric station is recognizable. If {@link EnergyBar#field} points to an extra field, the
         * tooltip shows its value; otherwise it says the consumption is set by the machine, not the recipe.
         * Null = not drawn.
         */
        public EnergyBar energyBar = null;

        public List<DecorItem> decorItems = new ArrayList<>();

        /** Short fixed texts on the station canvas (e.g. "Fuel", "Cold biome", "Right-click: copy") that explain the real station without leaving the editor. */
        public List<CanvasNote> notes = new ArrayList<>();

        /** Only input slots (valid only for {@link RecipeTypeDescriptor#noOutput} types: fuels, bans, soils...). */
        public boolean hasOnlyInputs() {
            if (slots.isEmpty()) return false;
            for (SlotDef s : slots) if (s.isOutput()) return false;
            return true;
        }

        /** A layout is only useful if it defines both sides of a recipe: with only inputs (or only outputs) the editor would have no way to add the other side. */
        public boolean hasAtLeastOneOfEachRole() {
            boolean hasInput = false, hasOutput = false;
            for (SlotDef s : slots) {
                if (s.isOutput()) hasOutput = true; else hasInput = true;
            }
            return hasInput && hasOutput;
        }
    }

    /**
     * A decorative progress arrow, in the same coordinate space as {@link SlotDef#x}/{@link SlotDef#y}
     * (section-relative when {@link SlotLayout#unified} is false, canvas-relative when true). Modeled on
     * the vanilla furnace arrow that connects "goes in here" to "comes out there" in most machine GUIs.
     */
    public static class Arrow {
        public int x = 0;
        public int y = 0;
        /** "right" or "down" - which way the arrow points. Anything else defaults to "right". */
        public String direction = "right";
    }

    /** See {@link SlotLayout#fieldTanks}. Positions use the same coordinate space as {@link SlotDef#x}/{@link SlotDef#y}. */
    public static class FieldTank {
        public int x = 0;
        public int y = 0;
        /** Tank height in px (width is always one slot). 0 = the editor's default tank height. */
        public int h = 0;
        /** Key of the {@link ExtraField} holding the fluid/chemical id. Required - a tank without it is dropped by the registry. */
        public String idField = "";
        /** Optional key of the {@link ExtraField} holding the amount (mB for fluids). Blank = the tank has no editable amount. */
        public String amountField = "";
        /** Same meaning as {@link SlotDef#chemical}: blank = Forge fluid, otherwise Mekanism chemical registry name(s) ("gas", "infuse_type", "pigment", "slurry", pipe-separated). */
        public String chemical = "";
        /** "input" or "output" - only affects color/tooltip wording, never data. */
        public String role = "input";
        /** Short caption for the tooltip, e.g. "Input gas". Falls back to {@link #idField}. */
        public String label = "";

        public boolean isOutput() { return "output".equalsIgnoreCase(role); }
        public boolean hasAmountField() { return amountField != null && !amountField.isBlank(); }
    }

    /** See {@link SlotLayout#decorItems}. Same coordinate space as {@link SlotDef#x}/{@link SlotDef#y}. */
    public static class DecorItem {
        public int x = 0;
        public int y = 0;
        /** Item id to show (e.g. "aether:ambrosium_shard"). An id that doesn't resolve (mod not installed) draws an empty locked slot. */
        public String item = "";
        /** Tooltip caption, e.g. "Altar fuel". Falls back to the item's own name. */
        public String label = "";
    }

    /** See {@link SlotLayout#notes}. */
    public static class CanvasNote {
        public int x = 0;
        public int y = 0;
        public String text = "";
        /** ARGB color; 0 = the editor's muted label color. */
        public int color = 0;
    }

    /** See {@link SlotLayout#energyBar}. */
    public static class EnergyBar {
        public int x = 0;
        public int y = 0;
        /** Bar size in px. Vertical when h >= w (Mekanism/Powah style), horizontal otherwise (Mekanism "horizontal power bar"). */
        public int w = 6;
        public int h = 54;
        /** Optional extra field key holding the recipe's own energy value (e.g. Powah "energy"). Blank = machine-defined consumption. */
        public String field = "";
        /** Unit shown in the tooltip ("FE", "J"...). */
        public String unit = "FE";

        public boolean hasField() { return field != null && !field.isBlank(); }
    }

    /** See {@link SlotLayout#containerFieldSlot}. */
    public static class ContainerFieldSlot {
        public int x = 0;
        public int y = 0;
        /** Key of the {@link ExtraField} this slot reads/writes (e.g. "container"). Required - a slot with a blank/missing key is dropped by the registry. */
        public String extraFieldKey = "";
        /** Short label drawn next to the slot (e.g. "Container"). Falls back to {@link #extraFieldKey} if blank. */
        public String label = "";
    }

    /** Settings for {@link #editorView} = {@code "ritual_ring"}. Parsed leniently by the registry: a malformed field falls back to its own default instead of invalidating the block. */
    public static class RitualViewSettings {
        /** Cap on how many offering slots the ring shows/accepts. Clamped 1..16 by the registry; defaults to 8. */
        public int maxOfferings = 8;
        /** If non-blank, the center item is edited as this {@link ExtraField} (an item-typed field on this descriptor) instead of a {@link #slotLayout} slot, e.g. Goety's "activationItem" or Ars Nouveau's "reagent". Wins over {@link #centerSlotId} when both are set. */
        public String centerField = "";
        /** If {@link #centerField} is blank, the center item comes from the {@link SlotDef} in {@link #slotLayout} with this id (the rest of that role's inputs form the ring). Ignored when {@link #centerField} is set. */
        public String centerSlotId = "";
        public boolean ringFromInputs = true;
        /**
         * Fixed offering positions, {x, y} in px from the center, in the SAME order the mod places its
         * ingredients (copied from its JEI view). Empty = uniform circle of {@link #maxOfferings}. With positions,
         * the offering cap is the number of positions and ingredient i goes to position i.
         */
        public java.util.List<int[]> positions = new java.util.ArrayList<>();

        public boolean hasPositions() { return positions != null && !positions.isEmpty(); }
        public boolean hasCenterField() { return centerField != null && !centerField.isBlank(); }
        public boolean hasCenterSlotId() { return centerSlotId != null && !centerSlotId.isBlank(); }
    }

    /**
     * One slot position in a {@link SlotLayout}. {@link #x}/{@link #y} are pixel offsets from the top-left of
     * the slot's own section (input or output; the two stay separated like the generic grid), not absolute
     * screen coordinates, so the layout renders correctly wherever the window is. When
     * {@link SlotLayout#unified} is true, both are relative to the shared canvas origin.
     */
    public static class SlotDef {
        public String id = "";
        /** "input" or "output" - which section (and which of {@code machineInputs}/{@code machineOutputs}) this slot belongs to. Case-insensitive; anything else makes the slot invalid. */
        public String role = "input";
        /** "item", "fluid", or "tag" - the type a fresh value picked at this position gets. Only a default (like {@link ExtraField#type}): the player can still clear and refill the slot with any type. */
        public String type = "item";
        /** Pixel X offset from the section's left edge (same origin the generic grid's column 0 uses). */
        public int x = 0;
        /** Pixel Y offset from the section's top edge (below the "Inputs"/"Outputs" label, same origin the generic grid's row 0 uses). */
        public int y = 0;
        /** True if a recipe of this type is invalid without this slot filled. Informational only, like {@link ExtraField#required}: KVE doesn't block export on it. */
        public boolean required = false;
        public boolean repeatable = false;
        /** True if this position renders as a tall vertical fluid tank (Create/Mekanism/Farmer's Delight style) instead of the 18x18 item square. Visual only: it is still a normal fluid slot. Only meaningful with {@code "type": "fluid"}. */
        public boolean tank = false;

        /**
         * For a {@code "fluid"} slot that in the real mod is a Mekanism chemical, not a Forge fluid: the Mekanism
         * registry name ("gas", "infuse_type", "pigment", "slurry", from mekanism.api.MekanismAPI), or several
         * separated by "|" when the machine accepts more than one (e.g. the Chemical Crystallizer takes gas OR
         * slurry). It decides which picker opens (Forge's fluid picker lists no gases) and the raw JSON key
         * ({@code {"gas": id}} vs {@code {"slurry": id}}). Blank (default) = normal fluid.
         */
        public String chemical = "";

        /** Optional tank height override in px (only for {@link #tank} slots), to match the real gauge size (e.g. Mekanism's 18x60 standard gauge). 0 = the editor's default. */
        public int h = 0;

        /** Optional short caption shown in this slot's tooltip (also while empty), e.g. "Left gas". Blank = none. */
        public String label = "";

        public int maxCount = 0;

        public boolean isChemical() { return chemical != null && !chemical.isBlank(); }

        public boolean isOutput() { return "output".equalsIgnoreCase(role); }

        /** True if this slot definition is well-formed enough to render: a real role and non-negative coordinates. The registry drops a bad entry instead of discarding the whole layout. */
        public boolean isValid() {
            return role != null && (role.equalsIgnoreCase("input") || role.equalsIgnoreCase("output")) && x >= 0 && y >= 0;
        }

        public String effectiveId(int fallbackIndex) {
            return id != null && !id.isBlank() ? id : (role + "_" + fallbackIndex);
        }
    }
}
