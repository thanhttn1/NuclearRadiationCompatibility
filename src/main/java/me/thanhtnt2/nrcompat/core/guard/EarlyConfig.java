package me.thanhtnt2.nrcompat.core.guard;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class EarlyConfig {
    private EarlyConfig() {}

    public static final String HBM_TAKEOVER = "hbmTakeover";
    public static final String HBM_IMMUNITY = "hbmImmunity";
    public static final String MEKANISM_BRIDGE = "mekanismBridge";
    public static final String NR_OPTIMIZATIONS = "nrOptimizations";
    public static final String CROWNS_BRIDGE = "crownsBridge";
    public static final String[] KEYS = {HBM_TAKEOVER, HBM_IMMUNITY, MEKANISM_BRIDGE, NR_OPTIMIZATIONS, CROWNS_BRIDGE};

    private static final Path FILE = Path.of("config", "nuclearradiationcompatibility-mixins.properties");
    private static final Properties PROPS = new Properties();
    private static boolean loaded = false;

    private static synchronized void load() {
        if (loaded) return;
        loaded = true;
        if (Files.exists(FILE)) {
            try (InputStream in = Files.newInputStream(FILE)) {
                PROPS.load(in);
            } catch (IOException ignored) {
                // unreadable file: defaults are used
            }
        }
        boolean missing = false;
        for (String key : KEYS) {
            if (PROPS.containsKey(key)) continue;
            PROPS.setProperty(key, "true");
            missing = true;
        }
        if (missing || !Files.exists(FILE)) save();
    }

    public static synchronized boolean get(String key) {
        load();
        return Boolean.parseBoolean(PROPS.getProperty(key, "true"));
    }

    public static synchronized void set(String key, boolean value) {
        load();
        PROPS.setProperty(key, Boolean.toString(value));
    }

    public static synchronized void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream out = Files.newOutputStream(FILE)) {
                PROPS.store(out, "Nuclear Radiation Compatibility - mixin switches (restart the game after editing)");
            }
        } catch (IOException ignored) {
            // read-only folder: nothing to do
        }
    }
}
