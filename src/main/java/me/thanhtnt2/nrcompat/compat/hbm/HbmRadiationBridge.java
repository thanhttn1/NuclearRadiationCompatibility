package me.thanhtnt2.nrcompat.compat.hbm;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import me.thanhtnt2.nrcompat.api.event.ForeignSourceBridgeEvent;
import me.thanhtnt2.nrcompat.compat.ntmspace.NtmSpaceAmbient;
import me.thanhtnt2.nrcompat.core.Log;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.NativeChecks;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import me.thanhtnt2.nrcompat.core.nr.DoseCalibration;
import me.thanhtnt2.nrcompat.core.nr.NrAccess;
import me.thanhtnt2.nrcompat.core.nr.SourceLedger;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;

public final class HbmRadiationBridge extends GuardedModule {
    public static final String ID = "hbm_radiation_bridge";
    public static final HbmRadiationBridge INSTANCE = new HbmRadiationBridge();
    private static final String LEDGER = "bridge_ledger";

    private static final class Mirror {
        final ResourceKey<Level> dimension;
        final UUID id;
        final Object source;
        final BlockPos pos;
        double bq;
        boolean seen;

        Mirror(ResourceKey<Level> dimension, UUID id, Object source, BlockPos pos, double bq) {
            this.dimension = dimension;
            this.id = id;
            this.source = source;
            this.pos = pos;
            this.bq = bq;
        }
    }

    private static final class TopUp {
        double rad;
        boolean seen;

        TopUp(double rad) {
            this.rad = rad;
        }
    }

    private final Map<UUID, Mirror> mirrors = new LinkedHashMap<>();
    private final Map<UUID, TopUp> topUps = new LinkedHashMap<>();
    private HbmAccess hbm;
    private NrAccess nr;
    private boolean ledgerDirty;

    private HbmRadiationBridge() {
        super(ID, new String[] {"hbm", "nuclear_radiation"});
    }

    @Override
    protected boolean configEnabled() {
        return Settings.hbmEnabled && "MIRROR".equals(Settings.hbmMode);
    }

    @Override
    protected boolean nativeCompat() {
        return NativeChecks.hbm();
    }

    @Override
    protected List<String> requiredMixins() {
        return "BOTH".equals(Settings.hbmAuthority) ? List.of() : List.of("HbmRadImmuneMixin");
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of("nuclear_radiation", List.of("1.0."));
    }

    @Override
    protected void probe() {
        hbm = new HbmAccess();
        nr = new NrAccess(Settings.hbmIsotope);
    }

    public boolean coversPlayer(UUID id) {
        return mirrors.containsKey(id) || topUps.containsKey(id);
    }

    public int mirrorCount() {
        return mirrors.size();
    }

    public int topUpCount() {
        return topUps.size();
    }

    @Override
    public void onServerTick(MinecraftServer server) {
        if (!isActive()) {
            if (!mirrors.isEmpty() || !topUps.isEmpty()) guarded(() -> clearAll(server));
            return;
        }
        if (server.getTickCount() % Settings.hbmInterval != 0) return;
        guarded(() -> pass(server));
        if (ledgerDirty) guarded(() -> writeLedger(server));
    }

    private void pass(MinecraftServer server) throws Exception {
        Log.verbose("[hbm bridge] pass at tick {}", server.getTickCount());
        mirrors.values().forEach(m -> m.seen = false);
        topUps.values().forEach(t -> t.seen = false);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!player.isSpectator()) handlePlayer(server, player);
        }
        for (Iterator<Mirror> it = mirrors.values().iterator(); it.hasNext();) {
            Mirror mirror = it.next();
            if (mirror.seen) continue;
            it.remove();
            removeMirror(server, mirror);
        }
        topUps.values().removeIf(t -> !t.seen);
    }

    private void handlePlayer(MinecraftServer server, ServerPlayer player) throws Exception {
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        UUID uuid = player.getUUID();
        double chunkRad = hbm.radAt(level, pos);
        double effective = Math.max(chunkRad, hbm.ambientFloor(level, pos, player)) * NtmSpaceAmbient.scaleFor(level);
        double minimum = Settings.hbmMinRad;

        TopUp topUp = topUps.get(uuid);
        // chunk radiation well above what we injected means a real HBM event took over
        if (topUp != null && chunkRad > topUp.rad * 2.0D + minimum) {
            topUps.remove(uuid);
            topUp = null;
        }
        Mirror mirror = mirrors.get(uuid);
        boolean wantMirror = topUp == null && (effective >= minimum || (mirror != null && effective >= minimum * 0.8D));
        if (wantMirror) {
            mirrorPlayer(server, level, player, effective, mirror);
            return;
        }
        if (Settings.hbmNrToHbm) injectNrIntoHbm(level, player, pos, chunkRad, topUp);
    }

    private void mirrorPlayer(MinecraftServer server, ServerLevel level, ServerPlayer player, double hbmRad, Mirror mirror) throws Exception {
        ForeignSourceBridgeEvent event = NeoForge.EVENT_BUS.post(new ForeignSourceBridgeEvent("hbm", level, player, hbmRad));
        if (event.isCanceled()) return;
        double bq = event.hasAbsoluteBq() ? event.getAbsoluteBq() : event.getAmount() * Settings.hbmBqPerRad;
        BlockPos pos = player.blockPosition();
        UUID uuid = player.getUUID();
        if (mirror != null && (mirror.dimension != level.dimension() || mirror.pos.distSqr(pos) > 9.0D)) {
            removeMirror(server, mirror);
            mirrors.remove(uuid);
            mirror = null;
        }
        if (mirror == null) {
            Object source = nr.addSource(level, pos, bq);
            if (source == null) return;
            mirror = new Mirror(level.dimension(), nr.idOf(source), source, pos, bq);
            mirrors.put(uuid, mirror);
            ledgerDirty = true;
        } else if (Math.abs(bq - mirror.bq) > mirror.bq * 0.1D) {
            nr.updateSource(level, mirror.source, bq);
            mirror.bq = bq;
        }
        mirror.seen = true;
    }

    private void injectNrIntoHbm(ServerLevel level, ServerPlayer player, BlockPos pos, double chunkRad, TopUp topUp) throws Exception {
        double nrRad = nrAsHbmRad(level, player, pos);
        if (nrRad < Settings.hbmMinRad) return;
        double target = Math.min(nrRad, Settings.hbmNrToHbmCap);
        if (chunkRad < target) hbm.raise(level, pos, target - chunkRad, target);
        if (topUp == null) {
            topUp = new TopUp(target);
            topUps.put(player.getUUID(), topUp);
        }
        topUp.rad = target;
        topUp.seen = true;
    }

    // inverse square would blow up next to a source, the +1 keeps the value finite
    private double nrAsHbmRad(ServerLevel level, ServerPlayer player, BlockPos pos) throws ReflectiveOperationException {
        Set<UUID> ours = new HashSet<>();
        mirrors.values().forEach(m -> ours.add(m.id));
        double sum = 0.0D;
        for (NrAccess.SourceView source : nr.sourcesNear(level, player.position(), Settings.hbmNrRange)) {
            if (ours.contains(source.id())) continue;
            sum += source.bq() / (1.0D + source.pos().distSqr(pos));
        }
        return sum / Settings.hbmBqPerRad;
    }

    private void removeMirror(MinecraftServer server, Mirror mirror) {
        ledgerDirty = true;
        ServerLevel level = server.getLevel(mirror.dimension);
        if (level == null) return;
        try {
            nr.removeSource(level, mirror.id);
        } catch (ReflectiveOperationException e) {
            recordError(e);
        }
    }

    private void clearAll(MinecraftServer server) throws IOException {
        for (Mirror mirror : new ArrayList<>(mirrors.values())) removeMirror(server, mirror);
        mirrors.clear();
        topUps.clear();
        writeLedger(server);
    }

    private void writeLedger(MinecraftServer server) throws IOException {
        ledgerDirty = false;
        List<String> lines = new ArrayList<>();
        mirrors.values().forEach(m -> lines.add(m.dimension.location() + "|" + m.id));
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
        guarded(() -> clearAll(server));
    }

    public List<String> describeAround(ServerPlayer player) {
        if (!isActive()) return List.of();
        try {
            ServerLevel level = player.serverLevel();
            BlockPos pos = player.blockPosition();
            double chunk = hbm.radAt(level, pos);
            double ambient = hbm.ambientFloor(level, pos, player);
            double used = Math.max(chunk, ambient) * NtmSpaceAmbient.scaleFor(level);
            Mirror mirror = mirrors.get(player.getUUID());
            TopUp topUp = topUps.get(player.getUUID());
            List<String> lines = new ArrayList<>();
            lines.add(String.format(Locale.ROOT, "HBM RAD/s at you: chunk %.2f, ambient floor %.2f, used %.2f", chunk, ambient, used));
            lines.add("NR mirror: " + (mirror == null ? "none" : String.format(Locale.ROOT, "%.3e Bq", mirror.bq)));
            lines.add("HBM top-up from NR: " + (topUp == null ? "none" : String.format(Locale.ROOT, "%.2f RAD/s", topUp.rad)));
            lines.add("HBM dose suppressed for you: " + suppressesDose(player));
            if (mirror != null) lines.addAll(DoseCalibration.report("compat.hbm.bqPerHbmRad", used, Settings.hbmBqPerRad, nr.ambientSvPerHour(player)));
            return lines;
        } catch (ReflectiveOperationException e) {
            return List.of("error: " + e);
        }
    }

    public boolean suppressesDose(Entity entity) {
        if (!isActive() || !(entity instanceof ServerPlayer player)) return false;
        return switch (Settings.hbmAuthority) {
            case "BOTH" -> false;
            case "NR_ALL" -> true;
            default -> coversPlayer(player.getUUID());
        };
    }
}
