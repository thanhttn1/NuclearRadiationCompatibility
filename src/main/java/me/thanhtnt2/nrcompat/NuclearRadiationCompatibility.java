package me.thanhtnt2.nrcompat;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import me.thanhtnt2.nrcompat.api.event.RegisterCompatModulesEvent;
import me.thanhtnt2.nrcompat.compat.adchimneys.ChimneyBridge;
import me.thanhtnt2.nrcompat.compat.alexscaves.AlexsCavesBridge;
import me.thanhtnt2.nrcompat.compat.burnt.BurntBridge;
import me.thanhtnt2.nrcompat.compat.burntadditions.BurntAdditionsBridge;
import me.thanhtnt2.nrcompat.compat.kubejs.KubeJsBridge;
import me.thanhtnt2.nrcompat.compat.pollutantpump.PumpBridge;
import me.thanhtnt2.nrcompat.compat.nukes.NukeFalloutBridge;
import me.thanhtnt2.nrcompat.compat.potr.PotrFallout;
import me.thanhtnt2.nrcompat.compat.sqnuclear.SqNuclearBridge;
import me.thanhtnt2.nrcompat.compat.createnuclear.CreateNuclearBridge;
import me.thanhtnt2.nrcompat.compat.crowns.CrownsBridge;
import me.thanhtnt2.nrcompat.compat.curios.CuriosBridge;
import me.thanhtnt2.nrcompat.compat.gregtech.GregTechBridge;
import me.thanhtnt2.nrcompat.compat.hbm.HbmContentModule;
import me.thanhtnt2.nrcompat.compat.hbm.HbmRadiationBridge;
import me.thanhtnt2.nrcompat.compat.hbm.HbmRadiationTakeover;
import me.thanhtnt2.nrcompat.compat.mekanism.MekanismBridge;
import me.thanhtnt2.nrcompat.compat.ntmspace.NtmSpaceAmbient;
import me.thanhtnt2.nrcompat.compat.nuclearradiation.NrOptimizations;
import me.thanhtnt2.nrcompat.core.command.NrcCommands;
import me.thanhtnt2.nrcompat.core.config.NrcConfig;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.event.ServerEvents;
import me.thanhtnt2.nrcompat.core.module.ModuleRegistry;
import me.thanhtnt2.nrcompat.core.nr.NrReloadHooks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModLoader;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(NuclearRadiationCompatibility.MODID)
public final class NuclearRadiationCompatibility {
    public static final String MODID = "nuclearradiationcompatibility";
    public static final Logger LOGGER = LogUtils.getLogger();

    public NuclearRadiationCompatibility(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, NrcConfig.SPEC);
        modBus.addListener(this::onConfig);
        modBus.addListener(this::onCommonSetup);
        NeoForge.EVENT_BUS.addListener(NrcCommands::register);
    }

    private void onConfig(ModConfigEvent event) {
        if (event.getConfig().getSpec() != NrcConfig.SPEC) return;
        Settings.reload();
        ServerEvents.requestModuleRefresh();
    }

    // order matters: a module may only depend on modules registered before it
    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModuleRegistry.register(HbmContentModule.INSTANCE);
            ModuleRegistry.register(HbmRadiationBridge.INSTANCE);
            ModuleRegistry.register(HbmRadiationTakeover.INSTANCE);
            ModuleRegistry.register(NtmSpaceAmbient.INSTANCE);
            ModuleRegistry.register(MekanismBridge.INSTANCE);
            ModuleRegistry.register(CreateNuclearBridge.INSTANCE);
            ModuleRegistry.register(CrownsBridge.INSTANCE);
            ModuleRegistry.register(AlexsCavesBridge.INSTANCE);
            ModuleRegistry.register(GregTechBridge.INSTANCE);
            ModuleRegistry.register(CuriosBridge.INSTANCE);
            ModuleRegistry.register(SqNuclearBridge.INSTANCE);
            ModuleRegistry.register(PotrFallout.INSTANCE);
            ModuleRegistry.register(PumpBridge.INSTANCE);
            ModuleRegistry.register(ChimneyBridge.INSTANCE);
            ModuleRegistry.register(BurntBridge.INSTANCE);
            ModuleRegistry.register(BurntAdditionsBridge.INSTANCE);
            ModuleRegistry.register(NukeFalloutBridge.INSTANCE);
            ModuleRegistry.register(KubeJsBridge.INSTANCE);
            ModuleRegistry.register(NrOptimizations.INSTANCE);
            RegisterCompatModulesEvent registration = new RegisterCompatModulesEvent();
            ModLoader.postEvent(registration);
            NrReloadHooks.install();
            registration.getModules().forEach(ModuleRegistry::register);
        });
    }
}
