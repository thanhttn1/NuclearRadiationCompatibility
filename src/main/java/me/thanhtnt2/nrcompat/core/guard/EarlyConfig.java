package me.thanhtnt2.nrcompat.core.guard;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class EarlyConfig {
    private EarlyConfig() {}

    public static final String HBM = "compat.hbm.enabled";
    public static final String MEKANISM = "compat.mekanism.enabled";
    public static final String CROWNS = "compat.crowns.enabled";
    public static final String ALEXS_CAVES = "compat.alexs_caves.enabled";
    public static final String POTR = "compat.potr.enabled";
    public static final String BURNT = "compat.burnt.enabled";
    public static final String BURNT_ADDITIONS = "compat.burnt_additions.enabled";
    public static final String GREGTECH = "compat.gregtech.enabled";
    public static final String CURIOS = "compat.curios.enabled";
    public static final String NUKES = "compat.detonations.enabled";
    public static final String SQ_NUCLEAR = "compat.sq_nuclear.enabled";
    public static final String ARMOR_GUARD = POTR + "|" + SQ_NUCLEAR;
    public static final String NR_OPTIMIZATIONS = "compat.nr_optimizations.enabled";

    private static final Path FILE = Path.of("config", "nuclearradiationcompatibility-common.toml");
    private static final Map<String, String> VALUES = new HashMap<>();
    private static boolean loaded = false;

    // mixins are chosen before the config system starts, so the TOML file is read directly
    private static synchronized void load() {
        if (loaded) return;
        loaded = true;
        if (!Files.exists(FILE)) return;
        try {
            String table = "";
            for (String raw : Files.readAllLines(FILE)) {
                String line = raw.strip();
                if (line.isEmpty() || line.startsWith("#")) continue;
                if (line.startsWith("[") && line.endsWith("]")) {
                    table = line.substring(1, line.length() - 1).strip();
                    continue;
                }
                int equals = line.indexOf('=');
                if (equals <= 0) continue;
                VALUES.put(table + "." + line.substring(0, equals).strip(), value(line.substring(equals + 1)));
            }
        } catch (IOException | RuntimeException ignored) {
            // unreadable file: everything counts as enabled
        }
    }

    // drops a trailing comment and quotes, so `enabled = false # off` still reads as false
    private static String value(String raw) {
        String text = raw.strip();
        boolean quoted = text.startsWith("\"") || text.startsWith("'");
        if (quoted) {
            int end = text.indexOf(text.charAt(0), 1);
            return end < 0 ? text.substring(1) : text.substring(1, end);
        }
        int hash = text.indexOf('#');
        return (hash < 0 ? text : text.substring(0, hash)).strip().toLowerCase(java.util.Locale.ROOT);
    }

    public static synchronized boolean enabled(String key) {
        load();
        return !"false".equals(VALUES.get(key));
    }
}
