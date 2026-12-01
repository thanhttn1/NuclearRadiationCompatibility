package me.thanhtnt2.nrcompat.compat.burnt;

import java.util.List;
import java.util.Map;

import me.thanhtnt2.nrcompat.compat.potr.PotrFallout;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;

public final class BurntBridge extends GuardedModule {
    public static final String ID = "burnt_bridge";
    public static final BurntBridge INSTANCE = new BurntBridge();

    private BurntBridge() {
        super(ID, new String[] {"burnt", "adpother", "nuclear_radiation"}, PotrFallout.ID);
    }

    @Override
    protected boolean configEnabled() {
        return Settings.burntEnabled;
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of("burnt", List.of("1."));
    }

    @Override
    protected void probe() {
        Reflect.cls("net.pixelbank.burnt.util.BurntTags");
    }

    public double fireFactor() {
        return isActive() ? Settings.burntFireMult : 1.0D;
    }
}
