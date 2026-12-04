package me.thanhtnt2.nrcompat.compat.gregtech.guard;

import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

import me.thanhtnt2.nrcompat.core.Log;

public final class GtGuard {
    // our own scans must see the radioactive materials the hazard mixin hides from GregTech
    private static final ThreadLocal<Boolean> SCANNING = new ThreadLocal<>();
    private static final Map<Object, Boolean> RADIOACTIVE = new ConcurrentHashMap<>();

    private GtGuard() {}

    public static boolean scanning() {
        return Boolean.TRUE.equals(SCANNING.get());
    }

    public static <T> T scan(Callable<T> work) throws Exception {
        SCANNING.set(Boolean.TRUE);
        try {
            return work.call();
        } finally {
            SCANNING.remove();
        }
    }

    /** Cached per material, GregTech asks for every stack of every inventory every tick. */
    public static boolean radioactive(GtApi api, Object material) {
        if (api.isNullMaterial(material)) return false;
        return RADIOACTIVE.computeIfAbsent(material, key -> classify(api, key));
    }

    private static boolean classify(GtApi api, Object material) {
        try {
            return api.isRadioactive(api.hazardOf(material));
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.debug("[gregtech] material could not be classified: {}", e.toString());
            return false;
        }
    }

    public static void forget() {
        RADIOACTIVE.clear();
    }

    public static int knownRadioactive() {
        return (int) RADIOACTIVE.values().stream().filter(Boolean::booleanValue).count();
    }
}
