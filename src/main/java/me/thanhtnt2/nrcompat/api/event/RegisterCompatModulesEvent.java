package me.thanhtnt2.nrcompat.api.event;

import java.util.ArrayList;
import java.util.List;

import me.thanhtnt2.nrcompat.api.CompatModule;
import net.neoforged.bus.api.Event;
import net.neoforged.fml.event.IModBusEvent;

public final class RegisterCompatModulesEvent extends Event implements IModBusEvent {
    private final List<CompatModule> modules = new ArrayList<>();

    public void register(CompatModule module) {
        modules.add(module);
    }

    public List<CompatModule> getModules() {
        return List.copyOf(modules);
    }
}
