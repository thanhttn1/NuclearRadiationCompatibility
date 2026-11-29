package me.thanhtnt2.nrcompat.core.config;

import java.util.ArrayList;
import java.util.List;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class NrcConfig {
    /** One option as the config screen needs it. */
    public record Entry(String section, String key, ModConfigSpec.ConfigValue<?> value, String comment, Number min, Number max, List<String> choices) {}

    public static final List<Entry> ENTRIES = new ArrayList<>();
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    private static String section = "";

    public static final ModConfigSpec.ConfigValue<String> VERSION_POLICY;
    public static final ModConfigSpec.IntValue ERROR_LIMIT;
    public static final ModConfigSpec.BooleanValue DEBUG;

    public static final ModConfigSpec.BooleanValue HBM_ENABLED;
    public static final ModConfigSpec.ConfigValue<String> HBM_MODE;
    public static final ModConfigSpec.ConfigValue<String> HBM_AUTHORITY;
    public static final ModConfigSpec.IntValue HBM_INTERVAL;
    public static final ModConfigSpec.DoubleValue HBM_MIN_RAD;
    public static final ModConfigSpec.DoubleValue HBM_BQ_PER_RAD;
    public static final ModConfigSpec.ConfigValue<String> HBM_ISOTOPE;
    public static final ModConfigSpec.BooleanValue HBM_NR_TO_HBM;
    public static final ModConfigSpec.DoubleValue HBM_NR_TO_HBM_CAP;
    public static final ModConfigSpec.IntValue HBM_NR_RANGE;

    public static final ModConfigSpec.DoubleValue TAKEOVER_HALF_LIFE;
    public static final ModConfigSpec.DoubleValue TAKEOVER_MIN_RAD;
    public static final ModConfigSpec.IntValue TAKEOVER_MAX_SOURCES;
    public static final ModConfigSpec.BooleanValue TAKEOVER_SPREAD;
    public static final ModConfigSpec.DoubleValue TAKEOVER_SPREAD_RATE;
    public static final ModConfigSpec.DoubleValue TAKEOVER_SPREAD_MIN_RAD;
    public static final ModConfigSpec.BooleanValue TAKEOVER_BLOCK_DECAY;
    public static final ModConfigSpec.DoubleValue TAKEOVER_DECAY_MIN_RAD;
    public static final ModConfigSpec.IntValue TAKEOVER_DECAY_BLOCKS;

    public static final ModConfigSpec.BooleanValue CONTENT_ENABLED;
    public static final ModConfigSpec.BooleanValue CONTENT_ISOTOPES;
    public static final ModConfigSpec.BooleanValue CONTENT_BINDINGS;
    public static final ModConfigSpec.DoubleValue CONTENT_ITEM_BQ_PER_RAD;

    public static final ModConfigSpec.BooleanValue SPACE_ENABLED;
    public static final ModConfigSpec.DoubleValue SPACE_AMBIENT_SCALE;
    public static final ModConfigSpec.ConfigValue<String> SPACE_NAMESPACE;

    public static final ModConfigSpec.BooleanValue MEK_ENABLED;
    public static final ModConfigSpec.DoubleValue MEK_SV_SCALE;
    public static final ModConfigSpec.ConfigValue<String> MEK_DAMAGE_AUTHORITY;

    public static final ModConfigSpec.BooleanValue CN_ENABLED;
    public static final ModConfigSpec.BooleanValue CN_ITEM_BINDINGS;
    public static final ModConfigSpec.BooleanValue CN_BIOME_MIRROR;
    public static final ModConfigSpec.IntValue CN_INTERVAL;
    public static final ModConfigSpec.DoubleValue CN_ITEM_BQ_PER_VALUE;
    public static final ModConfigSpec.DoubleValue CN_BIOME_BQ_PER_VALUE;
    public static final ModConfigSpec.ConfigValue<String> CN_ISOTOPE;

    public static final ModConfigSpec.BooleanValue CROWNS_ENABLED;
    public static final ModConfigSpec.IntValue CROWNS_INTERVAL;
    public static final ModConfigSpec.DoubleValue CROWNS_BQ_PER_ACTIVITY;
    public static final ModConfigSpec.DoubleValue CROWNS_MIN_ACTIVITY;
    public static final ModConfigSpec.IntValue CROWNS_MAX_SOURCES;
    public static final ModConfigSpec.ConfigValue<String> CROWNS_ISOTOPE;

    public static final ModConfigSpec.BooleanValue OPT_ENABLED;
    public static final ModConfigSpec.IntValue OPT_RADIUS_CAP;
    public static final ModConfigSpec.IntValue OPT_MUTATION_NTH;
    public static final ModConfigSpec.ConfigValue<String> OPT_SKIPPED_NAMESPACES;

    static {
        section("general");
        VERSION_POLICY = choice("versionPolicy", "SHAPE_ONLY", List.of("SHAPE_ONLY", "WARN", "STRICT"),
                "How strictly target mod versions are checked. SHAPE_ONLY trusts the code check only, WARN also logs unknown versions, STRICT switches the module off on an unknown version.");
        ERROR_LIMIT = integer("errorLimit", 5, 1, 100, "Errors a module may cause before it switches itself off. /nrc reenable <module> brings it back.");
        DEBUG = bool("debug", false, "Log what the modules do. Noisy.");

        section("hbm");
        HBM_ENABLED = bool("enabled", true, "HBM's Nuclear Tech Mod (Continuum port) radiation <-> Nuclear Radiation bridge.");
        HBM_MODE = choice("mode", "MIRROR", List.of("MIRROR", "NR_ONLY"),
                "MIRROR: both mods keep their own simulation and are linked around players. NR_ONLY: Nuclear Radiation does all radiation work and HBM's own simulation is switched off.");
        HBM_AUTHORITY = choice("authority", "NR_CHUNKS", List.of("NR_CHUNKS", "BOTH", "NR_ALL"),
                "MIRROR mode: who hurts players. NR_CHUNKS: Nuclear Radiation, HBM dose off only where the bridge covers the player. BOTH: both apply their dose. NR_ALL: HBM never hurts players.");
        HBM_INTERVAL = integer("intervalTicks", 20, 1, 200, "Ticks between two bridge passes.");
        HBM_MIN_RAD = decimal("minHbmRad", 1.0D, 0.0D, 1000.0D, "HBM radiation (RAD/s) below this is ignored.");
        HBM_BQ_PER_RAD = decimal("bqPerHbmRad", 1.0E14D, 1.0D, 1.0E30D, "Becquerel of the mirror source per RAD/s of HBM radiation. Raise it to make HBM radiation hit harder in Nuclear Radiation.");
        HBM_ISOTOPE = string("mirrorIsotope", "nr:cs_137", "Nuclear Radiation isotope used for mirror sources.");
        HBM_NR_TO_HBM = bool("nrToHbm", true, "MIRROR mode: Nuclear Radiation sources near a player also raise HBM chunk radiation, so HBM geigers agree.");
        HBM_NR_TO_HBM_CAP = decimal("nrToHbmCap", 4.0D, 0.0D, 1000.0D, "Highest RAD/s Nuclear Radiation may add to HBM. Keep it below HBM's block decay threshold.");
        HBM_NR_RANGE = integer("nrRange", 32, 4, 128, "Blocks around a player searched for Nuclear Radiation sources.");

        section("hbm_takeover");
        TAKEOVER_HALF_LIFE = decimal("halfLifeSeconds", 120.0D, 1.0D, 86400.0D, "NR_ONLY mode: half life of the radiation kept per 16x16x16 section. HBM's own default is 120.");
        TAKEOVER_MIN_RAD = decimal("minRad", 0.05D, 0.0D, 100.0D, "NR_ONLY mode: sections below this level are dropped.");
        TAKEOVER_MAX_SOURCES = integer("maxSourcesPerLevel", 1024, 16, 65536, "NR_ONLY mode: most Nuclear Radiation sources created per dimension.");
        TAKEOVER_SPREAD = bool("spread", true, "NR_ONLY mode: radiation diffuses into open neighbour sections.");
        TAKEOVER_SPREAD_RATE = decimal("spreadRate", 0.15D, 0.0D, 0.6D, "NR_ONLY mode: share of the level difference that flows per pass.");
        TAKEOVER_SPREAD_MIN_RAD = decimal("spreadMinRad", 0.5D, 0.0D, 100.0D, "NR_ONLY mode: sections below this level do not spread.");
        TAKEOVER_BLOCK_DECAY = bool("blockDecay", true, "NR_ONLY mode: strong radiation kills grass and leaves through HBM's own block decay.");
        TAKEOVER_DECAY_MIN_RAD = decimal("decayMinRad", 5.0D, 0.0D, 1000.0D, "NR_ONLY mode: section level needed for block decay.");
        TAKEOVER_DECAY_BLOCKS = integer("decayBlocksPerPass", 16, 1, 512, "NR_ONLY mode: most blocks decayed per pass.");

        section("hbm_content");
        CONTENT_ENABLED = bool("enabled", true, "Teach Nuclear Radiation the elements and items HBM has.");
        CONTENT_ISOTOPES = bool("registerIsotopes", true, "Add HBM's missing elements (Tc-99, Ra-226, Schrabidium, Balefire ...) to Nuclear Radiation.");
        CONTENT_BINDINGS = bool("registerBindings", true, "NR_ONLY mode only: give HBM items a Nuclear Radiation binding. In MIRROR mode HBM already irradiates them itself, bindings would count twice.");
        CONTENT_ITEM_BQ_PER_RAD = decimal("itemBqPerHbmRad", 1.95E13D, 1.0D, 1.0E30D, "Becquerel of an item binding per RAD/s of its HBM radiation.");

        section("ntm_space");
        SPACE_ENABLED = bool("enabled", true, "NTM Space Continuum support: space radiation and extra elements.");
        SPACE_AMBIENT_SCALE = decimal("ambientScale", 1.0D, 0.0D, 100.0D, "Extra factor on the HBM radiation read in NTM Space dimensions, on top of NTM Space's own multiplier.");
        SPACE_NAMESPACE = string("dimensionNamespace", "ntmspace", "Namespace of the NTM Space dimensions.");

        section("mekanism");
        MEK_ENABLED = bool("enabled", true, "Show Nuclear Radiation's radiation in Mekanism's Geiger counter, Dosimeter and HUD.");
        MEK_SV_SCALE = decimal("svScale", 1.0D, 0.0D, 1000.0D, "Factor from Nuclear Radiation Sv/h to the Mekanism radiation level.");
        MEK_DAMAGE_AUTHORITY = choice("damageAuthority", "NR", List.of("NR", "MEKANISM", "BOTH"),
                "Who damages the player. NR: only Nuclear Radiation (Mekanism's own damage is skipped, no double damage). MEKANISM: Mekanism too. BOTH: both.");

        section("create_nuclear");
        CN_ENABLED = bool("enabled", true, "Create Nuclear support. Nuclear Radiation already switches off Create Nuclear's own dose, effect and damage. This module gives Nuclear Radiation the radioactive items and irradiated biomes Create Nuclear defines, so they are not lost.");
        CN_ITEM_BINDINGS = bool("registerItemBindings", true, "Give every item Create Nuclear marks as radioactive (its radiation registry) a Nuclear Radiation binding. Items Nuclear Radiation already knows are skipped.");
        CN_BIOME_MIRROR = bool("biomeMirror", true, "A player standing in an irradiated biome of Create Nuclear gets a Nuclear Radiation source at their feet, so the biome hurts through Nuclear Radiation.");
        CN_INTERVAL = integer("intervalTicks", 20, 1, 200, "Ticks between two biome passes.");
        CN_ITEM_BQ_PER_VALUE = decimal("itemBqPerValue", 1.95E13D, 1.0D, 1.0E30D, "Becquerel of an item binding per point of Create Nuclear radiation value.");
        CN_BIOME_BQ_PER_VALUE = decimal("biomeBqPerValue", 1.0E14D, 1.0D, 1.0E30D, "Becquerel of the biome source per point of Create Nuclear biome radiation. Check /nrc radstatus and adjust.");
        CN_ISOTOPE = string("isotope", "nr:cs_137", "Nuclear Radiation isotope used for biome sources and for items with no better match.");

        section("crowns");
        CROWNS_ENABLED = bool("enabled", true, "Create: CROWNS support. Running fuel assemblies become Nuclear Radiation sources, so a reactor is dangerous to stand next to.");
        CROWNS_INTERVAL = integer("intervalTicks", 20, 5, 200, "Ticks between two updates of one assembly.");
        CROWNS_BQ_PER_ACTIVITY = decimal("bqPerActivity", 1.0E12D, 1.0D, 1.0E30D, "Becquerel of an assembly source per point of CROWNS radioactive activity.");
        CROWNS_MIN_ACTIVITY = decimal("minActivity", 0.001D, 0.0D, 1000.0D, "Assemblies below this activity send nothing to Nuclear Radiation.");
        CROWNS_MAX_SOURCES = integer("maxSources", 256, 1, 4096, "Most assembly sources alive at once.");
        CROWNS_ISOTOPE = string("isotope", "nr:cs_137", "Nuclear Radiation isotope used for assembly sources.");

        section("nr_optimizations");
        OPT_ENABLED = bool("enabled", true, "Performance fixes for Nuclear Radiation.");
        OPT_RADIUS_CAP = integer("nearbyRadiusCap", 16, 4, 256, "Largest radius in blocks Nuclear Radiation scans for entities around a dosed entity.");
        OPT_MUTATION_NTH = integer("mutationCheckEveryNthCall", 4, 1, 100, "Only every Nth mutation check per entity really runs. 1 = vanilla behaviour.");
        OPT_SKIPPED_NAMESPACES = string("skippedEntityNamespaces", "", "Comma separated mod ids whose mobs Nuclear Radiation does not simulate. The entity tag nuclearradiationcompatibility:nr_skipped_entities does the same per entity.");
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private NrcConfig() {}

    private static void section(String name) {
        if (!section.isEmpty()) BUILDER.pop();
        section = name;
        BUILDER.push(name);
    }

    private static ModConfigSpec.BooleanValue bool(String key, boolean def, String comment) {
        ModConfigSpec.BooleanValue v = BUILDER.comment(comment).define(key, def);
        ENTRIES.add(new Entry(section, key, v, comment, null, null, null));
        return v;
    }

    private static ModConfigSpec.IntValue integer(String key, int def, int min, int max, String comment) {
        ModConfigSpec.IntValue v = BUILDER.comment(comment).defineInRange(key, def, min, max);
        ENTRIES.add(new Entry(section, key, v, comment, min, max, null));
        return v;
    }

    private static ModConfigSpec.DoubleValue decimal(String key, double def, double min, double max, String comment) {
        ModConfigSpec.DoubleValue v = BUILDER.comment(comment).defineInRange(key, def, min, max);
        ENTRIES.add(new Entry(section, key, v, comment, min, max, null));
        return v;
    }

    private static ModConfigSpec.ConfigValue<String> string(String key, String def, String comment) {
        ModConfigSpec.ConfigValue<String> v = BUILDER.comment(comment).define(key, def);
        ENTRIES.add(new Entry(section, key, v, comment, null, null, null));
        return v;
    }

    private static ModConfigSpec.ConfigValue<String> choice(String key, String def, List<String> choices, String comment) {
        ModConfigSpec.ConfigValue<String> v = BUILDER.comment(comment).defineInList(key, def, new ArrayList<>(choices));
        ENTRIES.add(new Entry(section, key, v, comment, null, null, choices));
        return v;
    }
}
