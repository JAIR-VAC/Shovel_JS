package com.kve;

import com.kve.common.config.KVEConfig;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(CraftEditorMod.MODID)
public class CraftEditorMod {

    public static final String MODID = "shovel_api";
    /**
     * Namespace for the mod's own resources and ids: assets/kve, data/kve, gui.kve.* lang keys,
     * and the items/blocks the player creates (kve:magic_sword). It stays "kve" even if the mod id
     * changes: changing it would make items already created in a world or modpack disappear.
     */
    public static final String NS = "shovel_js";
    public static final String NAME = "Shovel JS";
    public static final String VERSION = "1.0.2";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    public CraftEditorMod() {

        KVEConfig.load();

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::commonSetup);
        com.kve.common.lootrules.HideFromLootModifier.SERIALIZERS.register(modBus);

        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> MinecraftForge.EVENT_BUS.register(com.kve.common.itemrules.ItemTooltipEnforcer.class));

        MinecraftForge.EVENT_BUS.register(com.kve.common.blockrules.ExactToolEnforcer.class);
        MinecraftForge.EVENT_BUS.register(com.kve.common.blockrules.NetheriteTierEnforcer.class);

        MinecraftForge.EVENT_BUS.register(com.kve.common.mobrules.AttackEffectEnforcer.class);

        MinecraftForge.EVENT_BUS.register(com.kve.common.mobrules.MobAttributeEnforcer.class);

        MinecraftForge.EVENT_BUS.register(com.kve.common.mobrules.AllyEnforcer.class);

        MinecraftForge.EVENT_BUS.register(com.kve.common.mobrules.EnemyEnforcer.class);

        MinecraftForge.EVENT_BUS.register(com.kve.common.mobrules.MobBehaviorFlagsEnforcer.class);
        MinecraftForge.EVENT_BUS.register(com.kve.common.mobrules.MobCombatEnforcer.class);
        MinecraftForge.EVENT_BUS.register(com.kve.common.itemrules.ItemAttributeEnforcer.class);
        com.kve.common.itemrules.CurioAttributeEnforcer.register();
        MinecraftForge.EVENT_BUS.register(com.kve.common.itemrules.ItemCombatEnforcer.class);

        MinecraftForge.EVENT_BUS.register(com.kve.common.lootrules.InteractLootEnforcer.class);

        MinecraftForge.EVENT_BUS.register(com.kve.common.structure.StructureSpawnCapRuntime.class);

        MinecraftForge.EVENT_BUS.register(com.kve.common.trade.TradeBootApplier.class);
        MinecraftForge.EVENT_BUS.register(com.kve.common.trade.MerchantOfferInjector.class);
        MinecraftForge.EVENT_BUS.register(com.kve.common.packrules.PackRulesRuntime.class);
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
