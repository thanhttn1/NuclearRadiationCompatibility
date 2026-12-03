package me.thanhtnt2.nrcompat.compat.crowns;

import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import me.thanhtnt2.nrcompat.core.Log;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.NativeChecks;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import me.thanhtnt2.nrcompat.core.nr.NrAccess;
import me.thanhtnt2.nrcompat.core.nr.SourceLedger;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

public final class CrownsBridge extends GuardedModule {
    public static final String ID = "crowns_bridge";
    public static final CrownsBridge INSTANCE = new CrownsBridge();
    private static final String LEDGER = "crowns_ledger";
    private static final int SWEEP_FACTOR = 3;

    private record Key(ResourceKey<Level> dimension, long pos) {}

    private static final class Assembly {
        UUID id;
        Object source;
        double bq;
        long lastSeen;
    }

    private final Map<Key, Assembly> assemblies = new HashMap<>();
    private NrAccess nr;
    private Method activity;
    private boolean ledgerDirty;

    private CrownsBridge() {
        super(ID, new String[] {"crowns", "nuclear_radiation"});
    }

    @Override
    protected boolean configEnabled() {
        return Settings.crownsEnabled;
    }

    @Override
    protected boolean nativeCompat() {
        return NativeChecks.crowns();
    }

    @Override
    protected List<String> requiredMixins() {
        return List.of("CrownsAssemblyTickMixin");
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of("nuclear_radiation", List.of("1.0."), "crowns", List.of("2."));
    }

    @Override
    protected void probe() {
        nr = new NrAccess(Settings.crownsIsotope);
        activity = Reflect.method(Reflect.cls("com.rae.crowns.content.nuclear.IAmRadioactiveSource"), "getRadioactiveActivity");
    }

    // called from the assembly's own tick, so only loaded and ticking assemblies cost anything
    public void onAssemblyTick(BlockEntity assembly) {
        if (!isActive() || !(assembly.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = assembly.getBlockPos();
        long now = level.getGameTime();
        if ((now + pos.asLong()) % Settings.crownsInterval != 0) return;
        Log.verbose("[crowns] assembly update at {}", pos);
        guarded(() -> update(level, pos, assembly, now));
    }

    private void update(ServerLevel level, BlockPos pos, BlockEntity assembly, long now) throws ReflectiveOperationException {
        Key key = new Key(level.dimension(), pos.asLong());
        double bq = ((Number) activity.invoke(assembly)).doubleValue() * Settings.crownsBqPerActivity;
        Assembly known = assemblies.get(key);
        if (bq < Settings.crownsMinActivity * Settings.crownsBqPerActivity) {
            if (known != null) release(level, assemblies.remove(key));
            return;
        }
        if (known == null) {
            if (assemblies.size() >= Settings.crownsMaxSources) return;
            Object source = nr.addSource(level, pos, bq);
            if (source == null) return;
            known = new Assembly();
            known.source = source;
            known.id = nr.idOf(source);
            known.bq = bq;
            assemblies.put(key, known);
            ledgerDirty = true;
        } else if (Math.abs(bq - known.bq) > known.bq * 0.1D) {
            nr.updateSource(level, known.source, bq);
            known.bq = bq;
        }
        known.lastSeen = now;
    }

    private void release(ServerLevel level, Assembly assembly) throws ReflectiveOperationException {
        ledgerDirty = true;
        nr.removeSource(level, assembly.id);
    }

    @Override
    public void onServerTick(MinecraftServer server) {
        if (nr == null) return;
        if (!isActive()) {
            if (!assemblies.isEmpty()) guarded(() -> clear(server));
            return;
        }
        if (server.getTickCount() % (Settings.crownsInterval * SWEEP_FACTOR) == 0) guarded(() -> sweep(server));
    }

    // an assembly that stopped ticking was broken or its chunk unloaded
    private void sweep(MinecraftServer server) throws IOException, ReflectiveOperationException {
        long limit = (long) Settings.crownsInterval * SWEEP_FACTOR;
        for (Iterator<Map.Entry<Key, Assembly>> it = assemblies.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Key, Assembly> entry = it.next();
            ServerLevel level = server.getLevel(entry.getKey().dimension());
            if (level != null && level.getGameTime() - entry.getValue().lastSeen <= limit) continue;
            it.remove();
            if (level != null) release(level, entry.getValue());
        }
        if (ledgerDirty) writeLedger(server);
    }

    private void clear(MinecraftServer server) throws IOException, ReflectiveOperationException {
        for (Map.Entry<Key, Assembly> entry : new ArrayList<>(assemblies.entrySet())) {
            ServerLevel level = server.getLevel(entry.getKey().dimension());
            if (level != null) release(level, entry.getValue());
        }
        assemblies.clear();
        writeLedger(server);
    }

    private void writeLedger(MinecraftServer server) throws IOException {
        ledgerDirty = false;
        List<String> lines = new ArrayList<>();
        assemblies.forEach((key, assembly) -> lines.add(key.dimension().location() + "|" + assembly.id));
        SourceLedger.write(server, LEDGER, lines);
    }

    @Override
    public void onServerStarted(MinecraftServer server) {
        if (!isActive()) return;
        guarded(() -> SourceLedger.purge(server, LEDGER, nr));
    }

    @Override
    public void onServerStopping(MinecraftServer server) {
        if (nr == null) return;
        guarded(() -> clear(server));
    }

    public int assemblyCount() {
        return assemblies.size();
    }

    public double totalBq() {
        return assemblies.values().stream().mapToDouble(a -> a.bq).sum();
    }
}
