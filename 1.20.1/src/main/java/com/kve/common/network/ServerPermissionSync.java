package com.kve.common.network;

import com.kve.CraftEditorMod;
import com.kve.common.permission.KvePermissionManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Registered on {@code MinecraftForge.EVENT_BUS} on both sides (it only touches server-side types, and
 * only acts when the joining entity is a ServerPlayer). Pushes the player's resolved
 * {@link com.kve.common.permission.KvePermissionRole} as soon as they join, so the client doesn't have to
 * ask first.
 */
public final class ServerPermissionSync {

    private ServerPermissionSync() {}

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        try {
            KVENetwork.sendPermission(player, KvePermissionManager.resolve(player));
        } catch (Exception e) {
            CraftEditorMod.LOGGER.error("[Shovel JS] Failed to sync permission for {}: {}",
                    player.getGameProfile().getName(), e.getMessage());
        }
    }
}
