package com.kve.client;

import com.kve.client.events.WorldChangeListener;
import com.kve.client.keybind.KeyBindings;
import com.kve.client.keybind.KeyTickHandler;
import com.kve.client.overlay.ToggleButtonOverlay;
import com.kve.common.config.KVEConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

import static com.kve.CraftEditorMod.LOGGER;
import static com.kve.CraftEditorMod.NAME;
import static com.kve.CraftEditorMod.VERSION;

/** CLIENT-only startup, kept out of CraftEditorMod: any reference to Minecraft/ClientLevel/KeyMapping in the main class makes a dedicated server try to load those classes when verifying it, and the mod fails to start. Only called when the Dist is CLIENT. */
@OnlyIn(Dist.CLIENT)
public final class KveClientSetup {
    private KveClientSetup() {}

    /** Mod constructor: KeyMappings before RegisterKeyMappingsEvent (see the comment in CraftEditorMod). */
    public static void registerModBus(IEventBus modBus) {
        KeyBindings.register();
        modBus.register(KeyBindings.class);
    }

    public static void applyUiConfig() {
        com.kve.client.gui.KveGuiStyle.applyTheme(com.kve.client.gui.KveGuiStyle.Theme.fromId(KVEConfig.theme));
        if (!KVEConfig.customAccentColor.isBlank()) {
            com.kve.client.gui.KveGuiStyle.applyCustomAccentColor(KVEConfig.customAccentColor);
        }
        com.kve.client.gui.KveGuiStyle.setUiTextScale(KVEConfig.uiTextScale);
        com.kve.client.keybind.KveShellKeybinds.loadFromConfig();
    }

    /** The runtime asks EditPermission; this wires it to the role negotiated with the server. */
    public static void installPermissionHooks() {
        com.kve.common.permission.EditPermission.canEdit = com.kve.client.permission.ClientPermissionState::canEdit;
        com.kve.common.permission.EditPermission.canApply = com.kve.client.permission.ClientPermissionState::canApply;
    }

    public static void run() {
        NeoForge.EVENT_BUS.register(com.kve.client.gui.KveTruncatedTextTooltip.class);
        NeoForge.EVENT_BUS.register(com.kve.client.gui.KveUiScale.class);
        NeoForge.EVENT_BUS.register(com.kve.client.gui.KveTooltipDefer.class);
        com.kve.common.kubejs.ExternalScriptScanner.setMainThreadExecutor(net.minecraft.client.Minecraft::getInstance);
            NeoForge.EVENT_BUS.register(ToggleButtonOverlay.class);
            NeoForge.EVENT_BUS.register(KeyTickHandler.class);
            // see the class Javadoc for why cancelling the key event is not enough.
            NeoForge.EVENT_BUS.register(com.kve.client.keybind.KveTypingKeyGuard.class);
            NeoForge.EVENT_BUS.register(WorldChangeListener.class);
            // Modded merchants: the Trade Editor classifies entities and lists seen professions using the CLIENT
            // level (not the integrated server's from the render thread). Common code can't reference ClientLevel,
            // so it's injected here.
            // Item components that point to datapack registries (enchantments) need the connection's
            // RegistryAccess.
            com.kve.common.util.ItemExtraDataCodec.setClientAccess(() -> {
                var conn = net.minecraft.client.Minecraft.getInstance().getConnection();
                return conn == null ? null : conn.registryAccess();
            });
            com.kve.common.trade.MerchantTypeDetector.setLevelSupplier(
                    () -> net.minecraft.client.Minecraft.getInstance().level);
            com.kve.common.trade.MerchantTypeDetector.setEntitySupplier(() -> {
                var lvl = net.minecraft.client.Minecraft.getInstance().level;
                return lvl == null ? null : lvl.entitiesForRendering();
            });
            NeoForge.EVENT_BUS.register(com.kve.client.events.ConsoleCommandCapture.class);
            NeoForge.EVENT_BUS.register(com.kve.client.structure.StructureGhostPreviewRenderer.class);
            NeoForge.EVENT_BUS.register(com.kve.client.structure.StructureWorldBuildRenderer.class);
            NeoForge.EVENT_BUS.register(com.kve.integration.viewer.KveViewerOverlay.class);
            LOGGER.info("[Shovel JS] {} v{} initialized. EC={}", NAME, VERSION,
                    KVEConfig.isExtendedCraftingActive() ? "detected" : "not found");
            com.kve.common.recipetype.RecipeTypeCompatCheck.logAtStartup();
    }
}
