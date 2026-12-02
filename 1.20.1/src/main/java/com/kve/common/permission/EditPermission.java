package com.kve.common.permission;

import java.util.function.BooleanSupplier;

/**
 * Runtime code that saves or exports state asks here whether the player may edit/apply. The editor
 * (kve_editor) wires these hooks to its ClientPermissionState at startup; without the editor nobody
 * edits, so the default doesn't matter.
 */
public final class EditPermission {
    private EditPermission() {}

    public static volatile BooleanSupplier canEdit = () -> true;
    public static volatile BooleanSupplier canApply = () -> true;

    public static boolean canEdit() { return canEdit.getAsBoolean(); }
    public static boolean canApply() { return canApply.getAsBoolean(); }
}
