package com.kve.common.customitem;

import com.kve.CraftEditorMod;
import com.kve.common.kubejs.SemanticValidator;

import java.util.ArrayList;
import java.util.List;

public final class CustomBlockDraft {

    /** namespace:path - the namespace is always {@link CraftEditorMod#NS}, like {@link CustomItemDraft#id}. */
    public String id = "";
    public String displayName = "";
    /** Absolute source path of the chosen texture PNG, or "" to use the bundled placeholder - same contract as {@link CustomItemDraft#texturePath}. */
    public String texturePath = "";
    public transient boolean texturePathTrusted = false;
    /** -1 = no override (KubeJS uses its BlockBuilder default, 1.5). */
    public float hardness = -1f;
 /** -1 = no override (KubeJS uses hardness as resistance unless .resistance() is called). */
    public float resistance = -1f;
    public boolean requiresTool = false;
    /** 0-15, -1 = no override (the block emits no light). */
    public int lightLevel = -1;

    /** Sounds KubeJS offers through a method of their own ({@code .woodSoundType()}...); "" = the default. */
    public static final String[] SOUNDS = {"", "wood", "stone", "gravel", "grass", "sand", "glass", "crop"};
    /** Tool that mines it fast (tag minecraft:mineable/...); "" = any. */
    public static final String[] TOOLS = {"", "pickaxe", "axe", "shovel", "hoe"};
    /** Minimum tool level (tag minecraft:needs_..._tool); "" = any. */
    public static final String[] TOOL_LEVELS = {"", "stone", "iron", "diamond"};

    public String sound = "";
    public String toolType = "";
    public String toolLevel = "";
    /** Like glass: see-through where the texture is transparent. */
    public boolean seeThrough = false;
    /** Can be walked through (like a plant). */
    public boolean noCollision = false;
    /** Slippery like ice. */
    public boolean slippery = false;
    /** Slows walking, like soul sand. */
    public boolean slow = false;
    /** Block tags separated by commas. */
    public String tags = "";

    public boolean exported = false;
    public long   createdAt = System.currentTimeMillis();
    public long   updatedAt = System.currentTimeMillis();

    public CustomBlockDraft() {}

    public CustomBlockDraft copy() {
        CustomBlockDraft c = new CustomBlockDraft();
        c.id = id;
        c.displayName = displayName;
        c.texturePath = texturePath;
        c.texturePathTrusted = texturePathTrusted;
        c.hardness = hardness;
        c.resistance = resistance;
        c.requiresTool = requiresTool;
        c.lightLevel = lightLevel;
        c.sound = sound;
        c.toolType = toolType;
        c.toolLevel = toolLevel;
        c.seeThrough = seeThrough;
        c.noCollision = noCollision;
        c.slippery = slippery;
        c.slow = slow;
        c.tags = tags;
        c.exported = exported;
        c.createdAt = createdAt;
        c.updatedAt = updatedAt;
        return c;
    }

    /** Bare path (no namespace) as typed by the player - same contract as {@link CustomItemDraft#path()}. */
    public String path() {
        int idx = id.indexOf(':');
        return idx >= 0 ? id.substring(idx + 1) : id;
    }

    /** Full namespace:path, always under {@link CraftEditorMod#NS}. */
    public String fullId() {
        String p = path();
        return p.isEmpty() ? "" : CraftEditorMod.NS + ":" + p;
    }

    /** Same split as {@link CustomItemDraft#validateDraft()}: the collision against the real registry lives in {@link CustomBlockExporter#validateForExport} because it needs bootstrapped registries. */
    public List<String> validateDraft() {
        List<String> errors = new ArrayList<>();
        String p = path();
        if (p.isBlank()) {
            errors.add(msg("gui.kve.blockcreator.id_invalid"));
        } else {
            errors.addAll(SemanticValidator.validateNamespacedIdFormat(fullId(), "id"));
        }
        if (displayName == null || displayName.isBlank()) {
            errors.add(msg("gui.kve.blockcreator.name_empty"));
        }
        if (hardness < -1f) {
            errors.add(msg("gui.kve.blockcreator.hardness_negative"));
        }
        if (resistance < -1f) {
            errors.add(msg("gui.kve.blockcreator.resistance_negative"));
        }
        if (lightLevel < -1 || lightLevel > 15) {
            errors.add(msg("gui.kve.blockcreator.light_range"));
        }
        for (String t : CustomItemDraft.splitTags(tags)) {
            if (net.minecraft.resources.ResourceLocation.tryParse(t) == null) {
                errors.add(msg("gui.kve.itemcreator.tag_invalid") + " " + t);
                break;
            }
        }
        return errors;
    }

    private static String msg(String key) {
        try { return com.kve.common.Lang.get(key); } catch (Throwable t) { return key; }
    }
}
