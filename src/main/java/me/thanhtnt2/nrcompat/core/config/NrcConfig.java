package me.thanhtnt2.nrcompat.core.config;

import java.util.ArrayList;
import java.util.List;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class NrcConfig {
    public record Entry(String section, String key, ModConfigSpec.ConfigValue<?> value, String comment, Number min, Number max, List<String> choices) {}

    public static final List<Entry> ENTRIES = new ArrayList<>();
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    private static final List<String> MODES = List.of("INHERIT", "NR_ONLY", "MIRROR");
    private static String section = "";
    private static int depth = 0;

    public static final ModConfigSpec.ConfigValue<String> DEFAULT_MODE;
    public static final ModConfigSpec.ConfigValue<String> VERSION_POLICY;
    public static final ModConfigSpec.IntValue ERROR_LIMIT;
    public static final ModConfigSpec.IntValue ERROR_WINDOW_MINUTES;
    public static final ModConfigSpec.ConfigValue<String> LOG_LEVEL;

    public static final ModConfigSpec.BooleanValue HBM_ENABLED;
    public static final ModConfigSpec.ConfigValue<String> HBM_MODE;
    public static final ModConfigSpec.IntValue HBM_INTERVAL;
    public static final ModConfigSpec.DoubleValue HBM_MIN_RAD;
    public static final ModConfigSpec.DoubleValue HBM_BQ_PER_RAD;
    public static final ModConfigSpec.ConfigValue<String> HBM_ISOTOPE;
    public static final ModConfigSpec.ConfigValue<String> HBM_AUTHORITY;
    public static final ModConfigSpec.BooleanValue HBM_NR_TO_HBM;
    public static final ModConfigSpec.DoubleValue HBM_NR_TO_HBM_CAP;
    public static final ModConfigSpec.IntValue HBM_NR_RANGE;

    public static final ModConfigSpec.DoubleValue TAKEOVER_HALF_LIFE;
    public static final ModConfigSpec.DoubleValue TAKEOVER_MIN_RAD;
    public static final ModConfigSpec.IntValue TAKEOVER_MAX_SOURCES;
    public static final ModConfigSpec.IntValue TAKEOVER_MAX_SECTIONS;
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
    public static final ModConfigSpec.BooleanValue SPACE_ISOTOPES;
    public static final ModConfigSpec.DoubleValue SPACE_AMBIENT_SCALE;
    public static final ModConfigSpec.ConfigValue<String> SPACE_NAMESPACE;

    public static final ModConfigSpec.BooleanValue MEK_ENABLED;
    public static final ModConfigSpec.ConfigValue<String> MEK_MODE;
    public static final ModConfigSpec.DoubleValue MEK_SV_SCALE;
    public static final ModConfigSpec.ConfigValue<String> MEK_ISOTOPE;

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

    public static final ModConfigSpec.BooleanValue GT_ENABLED;
    public static final ModConfigSpec.ConfigValue<String> GT_MODE;
    public static final ModConfigSpec.BooleanValue GT_ITEM_BINDINGS;
    public static final ModConfigSpec.DoubleValue GT_BQ_PER_UNIT;
    public static final ModConfigSpec.ConfigValue<String> GT_ISOTOPE;
    public static final ModConfigSpec.BooleanValue GT_PPE;
    public static final ModConfigSpec.DoubleValue GT_PPE_PROTECTION;

    public static final ModConfigSpec.BooleanValue CURIOS_ENABLED;
    public static final ModConfigSpec.BooleanValue CURIOS_GEIGER_CLICKS;

    public static final ModConfigSpec.BooleanValue AC_ENABLED;
    public static final ModConfigSpec.ConfigValue<String> AC_MODE;
    public static final ModConfigSpec.IntValue AC_INTERVAL;
    public static final ModConfigSpec.DoubleValue AC_BQ_PER_LEVEL;
    public static final ModConfigSpec.BooleanValue AC_ITEM_BINDINGS;
    public static final ModConfigSpec.DoubleValue AC_BQ_PER_CHANCE;
    public static final ModConfigSpec.BooleanValue AC_HAZMAT;
    public static final ModConfigSpec.DoubleValue AC_HAZMAT_PROTECTION;
    public static final ModConfigSpec.ConfigValue<String> AC_ISOTOPE;

    public static final ModConfigSpec.BooleanValue POTR_ENABLED;
    public static final ModConfigSpec.IntValue POTR_PASS_TICKS;
    public static final ModConfigSpec.IntValue POTR_MAX_CELLS;
    public static final ModConfigSpec.DoubleValue POTR_MIN_BQ;
    public static final ModConfigSpec.ConfigValue<String> POTR_ISOTOPE;
    public static final ModConfigSpec.BooleanValue POTR_FURNACE_SMOKE;
    public static final ModConfigSpec.DoubleValue POTR_FURNACE_SHARE;
    public static final ModConfigSpec.BooleanValue POTR_CAMPFIRE_SMOKE;
    public static final ModConfigSpec.DoubleValue POTR_CAMPFIRE_SHARE;
    public static final ModConfigSpec.DoubleValue POTR_AIR_HALF_LIFE;
    public static final ModConfigSpec.IntValue POTR_AIR_ALTITUDE;
    public static final ModConfigSpec.BooleanValue POTR_WIND;
    public static final ModConfigSpec.DoubleValue POTR_WIND_SHIFT;
    public static final ModConfigSpec.ConfigValue<String> POTR_WIND_POLLUTANT;
    public static final ModConfigSpec.BooleanValue POTR_RAIN;
    public static final ModConfigSpec.DoubleValue POTR_RAINOUT;
    public static final ModConfigSpec.DoubleValue POTR_ACID_MULT;
    public static final ModConfigSpec.DoubleValue POTR_GROUND_HALF_LIFE;
    public static final ModConfigSpec.BooleanValue POTR_FIRE;
    public static final ModConfigSpec.DoubleValue POTR_FIRE_FRACTION;
    public static final ModConfigSpec.BooleanValue POTR_RESPIRATORS;
    public static final ModConfigSpec.BooleanValue POTR_RESPIRATOR_FILTER;
    public static final ModConfigSpec.DoubleValue POTR_RESPIRATOR_PARTICLES;

    public static final ModConfigSpec.BooleanValue PUMP_ENABLED;
    public static final ModConfigSpec.DoubleValue PUMP_SCRUB_PER_UNIT;
    public static final ModConfigSpec.BooleanValue PUMP_MOVE_OPEN_AIR;

    public static final ModConfigSpec.BooleanValue CHIM_ENABLED;
    public static final ModConfigSpec.IntValue CHIM_MAX_SCAN;

    public static final ModConfigSpec.BooleanValue BURNT_ENABLED;
    public static final ModConfigSpec.DoubleValue BURNT_FIRE_MULT;
    public static final ModConfigSpec.BooleanValue BURNT_SMOLDER;
    public static final ModConfigSpec.DoubleValue BURNT_SMOLDER_SHARE;
    public static final ModConfigSpec.BooleanValue BURNT_IGNITE;
    public static final ModConfigSpec.DoubleValue BURNT_IGNITE_SHARE;
    public static final ModConfigSpec.BooleanValue BURNT_WIND;
    public static final ModConfigSpec.DoubleValue BURNT_WIND_REFERENCE;
    public static final ModConfigSpec.DoubleValue BURNT_WIND_MAX;

    public static final ModConfigSpec.BooleanValue BA_ENABLED;
    public static final ModConfigSpec.BooleanValue BA_MASK;
    public static final ModConfigSpec.DoubleValue BA_MASK_PROTECTION;
    public static final ModConfigSpec.BooleanValue BA_FIRE;
    public static final ModConfigSpec.DoubleValue BA_FIRE_SHARE;
    public static final ModConfigSpec.BooleanValue BA_ERUPTION;
    public static final ModConfigSpec.DoubleValue BA_ERUPTION_SHARE;

    public static final ModConfigSpec.BooleanValue DET_ENABLED;
    public static final ModConfigSpec.DoubleValue DET_NUKE_BAY_MULT;
    public static final ModConfigSpec.DoubleValue DET_BQ_PER_SQ_BLOCK;
    public static final ModConfigSpec.DoubleValue DET_CORE_SHARE;
    public static final ModConfigSpec.DoubleValue DET_AIR_SHARE;
    public static final ModConfigSpec.DoubleValue DET_RING_MULT;
    public static final ModConfigSpec.IntValue DET_LIFETIME_MINUTES;
    public static final ModConfigSpec.IntValue DET_MAX_SPOTS;
    public static final ModConfigSpec.ConfigValue<String> DET_ISOTOPE;

    public static final ModConfigSpec.BooleanValue KJS_ENABLED;
    public static final ModConfigSpec.IntValue KJS_MAX_SOURCES;
    public static final ModConfigSpec.ConfigValue<String> KJS_ISOTOPE;

    public static final ModConfigSpec.BooleanValue SQ_ENABLED;
    public static final ModConfigSpec.ConfigValue<String> SQ_MODE;
    public static final ModConfigSpec.IntValue SQ_INTERVAL;
    public static final ModConfigSpec.DoubleValue SQ_BQ_PER_SVH;
    public static final ModConfigSpec.DoubleValue SQ_MIN_SVH;
    public static final ModConfigSpec.BooleanValue SQ_HAZMAT;
    public static final ModConfigSpec.BooleanValue SQ_RESPIRATOR_FILTER;
    public static final ModConfigSpec.ConfigValue<String> SQ_ISOTOPE;

    public static final ModConfigSpec.BooleanValue OPT_ENABLED;
    public static final ModConfigSpec.IntValue OPT_RADIUS_CAP;
    public static final ModConfigSpec.IntValue OPT_MUTATION_NTH;
    public static final ModConfigSpec.ConfigValue<String> OPT_SKIPPED_NAMESPACES;

    static {
        section("radiation");
        DEFAULT_MODE = choice("defaultMode", "NR_ONLY", List.of("NR_ONLY", "MIRROR"),
                "Radiation mode of every compat that is set to INHERIT. NR_ONLY: Nuclear Radiation does all radiation work and the other mod's own radiation code is switched off (recommended, no duplicate simulation). MIRROR: both mods keep their own radiation and are linked, which costs more and needs calibration.");
        VERSION_POLICY = choice("versionPolicy", "SHAPE_ONLY", List.of("SHAPE_ONLY", "WARN", "STRICT"),
                "How strictly target mod versions are checked. SHAPE_ONLY trusts the code check only, WARN also logs unknown versions, STRICT switches the compat off on an unknown version.");
        ERROR_LIMIT = integer("errorLimit", 5, 1, 100, "Errors a compat may cause within the window below before it switches itself off. /nrc reenable <module> brings it back.");
        ERROR_WINDOW_MINUTES = integer("errorWindowMinutes", 10, 1, 1440, "Minutes without an error after which the error count of a compat starts again from zero.");

        section("logging");
        LOG_LEVEL = choice("level", "NORMAL", List.of("NORMAL", "DEBUG", "VERBOSE"),
                "NORMAL: status changes, warnings and errors. DEBUG: also what the compats decide (sources added, bindings registered). VERBOSE: every line, including per-tick passes and mixin hits. Very noisy, only for bug reports.");

        section("compat.hbm");
        HBM_ENABLED = bool("enabled", true, "HBM's Nuclear Tech Mod (Continuum port) support. Off: no bridge, no takeover, no content and its mixins are not applied after a restart.");
        HBM_MODE = choice("radiationMode", "INHERIT", MODES, "INHERIT uses radiation.defaultMode. NR_ONLY: HBM's own radiation simulation is switched off and Nuclear Radiation does the work. MIRROR: both run and are linked around players.");
        HBM_INTERVAL = integer("intervalTicks", 20, 1, 200, "Ticks between two passes of the bridge or the takeover.");
        HBM_MIN_RAD = decimal("minHbmRad", 1.0D, 0.0D, 1000.0D, "HBM radiation (RAD/s) below this is ignored.");
        HBM_BQ_PER_RAD = decimal("bqPerHbmRad", 1.0E14D, 1.0D, 1.0E30D, "Calibration: Becquerel of the Nuclear Radiation source per 1 RAD/s of HBM radiation. Needed in both modes. Formula: new = current x expected Sv/h / measured Sv/h, where expected = RAD/s x 36. /nrc radstatus prints both numbers and the suggested value.");
        HBM_ISOTOPE = string("isotope", "nr:cs_137", "Nuclear Radiation isotope used for HBM sources.");

        section("compat.hbm.mirror");
        HBM_AUTHORITY = choice("authority", "NR_CHUNKS", List.of("NR_CHUNKS", "BOTH", "NR_ALL"),
                "MIRROR mode only. Who hurts players. NR_CHUNKS: Nuclear Radiation, HBM's dose is off only where the bridge covers the player. BOTH: both apply their dose. NR_ALL: HBM never hurts players.");
        HBM_NR_TO_HBM = bool("nrToHbm", true, "MIRROR mode only. Nuclear Radiation sources near a player also raise HBM chunk radiation, so HBM geigers agree. Off: HBM never sees Nuclear Radiation.");
        HBM_NR_TO_HBM_CAP = decimal("nrToHbmCap", 4.0D, 0.0D, 1000.0D, "MIRROR mode only. Highest RAD/s Nuclear Radiation may add to HBM. Keep it below HBM's block decay threshold.");
        HBM_NR_RANGE = integer("nrRange", 32, 4, 128, "MIRROR mode only. Blocks around a player searched for Nuclear Radiation sources.");

        section("compat.hbm.nr_only");
        TAKEOVER_HALF_LIFE = decimal("halfLifeSeconds", 120.0D, 1.0D, 86400.0D, "Half life of the radiation kept per 16x16x16 section. HBM's own default is 120.");
        TAKEOVER_MIN_RAD = decimal("minRad", 0.05D, 0.0D, 100.0D, "Sections below this level are dropped.");
        TAKEOVER_MAX_SOURCES = integer("maxSourcesPerLevel", 1024, 16, 65536, "Most Nuclear Radiation sources created per dimension.");
        TAKEOVER_MAX_SECTIONS = integer("maxSectionsPerLevel", 4096, 64, 262144, "Most radioactive sections tracked per dimension by the spreading. Radiation never spreads into a new section once the limit is reached. Sections written by HBM itself are not limited.");
        TAKEOVER_SPREAD = bool("spread", true, "Radiation diffuses into open neighbour sections. Off: no spreading work at all.");
        TAKEOVER_SPREAD_RATE = decimal("spreadRate", 0.15D, 0.0D, 0.6D, "Share of the level difference that flows per pass.");
        TAKEOVER_SPREAD_MIN_RAD = decimal("spreadMinRad", 0.5D, 0.0D, 100.0D, "Sections below this level do not spread.");
        TAKEOVER_BLOCK_DECAY = bool("blockDecay", true, "Strong radiation kills grass and leaves through HBM's own block decay. Off: no block work at all.");
        TAKEOVER_DECAY_MIN_RAD = decimal("decayMinRad", 5.0D, 0.0D, 1000.0D, "Section level needed for block decay.");
        TAKEOVER_DECAY_BLOCKS = integer("decayBlocksPerPass", 16, 1, 512, "Most blocks decayed per pass.");

        section("compat.hbm.content");
        CONTENT_ENABLED = bool("enabled", true, "Teach Nuclear Radiation the elements and items HBM has. Off: nothing of HBM's content is registered.");
        CONTENT_ISOTOPES = bool("registerIsotopes", true, "Add HBM's missing elements (Tc-99, Ra-226, Schrabidium, Balefire ...) to Nuclear Radiation.");
        CONTENT_BINDINGS = bool("registerBindings", true, "Only in NR_ONLY mode: give HBM items a Nuclear Radiation binding. In MIRROR mode HBM irradiates them itself, bindings would count twice.");
        CONTENT_ITEM_BQ_PER_RAD = decimal("itemBqPerHbmRad", 1.95E13D, 1.0D, 1.0E30D, "Becquerel of an item binding per RAD/s of its HBM radiation.");

        section("compat.ntm_space");
        SPACE_ENABLED = bool("enabled", true, "NTM Space Continuum support: space radiation scaling.");
        SPACE_ISOTOPES = bool("registerIsotopes", true, "Add the extra elements NTM Space defines to Nuclear Radiation.");
        SPACE_AMBIENT_SCALE = decimal("ambientScale", 1.0D, 0.0D, 100.0D, "Extra factor on the HBM radiation of NTM Space dimensions, on top of NTM Space's own multiplier. Used in both radiation modes.");
        SPACE_NAMESPACE = string("dimensionNamespace", "ntmspace", "Namespace of the NTM Space dimensions.");

        section("compat.mekanism");
        MEK_ENABLED = bool("enabled", true, "Mekanism support. Off: Mekanism's Geiger counter, Dosimeter and HUD show only Mekanism's own radiation and its mixins are not applied after a restart.");
        MEK_MODE = choice("radiationMode", "INHERIT", MODES, "INHERIT uses radiation.defaultMode. NR_ONLY: Mekanism's own radiation damage is skipped, only Nuclear Radiation hurts. MIRROR: Mekanism keeps the damage of entities it irradiates directly. Radiation of blocks (barrels, meltdowns) is always turned into Nuclear Radiation sources by Nuclear Radiation itself. In both modes Mekanism's devices show Nuclear Radiation's level.");
        MEK_SV_SCALE = decimal("svScale", 1.0D, 0.0D, 1000.0D, "Calibration: factor from Nuclear Radiation Sv/h to the level Mekanism's devices show. 1.0 shows the same number as Nuclear Radiation's own display, which already includes its factor of 72 for the 20 minute day.");
        MEK_ISOTOPE = string("isotope", "nr:cs_137", "Nuclear Radiation isotope used when this compat has to create a source.");

        section("compat.create_nuclear");
        CN_ENABLED = bool("enabled", true, "Create Nuclear support. Nuclear Radiation already switches off Create Nuclear's own dose, effect and damage. This compat gives Nuclear Radiation the radioactive items and irradiated biomes Create Nuclear defines.");
        CN_ITEM_BINDINGS = bool("registerItemBindings", true, "Give every item Create Nuclear marks as radioactive a Nuclear Radiation binding. Items Nuclear Radiation already knows are skipped.");
        CN_BIOME_MIRROR = bool("biomeMirror", true, "A player standing in an irradiated biome of Create Nuclear gets a Nuclear Radiation source at their feet. Off: no player scan at all.");
        CN_INTERVAL = integer("intervalTicks", 20, 1, 200, "Ticks between two biome passes.");
        CN_ITEM_BQ_PER_VALUE = decimal("itemBqPerValue", 1.95E13D, 1.0D, 1.0E30D, "Calibration: Becquerel of an item binding per point of Create Nuclear radiation value.");
        CN_BIOME_BQ_PER_VALUE = decimal("biomeBqPerValue", 1.0E14D, 1.0D, 1.0E30D, "Calibration: Becquerel of the biome source per point of Create Nuclear biome radiation. Check /nrc radstatus and adjust.");
        CN_ISOTOPE = string("isotope", "nr:cs_137", "Nuclear Radiation isotope used for biome sources and for items with no better match.");

        section("compat.crowns");
        CROWNS_ENABLED = bool("enabled", true, "Create: CROWNS support. Running fuel assemblies become Nuclear Radiation sources. Off: the assembly mixin is not applied after a restart.");
        CROWNS_INTERVAL = integer("intervalTicks", 20, 5, 200, "Ticks between two updates of one assembly.");
        CROWNS_BQ_PER_ACTIVITY = decimal("bqPerActivity", 1.0E12D, 1.0D, 1.0E30D, "Calibration: Becquerel of an assembly source per point of CROWNS radioactive activity.");
        CROWNS_MIN_ACTIVITY = decimal("minActivity", 0.001D, 0.0D, 1000.0D, "Assemblies below this activity send nothing to Nuclear Radiation.");
        CROWNS_MAX_SOURCES = integer("maxSources", 256, 1, 4096, "Most assembly sources alive at once.");
        CROWNS_ISOTOPE = string("isotope", "nr:cs_137", "Nuclear Radiation isotope used for assembly sources.");

        section("compat.gregtech");
        GT_ENABLED = bool("enabled", true, "GregTech (GTCEu Modern) support. Radioactive GregTech materials become Nuclear Radiation sources and GregTech's protective equipment protects against Nuclear Radiation. Off: the hazard mixin is not applied after a restart and nothing is registered.");
        GT_MODE = choice("radiationMode", "INHERIT", MODES, "INHERIT uses radiation.defaultMode. NR_ONLY: the carcinogen GregTech applies for radioactive items is switched off, Nuclear Radiation does the damage. MIRROR: GregTech keeps its carcinogen and Nuclear Radiation sees the items as well, so both hurt.");
        GT_ITEM_BINDINGS = bool("registerItemBindings", true, "Give radioactive GregTech items (every item GregTech's hazard system treats as radioactive) a Nuclear Radiation binding. Items of other mods count when GregTech's universalHazards is on.");
        GT_BQ_PER_UNIT = decimal("itemBqPerUnit", 1.0E13D, 1.0D, 1.0E30D, "Calibration: Becquerel of an item binding per unit of GregTech hazard, which is the progression multiplier of the material times the ingots in the item (a nugget is 1/9, a block 9, a bucket about 7).");
        GT_ISOTOPE = string("isotope", "nr:cs_137", "Nuclear Radiation isotope for radioactive materials with no better match, for example those added by other mods.");
        GT_PPE = bool("ppeProtection", true, "Give GregTech's protective equipment (item tag gtceu:ppe_armor: hazmat suit, face mask, QuarkTech suit) protection against Nuclear Radiation.");
        GT_PPE_PROTECTION = decimal("ppePerPiece", 0.5D, 0.0D, 1.0D, "Protection of one piece. Pieces combine, 0.5 gives 94% with four pieces.");

        section("compat.curios");
        CURIOS_ENABLED = bool("enabled", true, "Curios support. A Geiger Counter or Dosimeter in a Curios slot works like one in the inventory: the HUD shows it. Off: the HUD mixin is not applied after a restart.");
        CURIOS_GEIGER_CLICKS = bool("geigerClicks", true, "A Geiger Counter in a Curios slot clicks like a held one.");

        section("compat.alexs_caves");
        AC_ENABLED = bool("enabled", true, "Alex's Caves support. Off: no mixin is applied after a restart and nothing is registered.");
        AC_MODE = choice("radiationMode", "INHERIT", MODES, "INHERIT uses radiation.defaultMode. NR_ONLY: the Irradiated effect and radioactive items no longer hurt by themselves, Nuclear Radiation does the damage. MIRROR: Alex's Caves keeps its own damage and Nuclear Radiation sees the effect as well, so both hurt.");
        AC_INTERVAL = integer("intervalTicks", 20, 1, 200, "Ticks between two passes over the players that carry the Irradiated effect.");
        AC_BQ_PER_LEVEL = decimal("bqPerEffectLevel", 1.0E14D, 1.0D, 1.0E30D, "Calibration: Becquerel of the source that follows an irradiated player, per effect level (amplifier + 1). Check /nrc radstatus and adjust.");
        AC_ITEM_BINDINGS = bool("registerItemBindings", true, "Give Alex's Caves radioactive items (uranium, waste, fissile core ...) a Nuclear Radiation binding. They stop applying the effect from the inventory in NR_ONLY mode.");
        AC_BQ_PER_CHANCE = decimal("itemBqPerChance", 2.0E16D, 1.0D, 1.0E30D, "Calibration: Becquerel of an item binding per point of the item's own irradiation chance (uranium has 0.001).");
        AC_HAZMAT = bool("hazmatProtection", true, "Give the Alex's Caves hazmat suit protection against Nuclear Radiation.");
        AC_HAZMAT_PROTECTION = decimal("hazmatPerPiece", 0.5D, 0.0D, 1.0D, "Protection of one hazmat piece. Pieces combine, 0.5 gives 94% with the full suit.");
        AC_ISOTOPE = string("isotope", "nr:u_238", "Nuclear Radiation isotope used for the player source and for items with no better match.");

        section("compat.potr");
        POTR_ENABLED = bool("enabled", true, "Pollution of the Realms support: radioactive dust in smoke. Burning or smelting radioactive items puts activity into the air of a chunk, it drifts with PotR's wind, rain washes it to the ground and it becomes Nuclear Radiation sources. Off: no mixin is applied after a restart and nothing is simulated.");
        POTR_PASS_TICKS = integer("passTicks", 100, 20, 1200, "Ticks between two simulation passes (decay, wind, rain, source updates).");
        POTR_MAX_CELLS = integer("maxChunks", 256, 8, 4096, "Most chunks that may hold airborne or ground activity at once, over all dimensions.");
        POTR_MIN_BQ = decimal("minBq", 1.0E9D, 1.0D, 1.0E30D, "A chunk below this activity (air and ground) is forgotten and its sources are removed.");
        POTR_ISOTOPE = string("isotope", "nr:cs_137", "Nuclear Radiation isotope of the dust and fallout sources.");
        POTR_FURNACE_SMOKE = bool("furnaceSmoke", true, "A lit furnace, smoker or blast furnace smelting a radioactive item releases part of its activity as dust. Off: furnaces are never touched.");
        POTR_FURNACE_SHARE = decimal("furnaceShare", 0.02D, 0.0D, 1.0D, "Share of the input stack's activity released per second of smelting.");
        POTR_CAMPFIRE_SMOKE = bool("campfireSmoke", true, "A lit campfire cooking a radioactive item releases dust. Off: campfires are never touched.");
        POTR_CAMPFIRE_SHARE = decimal("campfireShare", 0.05D, 0.0D, 1.0D, "Share of the cooked stack's activity released per second. Open fires hold the dust worse than furnaces.");
        POTR_AIR_HALF_LIFE = decimal("airHalfLifeSeconds", 300.0D, 10.0D, 86400.0D, "Seconds until half of the airborne activity of a chunk has dispersed.");
        POTR_AIR_ALTITUDE = integer("airAltitude", 24, 0, 128, "Blocks above the surface where the airborne source sits. Higher means less dose at ground level.");
        POTR_WIND = bool("wind", true, "Airborne activity drifts with the wind direction PotR reports. Off: it stays in the chunk where it was released.");
        POTR_WIND_SHIFT = decimal("windShift", 0.35D, 0.0D, 1.0D, "Share of a chunk's airborne activity that moves one chunk downwind per pass.");
        POTR_WIND_POLLUTANT = string("windPollutant", "carbon", "PotR pollutant whose motion direction counts as the wind.");
        POTR_RAIN = bool("rainWashout", true, "Rain brings airborne activity down as ground fallout. Off: nothing is ever deposited.");
        POTR_RAINOUT = decimal("rainoutShare", 0.3D, 0.0D, 1.0D, "Share of the airborne activity deposited per pass while it rains over the chunk.");
        POTR_ACID_MULT = decimal("acidRainMultiplier", 2.0D, 1.0D, 20.0D, "Factor on the rainout while PotR sulfur pollution is present in the chunk (acid rain).");
        POTR_GROUND_HALF_LIFE = decimal("groundHalfLifeSeconds", 7200.0D, 10.0D, 8640000.0D, "Seconds until half of the ground fallout of a chunk has decayed or been washed away.");
        POTR_FIRE = bool("fireResuspension", true, "Fire over a contaminated chunk lifts ground fallout back into the air. Off: fire is never touched.");
        POTR_FIRE_FRACTION = decimal("fireShare", 0.01D, 0.0D, 1.0D, "Share of the chunk's ground fallout lifted per fire tick.");
        POTR_RESPIRATORS = bool("respirators", true, "PotR respirators protect against Nuclear Radiation particles and gas.");
        POTR_RESPIRATOR_FILTER = bool("respiratorFilterCheck", true, "A PotR respirator protects only while PotR counts it as working (filter not used up, mask not broken). Off: it protects as long as it is worn. Needs the PotR mixins, a restart applies a change of compat.potr.enabled.");
        POTR_RESPIRATOR_PARTICLES = decimal("respiratorProtection", 0.7D, 0.0D, 1.0D, "Alpha and beta protection of a worn respirator. Gamma and neutrons are not stopped by a filter.");

        section("compat.pollutant_pump");
        PUMP_ENABLED = bool("enabled", true, "Pollutant Pump support. The pump cleans airborne activity together with the pollutant it sucks. Needs the PotR compat.");
        PUMP_SCRUB_PER_UNIT = decimal("scrubPerUnit", 0.002D, 0.0D, 1.0D, "Share of the chunk's airborne activity removed per unit of pollutant sucked.");
        PUMP_MOVE_OPEN_AIR = bool("moveOpenAir", true, "When the pump vents into open air the removed activity appears at the vent. Off: it is destroyed.");

        section("compat.adchimneys");
        CHIM_ENABLED = bool("enabled", true, "Advanced Chimneys support. Dust of a furnace below a chimney leaves at the top of the chimney. Needs the PotR compat.");
        CHIM_MAX_SCAN = integer("maxHeight", 64, 1, 256, "Most chimney blocks followed upwards.");

        section("compat.burnt");
        BURNT_ENABLED = bool("enabled", true, "Burnt support: Burnt's fires and smouldering blocks lift fallout, and Burnt's wind carries it. Needs the PotR compat. Off: the Burnt mixin is not applied after a restart.");
        BURNT_FIRE_MULT = decimal("fireMultiplier", 1.5D, 0.0D, 20.0D, "Factor on potr fireShare for vanilla fire while Burnt is installed.");
        BURNT_SMOLDER = bool("smolderResuspension", true, "Burnt's smouldering blocks over a contaminated chunk lift ground fallout back into the air. Off: smouldering never touches fallout.");
        BURNT_SMOLDER_SHARE = decimal("smolderShare", 0.005D, 0.0D, 1.0D, "Share of the chunk's ground fallout lifted per smouldering tick that Burnt reports.");
        BURNT_IGNITE = bool("igniteBurst", true, "A block that Burnt sets on fire over a contaminated chunk lifts a one-time burst of fallout. Off: igniting never touches fallout.");
        BURNT_IGNITE_SHARE = decimal("igniteShare", 0.03D, 0.0D, 1.0D, "Share of the chunk's ground fallout lifted when Burnt ignites a block.");
        BURNT_WIND = bool("useBurntWind", true, "Fallout drifts along Burnt's wind (angle and speed, also fed by Weather2, Living Wind and the other wind mods Burnt bridges) instead of PotR's wind. Off, or when Burnt's wind is switched off: PotR's wind is used.");
        BURNT_WIND_REFERENCE = decimal("windReferenceSpeed", 10.0D, 0.1D, 1000.0D, "Burnt wind speed at which the drift equals compat.potr.windShift. Faster wind drifts more, slower wind less.");
        BURNT_WIND_MAX = decimal("windMaxFactor", 3.0D, 1.0D, 20.0D, "Largest factor the Burnt wind speed may put on the drift.");

        section("compat.sq_nuclear");
        SQ_ENABLED = bool("enabled", true, "SQ-Nuclear support. Off: no mixin is applied after a restart and nothing is registered.");
        SQ_MODE = choice("radiationMode", "INHERIT", MODES, "INHERIT uses radiation.defaultMode. NR_ONLY: SQ-Nuclear's radiation sickness is skipped for players, Nuclear Radiation does the damage (SQ-Nuclear's dose, devices, decontamination and gear keep working). MIRROR: both keep their own damage, so both hurt.");
        SQ_INTERVAL = integer("intervalTicks", 20, 1, 200, "Ticks between two passes over the players. SQ-Nuclear itself updates once per second.");
        SQ_BQ_PER_SVH = decimal("bqPerSvPerHour", 2.78E12D, 1.0D, 1.0E30D, "Calibration: Becquerel of the source that follows a player, per Sv/h that SQ-Nuclear says the player receives. Check /nrc radstatus and adjust.");
        SQ_MIN_SVH = decimal("minSvPerHour", 1.0E-6D, 0.0D, 1000.0D, "Below this rate (Sv/h in SQ-Nuclear) a player gets no source. SQ-Nuclear's own background is 2.7E-7.");
        SQ_HAZMAT = bool("hazmatProtection", true, "Give SQ-Nuclear hazmat suits and the respirator protection against Nuclear Radiation, using SQ-Nuclear's own suit values. Off: SQ-Nuclear's suit is applied to the player's source instead, so it never protects against other Nuclear Radiation sources.");
        SQ_RESPIRATOR_FILTER = bool("respiratorFilterCheck", true, "Nuclear Radiation counts the SQ-Nuclear respirator as protection only while it still has filter time left. Needs hazmatProtection.");
        SQ_ISOTOPE = string("isotope", "nr:cs_137", "Nuclear Radiation isotope used for the source that follows a player.");

        section("compat.burnt_additions");
        BA_ENABLED = bool("enabled", true, "Burnt Additions support. Off: the Burnt Additions mixins are not applied after a restart and nothing is registered.");
        BA_MASK = bool("breathingEquipment", true, "Helmets in the tag burnt_additions:breathing_equipment (the Gas Mask and anything an addon adds) also protect against airborne radiation. Items Nuclear Radiation already has a protection for are left alone.");
        BA_MASK_PROTECTION = decimal("breathingProtection", 0.5D, 0.0D, 1.0D, "Alpha and beta protection of such a helmet, 0 = none, 1 = full. Gamma and neutrons are not stopped by a mask.");
        BA_FIRE = bool("fireResuspension", true, "Burnt Additions' soul fire, flaming tar and devil flames lift ground fallout like vanilla fire does. Needs the PotR compat.");
        BA_FIRE_SHARE = decimal("fireShare", 0.02D, 0.0D, 1.0D, "Share of the chunk's ground fallout lifted per tick of such a fire.");
        BA_ERUPTION = bool("eruptionResuspension", true, "A Burnt Additions eruption block lifts a large part of the ground fallout of its chunk. Needs the PotR compat.");
        BA_ERUPTION_SHARE = decimal("eruptionShare", 0.25D, 0.0D, 1.0D, "Share of the chunk's ground fallout lifted per eruption tick.");

        section("compat.detonations");
        DET_ENABLED = bool("enabled", true, "Alex's Caves nuclear explosions, including the ones of the Nuclear Bomb Bay, leave radioactive fallout in Nuclear Radiation. Off: the Nuke Bay mixin is not applied after a restart and no explosion is watched.");
        DET_NUKE_BAY_MULT = decimal("nukeBayMultiplier", 1.0D, 0.0D, 100.0D, "Factor on the fallout of every Nuclear Bomb Bay bomb. A bay drops many bombs in a row, lower it if that is too much, 0 = no fallout from the bay.");
        DET_BQ_PER_SQ_BLOCK = decimal("bqPerSquareBlock", 4.0E10D, 1.0D, 1.0E30D, "Calibration: total Becquerel of fallout per square block of blast radius. Radius 15 gives 9E12 Bq with the default.");
        DET_CORE_SHARE = decimal("groundZeroShare", 0.4D, 0.0D, 1.0D, "Share of the fallout that stays at ground zero as a hot spot.");
        DET_AIR_SHARE = decimal("airShare", 0.3D, 0.0D, 1.0D, "Share of the fallout lifted into the air so it drifts with the wind. Needs the PotR compat, otherwise this share is spread over the ring.");
        DET_RING_MULT = decimal("falloutRadiusMultiplier", 2.5D, 1.0D, 20.0D, "Outer radius of the ring of hot spots, as a multiple of the blast radius.");
        DET_LIFETIME_MINUTES = integer("hotSpotMinutes", 120, 1, 100000, "Minutes of game time (1200 ticks each) until a hot spot has faded to 1% of its start strength and is removed.");
        DET_MAX_SPOTS = integer("maxHotSpots", 96, 8, 4096, "Most hot spots alive at the same time. A new detonation removes the oldest ones when the limit is reached.");
        DET_ISOTOPE = string("isotope", "nr:cs_137", "Nuclear Radiation isotope of the hot spots.");

        section("compat.kubejs");
        KJS_ENABLED = bool("enabled", true, "KubeJS bridge: the NRC object in server scripts. Off: scripts cannot reach Nuclear Radiation Compatibility and no script source or handler is kept.");
        KJS_MAX_SOURCES = integer("maxScriptSources", 256, 1, 65536, "Most radiation sources scripts may keep alive at once.");
        KJS_ISOTOPE = string("isotope", "nr:cs_137", "Nuclear Radiation isotope of a script source when the script does not name one.");

        section("compat.nr_optimizations");
        OPT_ENABLED = bool("enabled", true, "Performance fixes for Nuclear Radiation. Off: the mixins are not applied after a restart.");
        OPT_RADIUS_CAP = integer("nearbyRadiusCap", 64, 4, 256, "Largest radius in blocks Nuclear Radiation scans for entities around a dosed entity. 64 is Nuclear Radiation's own default, lower values are faster but entities far from a source stop being irradiated by it.");
        OPT_MUTATION_NTH = integer("mutationCheckEveryNthCall", 1, 1, 100, "Only every Nth mutation check of an entity really runs, counted in Nuclear Radiation samples. 1 = off, vanilla behaviour. The saving is small, measure with spark before raising it.");
        OPT_SKIPPED_NAMESPACES = string("skippedEntityNamespaces", "", "Comma separated mod ids whose mobs Nuclear Radiation does not simulate. The entity tag nuclearradiationcompatibility:nr_skipped_entities does the same per entity.");
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private NrcConfig() {}

    private static void section(String name) {
        for (int i = 0; i < depth; i++) BUILDER.pop();
        section = name;
        String[] parts = name.split("\\.");
        depth = parts.length;
        for (String part : parts) BUILDER.push(part);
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
