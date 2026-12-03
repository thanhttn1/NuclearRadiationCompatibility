package me.thanhtnt2.nrcompat.core.nr;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import me.thanhtnt2.nrcompat.api.event.ForeignSourceBridgeEvent;
import me.thanhtnt2.nrcompat.core.Log;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;

public final class PlayerMirrors {
    private static final double MOVE_LIMIT_SQ = 9.0D;
    private static final double CHANGE_LIMIT = 0.1D;

    private static final class Mirror {
        ResourceKey<Level> dimension;
        UUID id;
        Object source;
        BlockPos pos;
        double bq;
        boolean seen;
    }

    private final String ledgerName;
    private final String sourceModId;
    private final NrAccess nr;
    private final Map<UUID, Mirror> mirrors = new LinkedHashMap<>();
    private final List<String> unsent = new ArrayList<>();
    private boolean ledgerDirty;

    public PlayerMirrors(String ledgerName, String sourceModId, NrAccess nr) {
        this.ledgerName = ledgerName;
        this.sourceModId = sourceModId;
        this.nr = nr;
    }

    public void beginPass() {
        mirrors.values().forEach(m -> m.seen = false);
    }

    // addons can change or veto the value, a vetoed player is simply not marked as seen and loses the source at the end of the pass
    public void apply(ServerLevel level, ServerPlayer player, double sourceValue, double bqPerUnit) throws ReflectiveOperationException {
        ForeignSourceBridgeEvent event = NeoForge.EVENT_BUS.post(new ForeignSourceBridgeEvent(sourceModId, level, player, sourceValue));
        if (event.isCanceled()) return;
        if (event.hasAbsoluteBq()) {
            place(level, player, event.getAbsoluteBq());
            return;
        }
        if (event.getAmount() <= 0.0D) return;
        place(level, player, event.getAmount() * bqPerUnit);
    }

    // a source follows the player after 3 blocks, strength changes under 10% are not worth an NR refresh
    private void place(ServerLevel level, ServerPlayer player, double bq) throws ReflectiveOperationException {
        Mirror mirror = mirrors.get(player.getUUID());
        BlockPos pos = player.blockPosition();
        if (mirror != null && (mirror.dimension != level.dimension() || mirror.pos.distSqr(pos) > MOVE_LIMIT_SQ)) {
            drop(level.getServer(), mirror);
            mirrors.remove(player.getUUID());
            mirror = null;
        }
        if (mirror == null) {
            Object source = nr.addSource(level, pos, bq);
            if (source == null) return;
            mirror = new Mirror();
            mirror.source = source;
            mirror.id = nr.idOf(source);
            mirror.dimension = level.dimension();
            mirror.pos = pos;
            mirror.bq = bq;
            mirrors.put(player.getUUID(), mirror);
            Log.debug("[{}] source added for {} at {} with {} Bq", ledgerName, player.getGameProfile().getName(), pos, bq);
            ledgerDirty = true;
        } else if (Math.abs(bq - mirror.bq) > mirror.bq * CHANGE_LIMIT) {
            nr.updateSource(level, mirror.source, bq);
            Log.debug("[{}] source of {} changed to {} Bq", ledgerName, player.getGameProfile().getName(), bq);
            mirror.bq = bq;
        }
        mirror.seen = true;
    }

    public void endPass(MinecraftServer server) throws IOException {
        for (Iterator<Mirror> it = mirrors.values().iterator(); it.hasNext();) {
            Mirror mirror = it.next();
            if (mirror.seen) continue;
            it.remove();
            drop(server, mirror);
        }
        if (ledgerDirty) writeLedger(server);
    }

    public void clear(MinecraftServer server) throws IOException {
        for (Mirror mirror : new ArrayList<>(mirrors.values())) drop(server, mirror);
        mirrors.clear();
        writeLedger(server);
    }

    public int purgeOrphans(MinecraftServer server) throws IOException, ReflectiveOperationException {
        return SourceLedger.purge(server, ledgerName, nr);
    }

    public int size() {
        return mirrors.size();
    }

    public double bqOf(UUID player) {
        Mirror mirror = mirrors.get(player);
        return mirror == null ? 0.0D : mirror.bq;
    }

    private void drop(MinecraftServer server, Mirror mirror) {
        ledgerDirty = true;
        ServerLevel level = server.getLevel(mirror.dimension);
        if (level == null) {
            unsent.add(ledgerLine(mirror));
            return;
        }
        try {
            nr.removeSource(level, mirror.id);
        } catch (ReflectiveOperationException e) {
            // kept in the ledger so the next start removes it
            unsent.add(ledgerLine(mirror));
        }
    }

    private static String ledgerLine(Mirror mirror) {
        return mirror.dimension.location() + "|" + mirror.id;
    }

    private void writeLedger(MinecraftServer server) throws IOException {
        ledgerDirty = false;
        List<String> lines = new ArrayList<>();
        mirrors.values().forEach(m -> lines.add(ledgerLine(m)));
        lines.addAll(unsent);
        SourceLedger.write(server, ledgerName, lines);
    }
}
