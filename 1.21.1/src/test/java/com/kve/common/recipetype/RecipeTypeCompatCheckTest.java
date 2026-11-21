package com.kve.common.recipetype;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RecipeTypeCompatCheckTest {

    private static RecipeTypeDescriptor desc(String serializer, String station, boolean raw) {
        RecipeTypeDescriptor d = new RecipeTypeDescriptor();
        d.recipeSerializer = serializer;
        d.stationItem = station;
        if (raw) d.rawJson = JsonParser.parseString("{\"input\": \"$slot:input:ingredient\"}").getAsJsonObject();
        return d;
    }

    private static List<RecipeTypeCompatCheck.Issue> check(List<RecipeTypeDescriptor> ds, Set<String> serializers, Set<String> items) {
        return RecipeTypeCompatCheck.check(ds, m -> !m.equals("absent"),
                id -> serializers.contains(id.toString()), id -> items.contains(id.toString()));
    }

    @Test
    void reportsMissingSerializerAndStation() {
        var issues = check(List.of(desc("mod:gone", "mod:machine", true), desc("mod:ok", "mod:old_machine", true)),
                Set.of("mod:ok"), Set.of("mod:machine"));
        assertEquals(2, issues.size());
        assertEquals(RecipeTypeCompatCheck.Problem.SERIALIZER_MISSING, issues.get(0).problem());
        assertEquals("mod:old_machine", issues.get(1).detail());
    }

    @Test
    void skipsModsNotInstalledAndNonRecipeTypes() {
        var issues = check(List.of(desc("absent:x", "absent:y", true),
                        desc("twilightforest:crumble_horn", "", true),
                        desc("mod:addon_only", "", false)),
                Set.of(), Set.of());
        assertTrue(issues.isEmpty(), issues.toString());
    }
}
