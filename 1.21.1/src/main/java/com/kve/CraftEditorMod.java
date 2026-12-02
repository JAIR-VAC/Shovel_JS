package com.kve;

import com.kve.common.config.KVEConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(CraftEditorMod.MODID)
public class CraftEditorMod {

    /** Shovel API mod id. */
    public static final String MODID   = "shovel_api";
    /**
     * Namespace for the mod's own resources and ids: assets/kve, data/kve, gui.kve.* lang keys,
     * and the items/blocks the player creates (kve:magic_sword). It stays "kve" even if the mod id
     * changes: changing it would make items already created in a world or modpack disappear.
     */
    public static final String NS      = "shovel_js";
    public static final String NAME    = "Shovel JS";
    public static final String VERSION = "1.0.2";
    public static final Logger LOGGER  = LogManager.getLogger(MODID);

    public CraftEditorMod(IEventBus modBus, ModContainer container) {

        KVEConfig.load();

        modBus.addListener(this::commonSetup);
        com.kve.common.lootrules.HideFromLootModifier.SERIALIZERS.register(modBus);

        if (FMLLoader.getDist() == Dist.CLIENT) {
            NeoForge.EVENT_BUS.register(com.kve.common.itemrules.ItemTooltipEnforcer.class);
        }

        NeoForge.EVENT_BUS.register(com.kve.common.blockrules.ExactToolEnforcer.class);
        NeoForge.EVENT_BUS.register(com.kve.common.blockrules.NetheriteTierEnforcer.class);

        NeoForge.EVENT_BUS.register(com.kve.common.mobrules.AttackEffectEnforcer.class);

        NeoForge.EVENT_BUS.register(com.kve.common.mobrules.MobAttributeEnforcer.class);

        NeoForge.EVENT_BUS.register(com.kve.common.mobrules.AllyEnforcer.class);

        NeoForge.EVENT_BUS.register(com.kve.common.mobrules.EnemyEnforcer.class);

        NeoForge.EVENT_BUS.register(com.kve.common.mobrules.MobBehaviorFlagsEnforcer.class);
        NeoForge.EVENT_BUS.register(com.kve.common.mobrules.MobCombatEnforcer.class);
        NeoForge.EVENT_BUS.register(com.kve.common.itemrules.ItemAttributeEnforcer.class);
        com.kve.common.itemrules.CurioAttributeEnforcer.register();
        NeoForge.EVENT_BUS.register(com.kve.common.itemrules.ItemCombatEnforcer.class);

        NeoForge.EVENT_BUS.register(com.kve.common.lootrules.InteractLootEnforcer.class);

        NeoForge.EVENT_BUS.register(com.kve.common.structure.StructureSpawnCapRuntime.class);

        NeoForge.EVENT_BUS.register(com.kve.common.trade.TradeBootApplier.class);
        NeoForge.EVENT_BUS.register(com.kve.common.trade.MerchantOfferInjector.class);
        NeoForge.EVENT_BUS.register(com.kve.common.packrules.PackRulesRuntime.class);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(com.kve.common.kubejs.KubeJSMobExporter::deleteLegacyMobScriptOnBoot);
        event.enqueueWork(com.kve.common.persist.CraftEditorState::loadIfNeeded);
        // trades.js, kve_events.js and crafteditor_add.js are the other flat files from before the
        // per-subfolder layout (see KveScriptPaths); left in place they would run twice next to the
        // new ones, doubling trades, event actions and recipes.
        event.enqueueWork(com.kve.common.kubejs.TradeExporter::deleteLegacyTradesScriptOnBoot);
        event.enqueueWork(com.kve.common.kubejs.EventExporter::deleteLegacyEventsScriptOnBoot);
        event.enqueueWork(com.kve.common.kubejs.KubeJSExporter::deleteLegacyAddScriptOnBoot);
        event.enqueueWork(com.kve.common.kubejs.KveScriptPaths::deleteLegacyLooseScripts);

        event.enqueueWork(com.kve.common.trade.TradeBackendRegistry::registerDefaults);
    }
}
