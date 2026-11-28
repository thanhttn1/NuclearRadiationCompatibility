package me.thanhtnt2.nrcompat.api;

import java.util.List;
import java.util.Optional;

import me.thanhtnt2.nrcompat.core.module.ModuleRegistry;

public final class NrcApi {
    private NrcApi() {}

    public static List<CompatModule> modules() {
        return ModuleRegistry.all();
    }

    public static Optional<CompatModule> module(String id) {
        return ModuleRegistry.find(id);
    }

    public static boolean isModuleActive(String id) {
        return module(id).map(CompatModule::isActive).orElse(false);
    }
}
