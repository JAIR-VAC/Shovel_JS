package com.kve.integration.kubejs;

import net.minecraftforge.fml.ModList;

/**
 * Single place that answers "is KubeJS installed right now?".
 *
 * KVE has NO hard dependency on KubeJS (build.gradle: the KubeJS jar is compileOnly, never bundled or
 * required at runtime). The classes in com.kve.integration.kubejs.* import KubeJS classes freely, which is
 * fine because the JVM only loads a class when it is first used, not because another class imports it.
 *
 * Two rules keep that safe:
 *   1. Nothing outside com.kve.integration.kubejs may import a class from that package directly. The rest
 *      of KVE goes through the guarded static methods here (isLoaded()) and a method reference into the
 *      package, never an unguarded `new KveScriptEvents()`.
 *   2. KubeJSPlugin is only instantiated BY KubeJS (kubejs.plugins.txt), so without KubeJS nothing asks
 *      the classloader for KveKubeJSPlugin.
 *
 * This class has ZERO KubeJS imports on purpose, so it's safe to import from anywhere, on both sides,
 * with or without KubeJS.
 */
public final class KveIntegrations {

    private KveIntegrations() {}

    private static Boolean cached = null;

    /** True if the "kubejs" mod is present on this instance right now. */
    public static boolean isKubeJSLoaded() {
        if (cached == null) {
            cached = ModList.get().isLoaded("kubejs");
        }
        return cached;
    }
}
