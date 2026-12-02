package me.thanhtnt2.nrcompat.compat.hbm;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import me.thanhtnt2.nrcompat.compat.ntmspace.NtmSpaceAmbient;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.ApiMismatchException;
import me.thanhtnt2.nrcompat.core.guard.NativeChecks;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import me.thanhtnt2.nrcompat.core.nr.ContentCatalog;
import me.thanhtnt2.nrcompat.core.nr.ContentCatalog.IsotopeDef;
import me.thanhtnt2.nrcompat.core.nr.ContentCatalog.Rule;
import net.minecraft.server.MinecraftServer;

import static me.thanhtnt2.nrcompat.core.nr.ContentCatalog.SECONDS_PER_YEAR;

public final class HbmContentModule extends GuardedModule {
    public static final String ID = "hbm_content";
    public static final HbmContentModule INSTANCE = new HbmContentModule();

    // Real elements use real half lives. Sa, Gh and Balefire only exist in HBM, their values are tuned by feel.
    private static final List<IsotopeDef> ISOTOPES = List.of(
            new IsotopeDef("hbm:tc_99", 0.0F, 0.0F, 1.0F, 0.0F, 2.111E5D * SECONDS_PER_YEAR),
            new IsotopeDef("hbm:xe_135", 0.1F, 0.0F, 0.9F, 0.0F, 9.14D * 3600.0D),
            new IsotopeDef("hbm:au_198", 0.1F, 0.0F, 0.9F, 0.0F, 2.695D * 86400.0D),
            new IsotopeDef("hbm:pb_209", 0.0F, 0.0F, 1.0F, 0.0F, 3.253D * 3600.0D),
            new IsotopeDef("hbm:at_209", 0.9F, 0.05F, 0.05F, 0.0F, 5.41D * 3600.0D),
            new IsotopeDef("hbm:ra_226", 0.1F, 0.9F, 0.0F, 0.0F, 1600.0D * SECONDS_PER_YEAR),
            new IsotopeDef("hbm:ac_227", 0.0F, 0.01F, 0.99F, 0.0F, 21.772D * SECONDS_PER_YEAR),
            new IsotopeDef("hbm:sa_326", 0.2F, 0.5F, 0.3F, 0.0F, 50.0D * SECONDS_PER_YEAR),
            new IsotopeDef("hbm:sa_327", 0.2F, 0.4F, 0.4F, 0.0F, 10.0D * SECONDS_PER_YEAR),
            new IsotopeDef("hbm:gh_336", 0.2F, 0.0F, 0.5F, 0.3F, 200.0D * SECONDS_PER_YEAR),
            new IsotopeDef("hbm:balefire", 0.5F, 0.0F, 0.5F, 0.0F, 3.0D * SECONDS_PER_YEAR));

    private static final List<Rule> RULES = List.of(
            new Rule("sa326", "hbm:sa_326"), new Rule("sa327", "hbm:sa_327"), new Rule("schrabidium", "hbm:sa_326"),
            new Rule("gh336", "hbm:gh_336"), new Rule("ghiorsium", "hbm:gh_336"),
            new Rule("balefire", "hbm:balefire"),
            new Rule("tc99", "hbm:tc_99"), new Rule("technetium", "hbm:tc_99"),
            new Rule("xe135", "hbm:xe_135"), new Rule("au198", "hbm:au_198"),
            new Rule("pb209", "hbm:pb_209"), new Rule("at209", "hbm:at_209"),
            new Rule("ra226", "hbm:ra_226"), new Rule("radium", "hbm:ra_226"),
            new Rule("ac227", "hbm:ac_227"),
            new Rule("u233", "nr:u_233"), new Rule("u235", "nr:u_235"), new Rule("u238", "nr:u_238"),
            new Rule("pu238", "nr:pu_238"), new Rule("pu239", "nr:pu_239"), new Rule("pu240", "nr:pu_240"),
            new Rule("pu241", "nr:pu_241"), new Rule("plutonium", "nr:pu_239"),
            new Rule("am241", "nr:am_241"), new Rule("am242", "nr:am_242"), new Rule("americium", "nr:am_241"),
            new Rule("np237", "nr:np_237"), new Rule("neptunium", "nr:np_237"),
            new Rule("po210", "nr:po_210"), new Rule("polonium", "nr:po_210"),
            new Rule("co60", "nr:co_60"), new Rule("cobalt", "nr:co_60"),
            new Rule("sr90", "nr:sr_90"), new Rule("strontium", "nr:sr_90"),
            new Rule("cs137", "nr:cs_137"), new Rule("i131", "nr:i_131"),
            new Rule("th232", "nr:th_232"), new Rule("thorium", "nr:th_232"),
            new Rule("uranium", "nr:u_238"));

    private HbmContentModule() {
        super(ID, new String[] {"hbm", "nuclear_radiation"});
    }

    @Override
    protected boolean configEnabled() {
        return Settings.hbmEnabled && Settings.contentEnabled;
    }

    @Override
    protected boolean nativeCompat() {
        return NativeChecks.hbm();
    }

    @Override
    protected void probe() {
        new HbmAccess();
        // registering here turns a changed Nuclear Radiation isotope API into API_MISMATCH instead of a late runtime error
        if (!Settings.contentIsotopes) return;
        try {
            ContentCatalog.registerIsotopes(ISOTOPES);
        } catch (ReflectiveOperationException e) {
            throw new ApiMismatchException("Nuclear Radiation isotope API: " + e);
        }
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of("nuclear_radiation", List.of("1.0."));
    }

    @Override
    public void onServerStarted(MinecraftServer server) {
        onDataLoaded(server);
    }

    @Override
    public void onDataLoaded(MinecraftServer server) {
        if (!isActive()) return;
        guarded(() -> {
            if (Settings.contentIsotopes) ContentCatalog.registerIsotopes(ISOTOPES);
            if (!Settings.contentBindings || !HbmRadiationTakeover.INSTANCE.isActive()) return;
            boolean space = NtmSpaceAmbient.INSTANCE.isActive();
            if (space) NtmSpaceAmbient.INSTANCE.registerIsotopes();
            List<Rule> rules = new ArrayList<>(space ? NtmSpaceAmbient.rules() : List.of());
            rules.addAll(RULES);
            ContentCatalog.registerHbmItemBindings(Set.of("hbm", "ntmspace"), rules);
        });
    }
}
