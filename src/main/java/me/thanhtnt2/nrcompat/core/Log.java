package me.thanhtnt2.nrcompat.core;

import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import me.thanhtnt2.nrcompat.core.config.Settings;

public final class Log {
    private Log() {}

    public static boolean debugOn() {
        return !"NORMAL".equals(Settings.logLevel);
    }

    public static boolean verboseOn() {
        return "VERBOSE".equals(Settings.logLevel);
    }

    // logged at INFO so the lines reach latest.log without touching the game's log4j levels
    public static void debug(String format, Object... args) {
        if (debugOn()) NuclearRadiationCompatibility.LOGGER.info("[debug] " + format, args);
    }

    public static void verbose(String format, Object... args) {
        if (verboseOn()) NuclearRadiationCompatibility.LOGGER.info("[verbose] " + format, args);
    }
}
