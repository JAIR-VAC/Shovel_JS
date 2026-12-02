package com.kve.common.mobrules;

import com.kve.common.kubejs.KubeJSMobExporter;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Cached entity type ids for the mobrules enforcers, some of which look them up on every tick of every
 * mob. EntityTypes don't change at runtime, so the id string is computed once per type and reused (its
 * hash stays cached too).
 */
public final class MobTypeIds {
    private MobTypeIds() {}

    private static final ConcurrentHashMap<EntityType<?>, String> IDS = new ConcurrentHashMap<>();
    private static final String NONE = "";

    /** "namespace:path" id of the type, or null if it isn't registered. */
    public static String idOf(EntityType<?> type) {
        String id = IDS.computeIfAbsent(type, t -> {
            ResourceLocation rl = BuiltInRegistries.ENTITY_TYPE.getKey(t);
            return rl == null ? NONE : rl.toString();
        });
        return id.isEmpty() ? null : id;
    }

    public static String idOf(Entity entity) {
        return entity == null ? null : idOf(entity.getType());
    }

    /** The enabled Mob Editor MobEntry for this entity (never players), or null. */
    public static KubeJSMobExporter.MobEntry entryFor(Entity entity) {
        if (!KubeJSMobExporter.hasAppliedEntries()) return null;
        if (!(entity instanceof LivingEntity) || entity instanceof Player) return null;
        String id = idOf(entity.getType());
        if (id == null) return null;
        KubeJSMobExporter.MobEntry e = KubeJSMobExporter.getAppliedEntry(id);
        return e != null && e.enabled ? e : null;
    }
}
