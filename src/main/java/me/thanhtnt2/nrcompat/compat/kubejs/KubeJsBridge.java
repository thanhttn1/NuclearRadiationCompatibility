package me.thanhtnt2.nrcompat.compat.kubejs;

import java.util.List;

import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.ApiMismatchException;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import net.minecraft.server.MinecraftServer;

public final class KubeJsBridge extends GuardedModule {
    public static final String ID = "kubejs_bridge";
    public static final KubeJsBridge INSTANCE = new KubeJsBridge();
    private static final String PLUGIN_CLASS = "me.thanhtnt2.nrcompat.compat.kubejs.plugin.NrcKubeJsPlugin";

    private KubeJsBridge() {
        super(ID, new String[] {"kubejs", "nuclear_radiation"});
    }

    @Override
    protected boolean configEnabled() {
        return Settings.kjsEnabled;
    }

    @Override
    protected void probe() {
        // the plugin is left out of the jar when the build had no KubeJS to compile against
        if (!Reflect.exists(PLUGIN_CLASS)) throw new ApiMismatchException("this build of the mod has no KubeJS plugin");
        NrcScripting.INSTANCE.prepare();
    }

    @Override
    protected String activeNote() {
        return "";
    }

    @Override
    public void onServerStarted(MinecraftServer server) {
        if (!isActive()) return;
        guarded(() -> NrcScripting.INSTANCE.onServerStarted(server));
    }

    @Override
    public void onDataLoaded(MinecraftServer server) {
        if (!isActive()) return;
        guarded(() -> NrcScripting.INSTANCE.reapply(server));
    }

    @Override
    public void onServerStopping(MinecraftServer server) {
        if (!isActive()) return;
        guarded(() -> NrcScripting.INSTANCE.onServerStopping(server));
    }

    public List<String> describe() {
        return List.of("KubeJS scripts: " + NrcScripting.INSTANCE.summary());
    }
}
