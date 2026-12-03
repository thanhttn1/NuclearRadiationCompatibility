package me.thanhtnt2.nrcompat.compat.kubejs;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;

import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import me.thanhtnt2.nrcompat.api.NrcApi;
import me.thanhtnt2.nrcompat.api.NuclearDetonations;
import me.thanhtnt2.nrcompat.api.event.ForeignSourceBridgeEvent;
import me.thanhtnt2.nrcompat.api.event.NuclearDetonationEvent;
import me.thanhtnt2.nrcompat.core.Log;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.event.ServerEvents;
import me.thanhtnt2.nrcompat.core.nr.ContentCatalog;
import me.thanhtnt2.nrcompat.core.nr.NrAccess;
import me.thanhtnt2.nrcompat.core.nr.NrArmor;
import me.thanhtnt2.nrcompat.core.nr.SourceLedger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

public final class NrcScripting {
    public static final NrcScripting INSTANCE = new NrcScripting();
    private static final String LEDGER = "kubejs_sources";
    private static final int ERROR_LOG_LIMIT = 5;

    private record ArmorEntry(double xray, double alpha, double beta, double neutron, boolean gas) {}

    private record ForeignHandler(String modId, Consumer<ForeignSourceScript> handler) {}

    // the dimension is kept as plain text so the ledger and the lookups agree on one spelling
    private record ScriptSource(String dimension, UUID id, Object handle, double bq, String isotope) {}

    private final List<Consumer<DetonationScript>> detonationHandlers = new CopyOnWriteArrayList<>();
    private final List<ForeignHandler> foreignHandlers = new CopyOnWriteArrayList<>();
    private final Map<Item, ArmorEntry> armor = new LinkedHashMap<>();
    private final Map<Item, Map.Entry<String, Double>> itemBindings = new LinkedHashMap<>();
    private final Map<String, ScriptSource> sources = new LinkedHashMap<>();
    private final Map<String, NrAccess> accessByIsotope = new HashMap<>();
    private NrArmor nrArmor;
    private int handlerErrors;

    private NrcScripting() {}

    void prepare() {
        nrArmor = new NrArmor();
    }

    // ---------------------------------------------------------------- status

    /** Ids of every compat module. */
    public List<String> modules() {
        return NrcApi.modules().stream().map(module -> module.id()).toList();
    }

    public boolean isActive(String moduleId) {
        return NrcApi.isModuleActive(moduleId);
    }

    public String status(String moduleId) {
        return NrcApi.module(moduleId).map(module -> module.status().name()).orElse("UNKNOWN");
    }

    String summary() {
        return detonationHandlers.size() + " detonation handlers, " + foreignHandlers.size() + " source handlers, " + armor.size() + " armor entries, "
                + itemBindings.size() + " item bindings, " + sources.size() + " sources";
    }

    // ---------------------------------------------------------------- events

    /** Runs the function for every nuclear detonation. It may change the radius and the strength or cancel the fallout. */
    public void onDetonation(Consumer<DetonationScript> handler) {
        if (!enabled()) return;
        detonationHandlers.add(handler);
    }

    /** Runs the function for the radiation any other mod puts on a player, before it becomes a Nuclear Radiation source. */
    public void onForeignSource(Consumer<ForeignSourceScript> handler) {
        onForeignSource("*", handler);
    }

    /** Same, only for one mod, for example alexscaves, sqnuclear or createnuclear. */
    public void onForeignSource(String modId, Consumer<ForeignSourceScript> handler) {
        if (!enabled()) return;
        foreignHandlers.add(new ForeignHandler(modId, handler));
    }

    void fireDetonation(NuclearDetonationEvent event) {
        if (detonationHandlers.isEmpty()) return;
        DetonationScript view = new DetonationScript(event);
        for (Consumer<DetonationScript> handler : detonationHandlers) run(() -> handler.accept(view));
    }

    void fireForeignSource(ForeignSourceBridgeEvent event) {
        if (foreignHandlers.isEmpty()) return;
        ForeignSourceScript view = new ForeignSourceScript(event);
        for (ForeignHandler entry : foreignHandlers) {
            if (!entry.modId().equals("*") && !entry.modId().equals(event.getSourceModId())) continue;
            run(() -> entry.handler().accept(view));
        }
    }

    // a script mistake must never reach the mod that raised the event, it is logged and the event goes on
    private void run(Runnable handler) {
        try {
            handler.run();
        } catch (RuntimeException e) {
            handlerErrors++;
            if (handlerErrors <= ERROR_LOG_LIMIT) NuclearRadiationCompatibility.LOGGER.warn("[{}] a KubeJS handler failed: {}", KubeJsBridge.ID, e.toString());
        }
    }

    // ---------------------------------------------------------------- detonations

    /** Sets off the fallout of a nuclear detonation. @return true when fallout was created */
    public boolean detonate(Level level, double x, double y, double z, double blastRadius) {
        if (!enabled() || !(level instanceof ServerLevel server)) return false;
        return NuclearDetonations.detonate(server, BlockPos.containing(x, y, z), blastRadius, "kubejs");
    }

    /**
     * Teaches the bridge the blast radius of an explosion entity type. The type must be in the entity tag
     * nuclearradiationcompatibility:nuclear_explosions, which a datapack or a KubeJS tag event can fill.
     */
    public void radiusOf(String entityTypeId, ToDoubleFunction<Entity> reader) {
        if (!enabled()) return;
        BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(entityTypeId))
                .ifPresent(type -> NuclearDetonations.registerRadiusReader(type, reader));
    }

    // ---------------------------------------------------------------- sources

    /** Creates a radiation source and returns its id, or an empty text when it could not be made. */
    public String addSource(Level level, double x, double y, double z, double bq) {
        return addSource(level, x, y, z, bq, Settings.kjsIsotope);
    }

    public String addSource(Level level, double x, double y, double z, double bq, String isotope) {
        if (!enabled() || !(level instanceof ServerLevel server) || bq <= 0.0D) return "";
        if (sources.size() >= Settings.kjsMaxSources) return "";
        try {
            NrAccess access = access(isotope);
            Object handle = access.addSource(server, BlockPos.containing(x, y, z), bq);
            String id = access.idOf(handle).toString();
            sources.put(id, new ScriptSource(server.dimension().location().toString(), UUID.fromString(id), handle, bq, isotope));
            writeLedger(server.getServer());
            return id;
        } catch (ReflectiveOperationException | IOException | RuntimeException e) {
            NuclearRadiationCompatibility.LOGGER.warn("[{}] addSource failed: {}", KubeJsBridge.ID, e.toString());
            return "";
        }
    }

    /** Changes the strength of a source made by addSource. */
    public boolean setSourceBq(String id, double bq) {
        ScriptSource source = sources.get(id);
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (!enabled() || source == null || server == null || bq <= 0.0D) return false;
        ServerLevel level = levelOf(server, source);
        if (level == null) return false;
        try {
            access(source.isotope()).updateSource(level, source.handle(), bq);
            sources.put(id, new ScriptSource(source.dimension(), source.id(), source.handle(), bq, source.isotope()));
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    public boolean removeSource(String id) {
        ScriptSource source = sources.remove(id);
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (source == null || server == null) return false;
        try {
            dropSource(server, source);
            writeLedger(server);
            return true;
        } catch (ReflectiveOperationException | IOException | RuntimeException e) {
            return false;
        }
    }

    // ---------------------------------------------------------------- protection and items

    /**
     * Gives an armor item protection against Nuclear Radiation. Every value runs from 0 (nothing) to 1 (everything). gas marks a helmet
     * that also stops airborne radiation.
     */
    public void armor(String itemId, double xray, double alpha, double beta, double neutron, boolean gas) {
        if (!enabled()) return;
        Item item = itemOf(itemId);
        if (item == null) return;
        armor.put(item, new ArmorEntry(xray, alpha, beta, neutron, gas));
        ServerEvents.requestDataReload();
    }

    /** Makes an item radioactive: Nuclear Radiation treats it as a source of this many Becquerel while it is carried. */
    public void bindItem(String itemId, String isotope, double bq) {
        if (!enabled() || bq <= 0.0D) return;
        Item item = itemOf(itemId);
        if (item == null) return;
        itemBindings.put(item, Map.entry(isotope, bq));
        ServerEvents.requestDataReload();
    }

    private static Item itemOf(String id) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElse(null);
    }

    // ---------------------------------------------------------------- lifecycle

    void onServerStarted(MinecraftServer server) throws IOException, ReflectiveOperationException {
        SourceLedger.purge(server, LEDGER, access(Settings.kjsIsotope));
        sources.clear();
        reapply(server);
    }

    void onServerStopping(MinecraftServer server) throws IOException, ReflectiveOperationException {
        removeAllSources(server);
    }

    /** Nuclear Radiation wipes its tables on every data reload, scripts that run later register again but the earlier ones are put back here. */
    void reapply(MinecraftServer server) throws ReflectiveOperationException {
        if (!armor.isEmpty()) {
            for (Map.Entry<Item, ArmorEntry> entry : armor.entrySet()) {
                ArmorEntry values = entry.getValue();
                nrArmor.register(entry.getKey(), values.xray(), values.alpha(), values.beta(), values.neutron(), values.gas());
            }
            nrArmor.rebuild();
        }
        if (itemBindings.isEmpty()) return;
        Map<String, Map<Item, Double>> byIsotope = new HashMap<>();
        itemBindings.forEach((item, binding) -> byIsotope.computeIfAbsent(binding.getKey(), key -> new HashMap<>()).put(item, binding.getValue()));
        for (Map.Entry<String, Map<Item, Double>> group : byIsotope.entrySet()) {
            Map<Item, Double> values = group.getValue();
            ContentCatalog.registerItemBindings(null, stack -> values.getOrDefault(stack.getItem(), 0.0D), 1.0D, group.getKey(), List.of());
        }
        Log.debug("[{}] script armor and item bindings applied", KubeJsBridge.ID);
    }

    /** KubeJS is about to run the server scripts again: everything the old run registered goes away. */
    public void resetForReload() {
        detonationHandlers.clear();
        foreignHandlers.clear();
        armor.clear();
        itemBindings.clear();
        handlerErrors = 0;
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || sources.isEmpty() || !KubeJsBridge.INSTANCE.isActive()) return;
        try {
            removeAllSources(server);
        } catch (IOException | ReflectiveOperationException | RuntimeException e) {
            NuclearRadiationCompatibility.LOGGER.warn("[{}] could not remove the script sources: {}", KubeJsBridge.ID, e.toString());
        }
    }

    // ---------------------------------------------------------------- internals

    private boolean enabled() {
        return Settings.kjsEnabled && KubeJsBridge.INSTANCE.isActive();
    }

    private NrAccess access(String isotope) {
        return accessByIsotope.computeIfAbsent(isotope, NrAccess::new);
    }

    private static ServerLevel levelOf(MinecraftServer server, ScriptSource source) {
        for (ServerLevel level : server.getAllLevels()) {
            if (level.dimension().location().toString().equals(source.dimension())) return level;
        }
        return null;
    }

    private void dropSource(MinecraftServer server, ScriptSource source) throws ReflectiveOperationException {
        ServerLevel level = levelOf(server, source);
        if (level != null) access(source.isotope()).removeSource(level, source.id());
    }

    private void removeAllSources(MinecraftServer server) throws IOException, ReflectiveOperationException {
        for (ScriptSource source : new ArrayList<>(sources.values())) dropSource(server, source);
        sources.clear();
        writeLedger(server);
    }

    private void writeLedger(MinecraftServer server) throws IOException {
        List<String> lines = new ArrayList<>();
        sources.values().forEach(source -> lines.add(source.dimension() + "|" + source.id()));
        SourceLedger.write(server, LEDGER, lines);
    }
}
