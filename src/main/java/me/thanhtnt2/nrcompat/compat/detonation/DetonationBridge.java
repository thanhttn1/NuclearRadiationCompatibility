package me.thanhtnt2.nrcompat.compat.detonation;

import java.io.IOException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.ToDoubleFunction;

import me.thanhtnt2.nrcompat.api.event.NuclearDetonationEvent;
import me.thanhtnt2.nrcompat.compat.potr.PotrFallout;
import me.thanhtnt2.nrcompat.core.Log;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.ApiMismatchException;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import me.thanhtnt2.nrcompat.core.nr.NrAccess;
import me.thanhtnt2.nrcompat.core.nr.SourceLedger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;

public final class DetonationBridge extends GuardedModule {
    public static final String ID = "detonation_bridge";
    public static final DetonationBridge INSTANCE = new DetonationBridge();
    private static final String LEDGER = "detonation_spots";
    private static final String AC_MODID = "alexscaves";
    private static final String AC_EXPLOSION_CLASS = "com.github.alexmodguy.alexscaves.server.entity.item.NuclearExplosionEntity";
    private static final String AC_EXPLOSION_TYPE = "nuclear_explosion";
    // Alex's Caves destroys 15 blocks per chunk of size, see NuclearExplosionEntity#tick
    private static final double AC_BLOCKS_PER_SIZE_CHUNK = 15.0D;
    // hot spots fade slowly, a pass every 5 seconds is plenty
    private static final int PASS_TICKS = 100;
    private static final double MIN_BQ = 1.0E6D;
    private static final double REFRESH_RATIO = 0.1D;
    private static final int INNER_SPOTS = 8;
    private static final int OUTER_SPOTS = 8;
    private static final double INNER_SHARE = 0.6D;
    private static final double FADE_TARGET = 0.01D; // strength left when the lifetime is over

    private static final class Spot {
        ResourceKey<Level> dimension;
        UUID id;
        Object source;
        BlockPos pos;
        double startBq;
        double shownBq;
        long startTick;
        long lifeTicks;
    }

    private final List<Spot> spots = new ArrayList<>();
    private final Map<EntityType<?>, ToDoubleFunction<Entity>> readers = new ConcurrentHashMap<>();
    private NrAccess nr;
    private long now;
    private boolean dirty;

    private DetonationBridge() {
        super(ID, new String[] {"nuclear_radiation"});
    }

    @Override
    protected boolean configEnabled() {
        return Settings.detEnabled;
    }

    @Override
    protected void probe() {
        nr = new NrAccess(Settings.detIsotope);
        if (ModList.get().isLoaded(AC_MODID)) registerAlexsCavesReader();
    }

    private void registerAlexsCavesReader() {
        try {
            Class<?> explosion = Reflect.cls(AC_EXPLOSION_CLASS);
            Method size = Reflect.method(explosion, "getSize");
            Method intentional = Reflect.method(explosion, "isIntentionalGameDesign");
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.fromNamespaceAndPath(AC_MODID, AC_EXPLOSION_TYPE))
                    .orElseThrow(() -> new ApiMismatchException("entity type alexscaves:" + AC_EXPLOSION_TYPE + " is not registered"));
            readers.put(type, entity -> alexsCavesRadius(entity, size, intentional));
        } catch (RuntimeException e) {
            Log.debug("[{}] Alex's Caves explosions use the default radius: {}", ID, e.toString());
        }
    }

    // the "intentional game design" explosion is a joke effect without radiation in Alex's Caves itself
    private static double alexsCavesRadius(Entity entity, Method size, Method intentional) {
        try {
            if ((Boolean) intentional.invoke(entity)) return 0.0D;
            return Math.ceil(((Number) size.invoke(entity)).doubleValue()) * AC_BLOCKS_PER_SIZE_CHUNK;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return Settings.detDefaultRadius;
        }
    }

    public void registerReader(EntityType<?> type, ToDoubleFunction<Entity> reader) {
        readers.put(type, reader);
    }

    /** Called for every tagged explosion entity that appears in a world. */
    public void onExplosionEntity(Entity entity, ServerLevel level) {
        if (!isActive()) return;
        ToDoubleFunction<Entity> reader = readers.get(entity.getType());
        double radius = reader == null ? Settings.detDefaultRadius : reader.applyAsDouble(entity);
        if (radius <= 0.0D) return;
        String source = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        detonate(level, entity.blockPosition(), radius, source);
    }

    /** @return true when fallout was created */
    public boolean detonate(ServerLevel level, BlockPos groundZero, double blastRadius, String sourceId) {
        if (!isActive()) return false;
        double radius = blastRadius > 0.0D ? blastRadius : Settings.detDefaultRadius;
        NuclearDetonationEvent event = NeoForge.EVENT_BUS.post(new NuclearDetonationEvent(sourceId, level, groundZero, radius));
        if (event.isCanceled() || event.getBlastRadius() <= 0.0D) return false;
        boolean[] created = {false};
        guarded(() -> created[0] = spread(level, groundZero, event));
        return created[0];
    }

    private boolean spread(ServerLevel level, BlockPos groundZero, NuclearDetonationEvent event) throws ReflectiveOperationException {
        double radius = event.getBlastRadius();
        double total = radius * radius * Settings.detBqPerSqBlock * event.getFalloutMultiplier();
        if (total < MIN_BQ) return false;
        BlockPos center = surface(level, groundZero);
        double core = total * Settings.detCoreShare;
        double air = total * Settings.detAirShare;
        double ring = total - core - air;
        if (PotrFallout.INSTANCE.isActive()) {
            PotrFallout.INSTANCE.emit(level, center.above((int) Math.min(radius, 64.0D)), air);
        } else {
            ring += air;
        }
        makeRoom(level.getServer(), 1 + INNER_SPOTS + OUTER_SPOTS);
        addSpot(level, center, core);
        spreadRing(level, center, radius, INNER_SPOTS, ring * INNER_SHARE / INNER_SPOTS);
        spreadRing(level, center, radius * Settings.detRingMult, OUTER_SPOTS, ring * (1.0D - INNER_SHARE) / OUTER_SPOTS);
        dirty = true;
        Log.debug("[{}] {} detonation at {} radius {}: {} Bq", ID, event.getSourceId(), center, radius, total);
        return true;
    }

    private void spreadRing(ServerLevel level, BlockPos center, double distance, int count, double bqEach) throws ReflectiveOperationException {
        for (int i = 0; i < count; i++) {
            double angle = (Math.PI * 2.0D * i) / count;
            BlockPos target = BlockPos.containing(center.getX() + Math.cos(angle) * distance, center.getY(), center.getZ() + Math.sin(angle) * distance);
            // never load a chunk just to drop a hot spot into it
            if (!level.hasChunkAt(target)) continue;
            addSpot(level, surface(level, target), bqEach);
        }
    }

    private void addSpot(ServerLevel level, BlockPos pos, double bq) throws ReflectiveOperationException {
        if (bq < MIN_BQ) return;
        Spot spot = new Spot();
        spot.dimension = level.dimension();
        spot.pos = pos;
        spot.startBq = bq;
        spot.shownBq = bq;
        spot.startTick = now;
        spot.lifeTicks = Settings.detLifetimeMinutes * 1200L;
        spot.source = nr.addSource(level, pos, bq);
        spot.id = nr.idOf(spot.source);
        spots.add(spot);
    }

    private static BlockPos surface(ServerLevel level, BlockPos pos) {
        return new BlockPos(pos.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ()), pos.getZ());
    }

    private void makeRoom(MinecraftServer server, int needed) throws ReflectiveOperationException {
        while (!spots.isEmpty() && spots.size() + needed > Settings.detMaxSpots) drop(server, spots.remove(0));
    }

    private void drop(MinecraftServer server, Spot spot) throws ReflectiveOperationException {
        dirty = true;
        ServerLevel level = server.getLevel(spot.dimension);
        if (level != null) nr.removeSource(level, spot.id);
    }

    @Override
    public void onServerTick(MinecraftServer server) {
        if (nr == null) return;
        now = server.overworld().getGameTime();
        if (!isActive()) {
            if (!spots.isEmpty()) guarded(() -> clear(server));
            return;
        }
        if (server.getTickCount() % PASS_TICKS != 0) return;
        guarded(() -> pass(server));
    }

    private void pass(MinecraftServer server) throws Exception {
        for (int i = spots.size() - 1; i >= 0; i--) {
            Spot spot = spots.get(i);
            long elapsed = now - spot.startTick;
            if (elapsed >= spot.lifeTicks) {
                spots.remove(i);
                drop(server, spot);
                continue;
            }
            refresh(server, spot, elapsed);
        }
        if (dirty) writeLedger(server);
    }

    // strength falls exponentially and reaches FADE_TARGET of the start value at the end of the lifetime
    private void refresh(MinecraftServer server, Spot spot, long elapsed) throws ReflectiveOperationException {
        double bq = spot.startBq * Math.pow(FADE_TARGET, (double) elapsed / spot.lifeTicks);
        if (Math.abs(bq - spot.shownBq) < spot.shownBq * REFRESH_RATIO) return;
        ServerLevel level = server.getLevel(spot.dimension);
        if (level == null) return;
        nr.updateSource(level, spot.source, bq);
        spot.shownBq = bq;
    }

    private void clear(MinecraftServer server) throws IOException, ReflectiveOperationException {
        for (Spot spot : new ArrayList<>(spots)) drop(server, spot);
        spots.clear();
        writeLedger(server);
    }

    private void writeLedger(MinecraftServer server) throws IOException {
        dirty = false;
        List<String> lines = new ArrayList<>();
        for (Spot s : spots) {
            lines.add(s.dimension.location() + "|" + s.id + "|" + s.pos.getX() + "|" + s.pos.getY() + "|" + s.pos.getZ() + "|" + s.startBq + "|" + s.startTick + "|" + s.lifeTicks);
        }
        SourceLedger.write(server, LEDGER, lines);
    }

    // Nuclear Radiation keeps its sources in the world save, so they are replaced by fresh ones that carry the faded strength
    @Override
    public void onServerStarted(MinecraftServer server) {
        if (!isActive()) return;
        guarded(() -> {
            spots.clear();
            now = server.overworld().getGameTime();
            SourceLedger.forEachLine(server, LEDGER, this::restore, 8);
            writeLedger(server);
        });
    }

    private void restore(ServerLevel level, String[] f) {
        try {
            UUID oldId = UUID.fromString(f[1]);
            nr.removeSource(level, oldId);
            Spot spot = new Spot();
            spot.dimension = level.dimension();
            spot.pos = new BlockPos(Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4]));
            spot.startBq = Double.parseDouble(f[5]);
            spot.startTick = Long.parseLong(f[6]);
            spot.lifeTicks = Long.parseLong(f[7]);
            long elapsed = now - spot.startTick;
            if (elapsed >= spot.lifeTicks) return;
            spot.shownBq = spot.startBq * Math.pow(FADE_TARGET, (double) elapsed / spot.lifeTicks);
            spot.source = nr.addSource(level, spot.pos, spot.shownBq);
            spot.id = nr.idOf(spot.source);
            spots.add(spot);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.debug("[{}] skipped a damaged hot spot line: {}", ID, e.toString());
        }
    }

    @Override
    public void onServerStopping(MinecraftServer server) {
        if (nr == null || !isActive()) return;
        guarded(() -> writeLedger(server));
    }

    public int spotCount() {
        return spots.size();
    }

    public List<String> describeAround(ServerPlayer player) {
        if (!isActive()) return List.of();
        Vec3 here = player.position();
        Spot nearest = null;
        double best = Double.MAX_VALUE;
        for (Spot spot : spots) {
            if (spot.dimension != player.level().dimension()) continue;
            double distance = spot.pos.getCenter().distanceToSqr(here);
            if (distance < best) {
                best = distance;
                nearest = spot;
            }
        }
        String text = "Detonation hot spots: " + spots.size();
        if (nearest != null) text += String.format(Locale.ROOT, ", nearest %.0f blocks away with %.3e Bq", Math.sqrt(best), nearest.shownBq);
        return List.of(text);
    }
}
