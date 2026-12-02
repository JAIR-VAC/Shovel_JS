package com.kve.common.structure;

public enum StructureTerrainAdjustment {
    NONE,
    /** Shifts origin.y so the structure's lowest point sits on the real terrain (doesn't float). */
    BURY,
    BEARD_THIN,
    BEARD_BOX,
    ENCAPSULATE,
    BIOME_BLEND;

    public static StructureTerrainAdjustment parse(String raw) {
        if (raw == null || raw.isEmpty()) return NONE;
        try {
            return valueOf(raw);
        } catch (IllegalArgumentException ex) {
            return NONE;
        }
    }

    public StructureTerrainAdjustment next() {
        StructureTerrainAdjustment[] v = values();
        return v[(ordinal() + 1) % v.length];
    }
}
