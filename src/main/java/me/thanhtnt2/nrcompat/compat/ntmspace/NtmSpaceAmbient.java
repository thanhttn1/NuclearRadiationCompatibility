package me.thanhtnt2.nrcompat.compat.ntmspace;

import java.util.List;
import java.util.Map;

import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.compat.hbm.HbmContentModule;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import me.thanhtnt2.nrcompat.core.nr.ContentCatalog;
import me.thanhtnt2.nrcompat.core.nr.ContentCatalog.IsotopeDef;
import me.thanhtnt2.nrcompat.core.nr.ContentCatalog.Rule;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import static me.thanhtnt2.nrcompat.core.nr.ContentCatalog.SECONDS_PER_YEAR;

public final class NtmSpaceAmbient extends GuardedModule {
    public static final String ID = "ntmspace_bridge";
    public static final NtmSpaceAmbient INSTANCE = new NtmSpaceAmbient();

    // NR has none of these. Half lives are real, the emission split is an estimate
    private static final List<IsotopeDef> ISOTOPES = List.of(
            new IsotopeDef("ntmspace:cm_242", 0.05F, 0.95F, 0.0F, 0.0F, 162.8D * 86400.0D),
            new IsotopeDef("ntmspace:cm_244", 0.05F, 0.94F, 0.0F, 0.01F, 18.1D * SECONDS_PER_YEAR),
            new IsotopeDef("ntmspace:es_253", 0.05F, 0.95F, 0.0F, 0.0F, 20.47D * 86400.0D),
            new IsotopeDef("ntmspace:es_255", 0.05F, 0.08F, 0.87F, 0.0F, 39.8D * 86400.0D));

    private static final List<Rule> RULES = List.of(
            new Rule("cm242", "ntmspace:cm_242"), new Rule("cm244", "ntmspace:cm_244"),
            new Rule("es253", "ntmspace:es_253"), new Rule("es255", "ntmspace:es_255"));

    private NtmSpaceAmbient() {
        super(ID, new String[] {"ntmspace", "hbm", "nuclear_radiation"}, HbmContentModule.ID);
    }

    public static List<Rule> rules() {
        return RULES;
    }

    // used by the HBM bridge and takeover, 1.0 outside NTM Space or while this module is off
    public static double scaleFor(ServerLevel level) {
        if (!INSTANCE.isActive()) return 1.0D;
        return level.dimension().location().getNamespace().equals(Settings.spaceNamespace) ? Settings.spaceAmbientScale : 1.0D;
    }

    @Override
    protected boolean configEnabled() {
        return Settings.spaceEnabled;
    }

    @Override
    protected void probe() {}

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of("nuclear_radiation", List.of("1.0."));
    }

    public void registerIsotopes() {
        guarded(() -> ContentCatalog.registerIsotopes(ISOTOPES));
    }

    @Override
    public void onServerStarted(MinecraftServer server) {
        onDataLoaded(server);
    }

    @Override
    public void onDataLoaded(MinecraftServer server) {
        if (isActive() && Settings.contentIsotopes) registerIsotopes();
    }
}
