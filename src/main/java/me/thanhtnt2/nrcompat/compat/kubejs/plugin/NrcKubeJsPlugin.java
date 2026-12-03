package me.thanhtnt2.nrcompat.compat.kubejs.plugin;

import dev.latvian.mods.kubejs.plugin.ClassFilter;
import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.script.BindingRegistry;
import dev.latvian.mods.kubejs.script.ScriptManager;
import dev.latvian.mods.kubejs.script.ScriptType;
import me.thanhtnt2.nrcompat.compat.kubejs.NrcScripting;

public final class NrcKubeJsPlugin implements KubeJSPlugin {
    private static final String BINDING_NAME = "NRC";
    private static final String API_PACKAGE = "me.thanhtnt2.nrcompat.api";

    @Override
    public void registerBindings(BindingRegistry bindings) {
        if (bindings.type() != ScriptType.SERVER) return;
        bindings.add(BINDING_NAME, NrcScripting.INSTANCE);
    }

    @Override
    public void registerClasses(ClassFilter filter) {
        filter.allow(API_PACKAGE);
    }

    @Override
    public void beforeScriptsLoaded(ScriptManager manager) {
        if (manager.scriptType != ScriptType.SERVER) return;
        NrcScripting.INSTANCE.resetForReload();
    }
}
