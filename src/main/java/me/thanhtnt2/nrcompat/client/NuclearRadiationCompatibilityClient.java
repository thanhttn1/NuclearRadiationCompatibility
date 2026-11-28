package me.thanhtnt2.nrcompat.client;

import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = NuclearRadiationCompatibility.MODID, dist = Dist.CLIENT)
public final class NuclearRadiationCompatibilityClient {
    private static final String YACL_ID = "yet_another_config_lib_v3";

    public NuclearRadiationCompatibilityClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> screenFor(mod, parent));
    }

    // YACL is optional, any failure while building its screen falls back to NeoForge's own screen
    private static Screen screenFor(ModContainer mod, Screen parent) {
        if (ModList.get().isLoaded(YACL_ID)) {
            try {
                return YaclConfigScreen.create(parent);
            } catch (Throwable t) {
                NuclearRadiationCompatibility.LOGGER.warn("YACL screen failed, using the NeoForge screen", t);
            }
        }
        return new ConfigurationScreen(mod, parent);
    }
}
