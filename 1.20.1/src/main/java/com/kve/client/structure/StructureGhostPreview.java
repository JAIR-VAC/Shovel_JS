package com.kve.client.structure;

import com.kve.common.structure.StructureVoxelGrid;

import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Small static piece of shared client state: whether the ghost is armed, which grid it draws, and
 * where in the world it is anchored. It survives closing and reopening {@link StructureEditorScreen}
 * (a player arms the ghost, closes the editor to walk to the spot, and presses the anchor keybind
 * while looking at a block). {@link StructureGhostPreviewRenderer} reads it every frame;
 * {@link StructureEditorScreen} and {@link com.kve.client.keybind.KeyTickHandler} write it.
 * <p>
 * {@link #setGrid()} stores the SAME live {@link StructureVoxelGrid} the editor mutates, not a
 * snapshot, so edits show in the world preview immediately, like {@link StructureSceneRenderer}'s
 * viewport. Nothing here mutates the grid.
 */
@OnlyIn(Dist.CLIENT)
public final class StructureGhostPreview {

    private StructureGhostPreview() {}

    private static boolean enabled = false;
    private static StructureVoxelGrid grid = null;
    private static BlockPos anchor = null;

    public static boolean isEnabled() {
        return enabled && grid != null;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static StructureVoxelGrid getGrid() {
        return grid;
    }

    public static void setGrid(StructureVoxelGrid g) {
        grid = g;
    }

    public static BlockPos getAnchor() {
        return anchor;
    }

    public static void setAnchor(BlockPos pos) {
        if (pos != null && grid != null) {
            grid.normalizeOrigin();
        }
        anchor = pos == null ? null : pos.immutable();
    }

    public static boolean hasAnchor() {
        return anchor != null;
    }

    /** Fully resets; called when a different structure is loaded, since a stale ghost of the PREVIOUS structure at some world position would be misleading. */
    public static void clear() {
        enabled = false;
        grid = null;
        anchor = null;
    }
}
