package com.kve.common.structure;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;

/**
 * Saves the {@link StructureSpawnCapRuntime} markers to disk (world save folder,
 * {@code data/kve_spawn_caps.dat} per dimension, the same vanilla {@link SavedData} mechanism as
 * {@code MapItemSavedData}) so they survive a server restart. Without it, a marker registered via
 * {@code StructureWorldIO#place} would stop spawning after a restart until the structure was generated
 * again.
 */
public final class StructureSpawnCapSavedData extends SavedData {

    public static final String ID = "shovel_js_spawn_caps";

    /** A marker already resolved to world coordinates, ready for {@link StructureSpawnCapRuntime#register}. */
    public static final class PersistedMarker {
        public final BlockPos pos;
        public final StructureSpawnCap cap;

        public PersistedMarker(BlockPos pos, StructureSpawnCap cap) {
            this.pos = pos;
            this.cap = cap;
        }
    }

    private final List<PersistedMarker> markers = new ArrayList<>();

    public static StructureSpawnCapSavedData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(StructureSpawnCapSavedData::new, StructureSpawnCapSavedData::load, null), ID);
    }

    public List<PersistedMarker> markersView() {
        return markers;
    }

    /** Adds and marks dirty so the next autosave writes it; the caller (Runtime) has already deduplicated. */
    public void add(BlockPos pos, StructureSpawnCap cap) {
        markers.add(new PersistedMarker(pos.immutable(), cap));
        setDirty();
    }

    private static StructureSpawnCapSavedData load(CompoundTag root, net.minecraft.core.HolderLookup.Provider registries) {
        StructureSpawnCapSavedData data = new StructureSpawnCapSavedData();
        ListTag list = root.getList("markers", 10 );
        for (int i = 0; i < list.size(); i++) {
            CompoundTag entry = list.getCompound(i);
            ListTag posTag = entry.getList("pos", 3 );
            if (posTag.size() < 3) continue;
            BlockPos pos = new BlockPos(posTag.getInt(0), posTag.getInt(1), posTag.getInt(2));

            CompoundTag capTag = entry.getCompound("cap");
            StructureSpawnCap cap = new StructureSpawnCap();
            cap.entityId = capTag.getString("entity");
            cap.minSpawnDelayTicks = capTag.getInt("minSpawnDelayTicks");
            cap.maxSpawnDelayTicks = capTag.getInt("maxSpawnDelayTicks");
            cap.spawnCount = capTag.getInt("spawnCount");
            cap.maxNearbyEntities = capTag.getInt("maxNearbyEntities");
            cap.requiredPlayerRange = capTag.getInt("requiredPlayerRange");
            cap.spawnRange = capTag.getInt("spawnRange");
            cap.minLightLevel = capTag.getInt("minLightLevel");
            cap.maxLightLevel = capTag.getInt("maxLightLevel");
            cap.blockOnPeaceful = capTag.getBoolean("blockOnPeaceful");
            cap.blockInDaylight = capTag.getBoolean("blockInDaylight");

            data.markers.add(new PersistedMarker(pos, cap));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag root, net.minecraft.core.HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (PersistedMarker m : markers) {
            CompoundTag entry = new CompoundTag();
            ListTag posTag = new ListTag();
            posTag.add(net.minecraft.nbt.IntTag.valueOf(m.pos.getX()));
            posTag.add(net.minecraft.nbt.IntTag.valueOf(m.pos.getY()));
            posTag.add(net.minecraft.nbt.IntTag.valueOf(m.pos.getZ()));
            entry.put("pos", posTag);

            CompoundTag capTag = new CompoundTag();
            capTag.putString("entity", m.cap.entityId);
            capTag.putInt("minSpawnDelayTicks", m.cap.minSpawnDelayTicks);
            capTag.putInt("maxSpawnDelayTicks", m.cap.maxSpawnDelayTicks);
            capTag.putInt("spawnCount", m.cap.spawnCount);
            capTag.putInt("maxNearbyEntities", m.cap.maxNearbyEntities);
            capTag.putInt("requiredPlayerRange", m.cap.requiredPlayerRange);
            capTag.putInt("spawnRange", m.cap.spawnRange);
            capTag.putInt("minLightLevel", m.cap.minLightLevel);
            capTag.putInt("maxLightLevel", m.cap.maxLightLevel);
            capTag.putBoolean("blockOnPeaceful", m.cap.blockOnPeaceful);
            capTag.putBoolean("blockInDaylight", m.cap.blockInDaylight);
            entry.put("cap", capTag);

            list.add(entry);
        }
        root.put("markers", list);
        return root;
    }
}
