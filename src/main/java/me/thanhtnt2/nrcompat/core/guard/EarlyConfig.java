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
                VALUES.put(table + "." + line.substring(0, equals).strip(), line.substring(equals + 1).strip());
            }
        } catch (IOException | RuntimeException ignored) {
            // unreadable file: everything counts as enabled
        }
    }

    public static synchronized boolean enabled(String key) {
        load();
        return !"false".equals(VALUES.get(key));
    }
}
