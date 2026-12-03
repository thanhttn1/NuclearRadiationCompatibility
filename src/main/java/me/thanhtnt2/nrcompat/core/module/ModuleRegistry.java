package me.thanhtnt2.nrcompat.core.module;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import me.thanhtnt2.nrcompat.api.CompatModule;
import net.minecraft.server.MinecraftServer;

public final class ModuleRegistry {
    private static final List<CompatModule> MODULES = new CopyOnWriteArrayList<>();

    private ModuleRegistry() {}

    public static void register(CompatModule module) {
        if (find(module.id()).isPresent()) {
            NuclearRadiationCompatibility.LOGGER.warn("[{}] a module with this id is already registered, the second one is ignored", module.id());
            return;
        }
        MODULES.add(module);
    }

    public static List<CompatModule> all() {
        return List.copyOf(MODULES);
    }

    public static Optional<CompatModule> find(String id) {
        return MODULES.stream().filter(m -> m.id().equals(id)).findFirst();
    }

    /** Re-evaluates the guards of every guarded module, in registration order so dependencies settle first. */
    public static void refreshAll() {
        for (CompatModule module : MODULES) {
            if (module instanceof GuardedModule guarded) guarded.refresh();
        }
    }

    // no lambda here, this runs for every module on every tick
    public static void tick(MinecraftServer server) {
        for (CompatModule module : MODULES) {
            try {
                module.onServerTick(server);
            } catch (Throwable t) {
                fail(module, t);
            }
        }
    }

    public static void started(MinecraftServer server) {
        refreshAll();
        for (CompatModule module : MODULES) isolate(module, () -> module.onServerStarted(server));
    }

    public static void stopping(MinecraftServer server) {
        for (CompatModule module : MODULES) isolate(module, () -> module.onServerStopping(server));
    }

    public static void saving(MinecraftServer server) {
        for (CompatModule module : MODULES) isolate(module, () -> module.onLevelSave(server));
    }

    public static void dataLoaded(MinecraftServer server) {
        for (CompatModule module : MODULES) isolate(module, () -> module.onDataLoaded(server));
    }

    public static List<String> describe() {
        List<String> lines = new ArrayList<>();
        for (CompatModule m : MODULES) {
            String detail = m.statusDetail().isEmpty() ? "" : " - " + m.statusDetail();
            lines.add(m.id() + ": " + m.status() + detail);
        }
        return lines;
    }

    /** One broken module must never stop the others, and never the server. */
    private static void isolate(CompatModule module, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            fail(module, t);
        }
    }

    private static void fail(CompatModule module, Throwable t) {
        if (module instanceof GuardedModule guarded) guarded.recordError(t);
        else NuclearRadiationCompatibility.LOGGER.warn("[{}] failed", module.id(), t);
    }
}
