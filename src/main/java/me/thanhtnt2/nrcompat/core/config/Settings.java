package me.thanhtnt2.nrcompat.core.config;

import java.util.Set;
import java.util.stream.Collectors;
import java.util.Arrays;

public final class Settings {
    private Settings() {}

    public static volatile String versionPolicy = NrcConfig.VERSION_POLICY.getDefault();
    public static volatile int errorLimit = NrcConfig.ERROR_LIMIT.getDefault();
    public static volatile boolean debug = NrcConfig.DEBUG.getDefault();
    public static volatile boolean hbmEnabled = NrcConfig.HBM_ENABLED.getDefault();
    public static volatile String hbmMode = NrcConfig.HBM_MODE.getDefault();
    public static volatile String hbmAuthority = NrcConfig.HBM_AUTHORITY.getDefault();
    public static volatile int hbmInterval = NrcConfig.HBM_INTERVAL.getDefault();
    public static volatile double hbmMinRad = NrcConfig.HBM_MIN_RAD.getDefault();
    public static volatile double hbmBqPerRad = NrcConfig.HBM_BQ_PER_RAD.getDefault();
    public static volatile String hbmIsotope = NrcConfig.HBM_ISOTOPE.getDefault();
    public static volatile boolean hbmNrToHbm = NrcConfig.HBM_NR_TO_HBM.getDefault();
    public static volatile double hbmNrToHbmCap = NrcConfig.HBM_NR_TO_HBM_CAP.getDefault();
    public static volatile int hbmNrRange = NrcConfig.HBM_NR_RANGE.getDefault();
    public static volatile double takeoverHalfLife = NrcConfig.TAKEOVER_HALF_LIFE.getDefault();
    public static volatile double takeoverMinRad = NrcConfig.TAKEOVER_MIN_RAD.getDefault();
    public static volatile int takeoverMaxSources = NrcConfig.TAKEOVER_MAX_SOURCES.getDefault();
    public static volatile boolean takeoverSpread = NrcConfig.TAKEOVER_SPREAD.getDefault();
    public static volatile double takeoverSpreadRate = NrcConfig.TAKEOVER_SPREAD_RATE.getDefault();
    public static volatile double takeoverSpreadMinRad = NrcConfig.TAKEOVER_SPREAD_MIN_RAD.getDefault();
    public static volatile boolean takeoverBlockDecay = NrcConfig.TAKEOVER_BLOCK_DECAY.getDefault();
    public static volatile double takeoverDecayMinRad = NrcConfig.TAKEOVER_DECAY_MIN_RAD.getDefault();
    public static volatile int takeoverDecayBlocks = NrcConfig.TAKEOVER_DECAY_BLOCKS.getDefault();
    public static volatile boolean contentEnabled = NrcConfig.CONTENT_ENABLED.getDefault();
    public static volatile boolean contentIsotopes = NrcConfig.CONTENT_ISOTOPES.getDefault();
    public static volatile boolean contentBindings = NrcConfig.CONTENT_BINDINGS.getDefault();
    public static volatile double contentItemBqPerRad = NrcConfig.CONTENT_ITEM_BQ_PER_RAD.getDefault();
    public static volatile boolean spaceEnabled = NrcConfig.SPACE_ENABLED.getDefault();
    public static volatile double spaceAmbientScale = NrcConfig.SPACE_AMBIENT_SCALE.getDefault();
    public static volatile String spaceNamespace = NrcConfig.SPACE_NAMESPACE.getDefault();
    public static volatile boolean mekEnabled = NrcConfig.MEK_ENABLED.getDefault();
    public static volatile double mekSvScale = NrcConfig.MEK_SV_SCALE.getDefault();
    public static volatile String mekDamageAuthority = NrcConfig.MEK_DAMAGE_AUTHORITY.getDefault();
    public static volatile boolean optEnabled = NrcConfig.OPT_ENABLED.getDefault();
    public static volatile int optRadiusCap = NrcConfig.OPT_RADIUS_CAP.getDefault();
    public static volatile int optMutationNth = NrcConfig.OPT_MUTATION_NTH.getDefault();
    public static volatile String optSkippedNamespaces = NrcConfig.OPT_SKIPPED_NAMESPACES.getDefault();
    public static volatile Set<String> optSkippedNamespaceSet = Set.of();

    public static void reload() {
        versionPolicy = NrcConfig.VERSION_POLICY.get();
        errorLimit = NrcConfig.ERROR_LIMIT.get();
        debug = NrcConfig.DEBUG.get();
        hbmEnabled = NrcConfig.HBM_ENABLED.get();
        hbmMode = NrcConfig.HBM_MODE.get();
        hbmAuthority = NrcConfig.HBM_AUTHORITY.get();
        hbmInterval = NrcConfig.HBM_INTERVAL.get();
        hbmMinRad = NrcConfig.HBM_MIN_RAD.get();
        hbmBqPerRad = NrcConfig.HBM_BQ_PER_RAD.get();
        hbmIsotope = NrcConfig.HBM_ISOTOPE.get();
        hbmNrToHbm = NrcConfig.HBM_NR_TO_HBM.get();
        hbmNrToHbmCap = NrcConfig.HBM_NR_TO_HBM_CAP.get();
        hbmNrRange = NrcConfig.HBM_NR_RANGE.get();
        takeoverHalfLife = NrcConfig.TAKEOVER_HALF_LIFE.get();
        takeoverMinRad = NrcConfig.TAKEOVER_MIN_RAD.get();
        takeoverMaxSources = NrcConfig.TAKEOVER_MAX_SOURCES.get();
        takeoverSpread = NrcConfig.TAKEOVER_SPREAD.get();
        takeoverSpreadRate = NrcConfig.TAKEOVER_SPREAD_RATE.get();
        takeoverSpreadMinRad = NrcConfig.TAKEOVER_SPREAD_MIN_RAD.get();
        takeoverBlockDecay = NrcConfig.TAKEOVER_BLOCK_DECAY.get();
        takeoverDecayMinRad = NrcConfig.TAKEOVER_DECAY_MIN_RAD.get();
        takeoverDecayBlocks = NrcConfig.TAKEOVER_DECAY_BLOCKS.get();
        contentEnabled = NrcConfig.CONTENT_ENABLED.get();
        contentIsotopes = NrcConfig.CONTENT_ISOTOPES.get();
        contentBindings = NrcConfig.CONTENT_BINDINGS.get();
        contentItemBqPerRad = NrcConfig.CONTENT_ITEM_BQ_PER_RAD.get();
        spaceEnabled = NrcConfig.SPACE_ENABLED.get();
        spaceAmbientScale = NrcConfig.SPACE_AMBIENT_SCALE.get();
        spaceNamespace = NrcConfig.SPACE_NAMESPACE.get();
        mekEnabled = NrcConfig.MEK_ENABLED.get();
        mekSvScale = NrcConfig.MEK_SV_SCALE.get();
        mekDamageAuthority = NrcConfig.MEK_DAMAGE_AUTHORITY.get();
        optEnabled = NrcConfig.OPT_ENABLED.get();
        optRadiusCap = NrcConfig.OPT_RADIUS_CAP.get();
        optMutationNth = NrcConfig.OPT_MUTATION_NTH.get();
        optSkippedNamespaces = NrcConfig.OPT_SKIPPED_NAMESPACES.get();
        optSkippedNamespaceSet = Arrays.stream(optSkippedNamespaces.split(",")).map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toUnmodifiableSet());
    }
}
