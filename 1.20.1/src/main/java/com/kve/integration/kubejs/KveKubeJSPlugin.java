package com.kve.integration.kubejs;

import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.script.BindingsEvent;
import dev.latvian.mods.kubejs.script.ScriptType;
import dev.latvian.mods.kubejs.util.ClassFilter;

/**
 * The ONLY class KubeJS asks the classloader for, discovered via src/main/resources/kubejs.plugins.txt.
 * Without KubeJS nothing reads that file and this class is never loaded. See KveIntegrations.
 *
 * That doesn't make KubeJS optional at COMPILE time: javac must resolve every import and supertype, so
 * build.gradle declares KubeJS/Rhino/Architectury as `compileOnly` (matching mods.toml's
 * `modId=kubejs, mandatory=false`).
 *
 * KubeJS for 1.20.1 (the `2001` branch) differs from newer versions' dev.latvian.mods.kubejs.plugin.*:
 *   - KubeJSPlugin is a concrete CLASS at dev.latvian.mods.kubejs.KubeJSPlugin.
 *   - ClassFilter lives at dev.latvian.mods.kubejs.util.ClassFilter.
 *   - BindingsEvent is dev.latvian.mods.kubejs.script.BindingsEvent.
 *   - registerClasses() takes TWO params: (ScriptType, ClassFilter).
 */
public class KveKubeJSPlugin extends KubeJSPlugin {

    @Override
    public void registerClasses(ScriptType type, ClassFilter filter) {
        filter.allow(KveScriptAPI.class);
        filter.allow(com.kve.common.recipe.RecipeData.MachineSlot.class);
    }

    @Override
    public void registerBindings(BindingsEvent event) {
        event.add("ShovelAPI", KveScriptAPI.class);
    }

}
