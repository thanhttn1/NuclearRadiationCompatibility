package me.thanhtnt2.nrcompat.core.nr;

import java.lang.reflect.Field;
import java.util.List;

import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import me.thanhtnt2.nrcompat.core.event.ServerEvents;
import me.thanhtnt2.nrcompat.core.guard.Reflect;

public final class NrReloadHooks {
    private static final String[] HOOK_LISTS = {"AFTER_ISOTOPES_RELOAD", "AFTER_BINDINGS_RELOAD", "AFTER_SHIELDING_RELOAD", "AFTER_ARMOR_RELOAD"};

    private NrReloadHooks() {}

    /** Asks to be told when Nuclear Radiation has rebuilt its tables, which is later than the tag update. */
    @SuppressWarnings("unchecked")
    public static boolean install() {
        if (!Reflect.exists("igentuman.nr.events.NREvents")) return false;
        try {
            Class<?> events = Reflect.cls("igentuman.nr.events.NREvents");
            for (String name : HOOK_LISTS) {
                Field field = events.getField(name);
                ((List<Runnable>) field.get(null)).add(ServerEvents::requestDataReload);
            }
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            NuclearRadiationCompatibility.LOGGER.warn("Nuclear Radiation reload hooks not available, using the tag update instead: {}", e.toString());
            return false;
        }
    }
}
