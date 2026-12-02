package com.kve.common.recipetype;

import com.kve.CraftEditorMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Checks Shovel JS's recipe types against the installed mods: the serializer must exist and the station
 * item must exist. A failure usually means the mod changed version and the descriptor is out of date.
 */
public final class RecipeTypeCompatCheck {
    private RecipeTypeCompatCheck() {}

    public enum Problem { SERIALIZER_MISSING, STATION_MISSING }

    public record Issue(String modId, String recipeType, Problem problem, String detail) {}

    /** Types that aren't recipes: written as the mod's data files, they have no serializer. */
    private static final Set<String> NOT_RECIPES = Set.of(
            "projecte:emc_value", "projecte:world_transmutation",
            "twilightforest:crumble_horn", "twilightforest:transformation_powder");

    private static List<Issue> cache;

    public static synchronized List<Issue> run() {
        if (cache == null) {
            RecipeTypeDescriptorRegistry.loadIfNeeded();
            cache = check(RecipeTypeDescriptorRegistry.all(),
                    RecipeTypeDescriptorRegistry::isModLoadedViaForgePublic,
                    id -> BuiltInRegistries.RECIPE_SERIALIZER.containsKey(id),
                    id -> BuiltInRegistries.ITEM.containsKey(id));
        }
        return cache;
    }

    /** Logs the recipe types that don't match the installed mods; never stops startup. */
    public static void logAtStartup() {
        try {
            List<Issue> issues = run();
            if (issues.isEmpty()) return;
            CraftEditorMod.LOGGER.warn("[Shovel JS] {} tipos de receta no coinciden con los mods instalados (ver Informe por mod):", issues.size());
            for (Issue i : issues) CraftEditorMod.LOGGER.warn("[Shovel JS]   {} {}: {}", i.modId(), i.problem(), i.detail());
        } catch (RuntimeException e) {
            CraftEditorMod.LOGGER.warn("[Shovel JS] no se pudieron revisar los tipos de receta: {}", e.toString());
        }
    }

    public static List<Issue> forMod(String modId) {
        List<Issue> out = new ArrayList<>();
        for (Issue i : run()) if (i.modId().equals(modId)) out.add(i);
        return out;
    }

    static List<Issue> check(Iterable<RecipeTypeDescriptor> descriptors, Predicate<String> modLoaded,
                             Predicate<ResourceLocation> serializerExists, Predicate<ResourceLocation> itemExists) {
        List<Issue> out = new ArrayList<>();
        for (RecipeTypeDescriptor d : descriptors) {
            if (d.unsupported || d.recipeSerializer == null) continue;
            ResourceLocation ser = ResourceLocation.tryParse(d.recipeSerializer);
            if (ser == null) continue;
            String mod = d.effectiveModId();
            // the serializer may live in another namespace of the same mod (apothic_spawners inside Apotheosis)
            if (!modLoaded.test(mod) || !modLoaded.test(ser.getNamespace())) continue;
            boolean isRecipe = d.hasRawJson() && !NOT_RECIPES.contains(d.recipeSerializer);
            if (isRecipe && !serializerExists.test(ser)) {
                out.add(new Issue(mod, d.recipeSerializer, Problem.SERIALIZER_MISSING, d.recipeSerializer));
            }
            if (d.stationItem != null && !d.stationItem.isBlank()) {
                ResourceLocation st = ResourceLocation.tryParse(d.stationItem);
                if (st != null && !itemExists.test(st)) {
                    out.add(new Issue(mod, d.recipeSerializer, Problem.STATION_MISSING, d.stationItem));
                }
            }
        }
        return out;
    }
}
