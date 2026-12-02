package com.kve.client.permission;

import com.kve.common.permission.KvePermissionRole;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Client-side cache of "what can I do with KVE right now". Every gated entry point (KeyTickHandler,
 * MainMenuScreen, CraftEditorState's mutating methods, RecipeSubsetIO) reads this instead of talking
 * to the network.
 *
 * Resolution order, cheapest/safest first:
 *   1. Singleplayer or an integrated (non-dedicated) server -> always ADMIN. The common case (a player
 *      editing their own world), which keeps the permission system invisible to them.
 *   2. Connected to a real multiplayer server -> fail-closed to NONE until a
 *      {@code PermissionSyncPacket} arrives, then whatever the server said.
 *
 * A server without this mod's networking never replies, so the client stays at NONE: the safer
 * default for a shared server, at the cost of needing the mod on both sides to edit in multiplayer.
 */
public final class ClientPermissionState {

    private ClientPermissionState() {}

    private static volatile KvePermissionRole cachedRole = null;
    private static volatile boolean requested = false;

    /** Called when a sync arrives (already moved to the client thread by the packet handler). */
    public static void onSync(KvePermissionRole role) {
        cachedRole = role;
    }

    public static void requestIfNeeded() {
        if (isIntegratedTrusted()) return;
        if (Minecraft.getInstance().getConnection() == null) return;
        if (!requested) {
            requested = true;
            com.kve.common.network.KVENetwork.requestPermissionRefresh();
        }
    }

    public static void reset() {
        cachedRole = null;
        requested = false;
    }

    @OnlyIn(Dist.CLIENT)
    private static boolean isIntegratedTrusted() {
        Minecraft mc = Minecraft.getInstance();
        return mc.getSingleplayerServer() != null;
    }

    public static KvePermissionRole currentRole() {
        if (isIntegratedTrusted()) return KvePermissionRole.ADMIN;
        requestIfNeeded();
        return cachedRole != null ? cachedRole : KvePermissionRole.NONE;
    }

    public static boolean canView() { return currentRole().atLeast(KvePermissionRole.VIEW); }
    public static boolean canEdit() { return currentRole().atLeast(KvePermissionRole.EDIT); }

    /**
     * EDIT can draft and Save (queue) changes, but only ADMIN can Apply the queue to disk, the real
     * server-visible write. Discard is not gated by this: it only clears the player's own local draft
     * queue and never touches disk, so each screen's EDIT checks are enough.
     */
    public static boolean canApply() { return currentRole().atLeast(KvePermissionRole.ADMIN); }

    public static boolean isResolved() {
        return isIntegratedTrusted() || cachedRole != null;
    }
}
