package me.thanhtnt2.nrcompat.compat.hbm;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import me.thanhtnt2.nrcompat.compat.ntmspace.NtmSpaceAmbient;
import me.thanhtnt2.nrcompat.core.Log;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.ApiMismatchException;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import me.thanhtnt2.nrcompat.core.guard.NativeChecks;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import me.thanhtnt2.nrcompat.core.nr.NrAccess;
import me.thanhtnt2.nrcompat.core.nr.SourceLedger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

public final class HbmRadiationTakeover extends GuardedModule {
    public static final String ID = "hbm_radiation_takeover";
    public static final HbmRadiationTakeover INSTANCE = new HbmRadiationTakeover();
    private static final String CELLS = "takeover_cells";
    private static final String LEDGER = "takeover_ledger";
    private static final int[][] DIRECTIONS = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
    private static final int SAVE_INTERVAL_TICKS = 6000;

    // one value per 16x16x16 section; the level is lazily decayed from the tick it was written
    private static final class Cell {
        double level;
        long tick;
        BlockPos center;
        Object source;
        UUID sourceId;
        double sourceBq;
    }

    private final Map<ResourceKey<Level>, Map<Long, Cell>> cells = new ConcurrentHashMap<>();
    private NrAccess nr;
    private HbmAccess hbm;
    private Method decayBlock;
    private Field worldRadEffects;
    private boolean ledgerDirty;
    private boolean overLimitWarned;
    private boolean needsRestore;
    private long lastSave;

    private HbmRadiationTakeover() {
        super(ID, new String[] {"hbm", "nuclear_radiation"});
    }

    @Override
    protected boolean configEnabled() {
        return Settings.hbmEnabled && "NR_ONLY".equals(Settings.hbmMode);
    }

    @Override
    protected boolean nativeCompat() {
        return NativeChecks.hbm();
    }

    @Override
    protected List<String> requiredMixins() {
        return List.of("HbmRadiationSystemMixin", "HbmRadImmuneMixin");
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of("nuclear_radiation", List.of("1.0."));
    }

    @Override
    protected void probe() {
        hbm = new HbmAccess();
        nr = new NrAccess(Settings.hbmIsotope);
        decayBlock = findDecayMethod();
        worldRadEffects = findWorldRadEffects();
    }

    private static Method findDecayMethod() {
        try {
            Method method = Reflect.cls("com.hbm.handler.radiation.RadiationWorldHandler").getDeclaredMethod("decayBlock", ServerLevel.class, BlockPos.class, BlockState.class);
            method.setAccessible(true);
            return method;
        } catch (ReflectiveOperationException | RuntimeException e) {
            NuclearRadiationCompatibility.LOGGER.warn("HBM block decay not reachable, radiation will not kill grass or leaves: {}", e.toString());
            return null;
        }
    }

    private static Field findWorldRadEffects() {
        try {
            return Reflect.cls("com.hbm.config.RadiationConfig").getField("worldRadEffects");
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    private static double decayed(Cell cell, long now) {
        long elapsed = now - cell.tick;
        if (elapsed <= 0) return cell.level;
        return cell.level * Math.pow(0.5D, elapsed / 20.0D / Math.max(1.0D, Settings.takeoverHalfLife));
    }

    private Cell cell(ServerLevel level, BlockPos pos, boolean create) {
        Map<Long, Cell> map = create ? cells.computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>()) : cells.get(level.dimension());
        if (map == null) return null;
        long key = SectionPos.asLong(pos.getX() >> 4, pos.getY() >> 4, pos.getZ() >> 4);
        return create ? map.computeIfAbsent(key, k -> newCell(level, k, 0.0D)) : map.get(key);
    }

    private static Cell newCell(ServerLevel level, long sectionKey, double value) {
        Cell cell = new Cell();
        cell.level = value;
        cell.tick = level.getGameTime();
        cell.center = new BlockPos(SectionPos.x(sectionKey) * 16 + 8, SectionPos.y(sectionKey) * 16 + 8, SectionPos.z(sectionKey) * 16 + 8);
        return cell;
    }

    public double get(ServerLevel level, BlockPos pos) {
        Cell cell = cell(level, pos, false);
        if (cell == null) return 0.0D;
        synchronized (cell) {
            return decayed(cell, level.getGameTime());
        }
    }

    public void set(ServerLevel level, BlockPos pos, double amount) {
        Cell cell = cell(level, pos, amount > 0.0D);
        if (cell == null) return;
        synchronized (cell) {
            cell.level = Math.max(0.0D, amount);
            cell.tick = level.getGameTime();
        }
    }

    // same rule as HBM: adding stops at max, taking away never goes below zero
    public void increment(ServerLevel level, BlockPos pos, double amount, double max) {
        if (amount == 0.0D) return;
        Cell cell = cell(level, pos, amount > 0.0D);
        if (cell == null) return;
        long now = level.getGameTime();
        synchronized (cell) {
            double current = decayed(cell, now);
            cell.level = amount > 0.0D ? (current >= max ? current : Math.min(current + amount, max)) : Math.max(0.0D, current + amount);
            cell.tick = now;
        }
    }

    @Override
    public void onServerTick(MinecraftServer server) {
        if (!isActive()) {
            if (!cells.isEmpty()) guarded(() -> suspend(server));
            return;
        }
        if (needsRestore) guarded(() -> restoreCells(server));
        int tick = server.getTickCount();
        if (tick % Settings.hbmInterval == 0) guarded(() -> pass(server));
        if (ledgerDirty && tick % 100 == 0) guarded(() -> writeLedger(server));
        if (tick - lastSave >= SAVE_INTERVAL_TICKS) guarded(() -> saveCells(server));
    }

    private void pass(MinecraftServer server) throws Exception {
        Log.verbose("[hbm takeover] pass at tick {}", server.getTickCount());
        for (Map.Entry<ResourceKey<Level>, Map<Long, Cell>> dimension : cells.entrySet()) {
            ServerLevel level = server.getLevel(dimension.getKey());
            if (level == null) continue;
            long now = level.getGameTime();
            Map<Long, Cell> map = dimension.getValue();
            if (Settings.takeoverSpread) spread(level, map, now);
            if (Settings.takeoverBlockDecay && decayBlock != null && blockEffectsEnabled()) decayBlocks(level, map, now);
            syncSources(level, map, now);
        }
    }

    private void syncSources(ServerLevel level, Map<Long, Cell> map, long now) throws ReflectiveOperationException {
        int sources = (int) map.values().stream().filter(c -> c.source != null).count();
        for (Iterator<Cell> it = map.values().iterator(); it.hasNext();) {
            Cell cell = it.next();
            synchronized (cell) {
                cell.level = decayed(cell, now);
                cell.tick = now;
                if (cell.level < Settings.takeoverMinRad) {
                    it.remove();
                    if (removeSource(level, cell)) sources--;
                    continue;
                }
                double bq = cell.level * Settings.hbmBqPerRad * NtmSpaceAmbient.scaleFor(level);
                if (cell.source != null) {
                    if (Math.abs(bq - cell.sourceBq) > cell.sourceBq * 0.1D) {
                        nr.updateSource(level, cell.source, bq);
                        cell.sourceBq = bq;
                    }
                } else if (sources < Settings.takeoverMaxSources) {
                    Object source = nr.addSource(level, cell.center, bq);
                    if (source == null) continue;
                    cell.source = source;
                    cell.sourceId = nr.idOf(source);
                    cell.sourceBq = bq;
                    sources++;
                    ledgerDirty = true;
                } else if (!overLimitWarned) {
                    overLimitWarned = true;
                    NuclearRadiationCompatibility.LOGGER.warn("More than {} radioactive sections in {}, the weakest are not sent to Nuclear Radiation (raise maxSourcesPerLevel)",
                            Settings.takeoverMaxSources, level.dimension().location());
                }
            }
        }
    }

    private boolean blockEffectsEnabled() {
        if (worldRadEffects == null) return true;
        try {
            return worldRadEffects.getBoolean(null);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return true;
        }
    }

    // flow = rate / 6 * level difference, only into loaded sections that are not solid rock at their centre
    private void spread(ServerLevel level, Map<Long, Cell> map, long now) {
        double rate = Math.min(0.6D, Settings.takeoverSpreadRate);
        List<Cell> active = new ArrayList<>();
        for (Cell cell : map.values()) {
            synchronized (cell) {
                if (decayed(cell, now) >= Settings.takeoverSpreadMinRad) active.add(cell);
            }
        }
        int room = Settings.takeoverMaxSections - map.size();
        for (Cell cell : active) {
            double current;
            synchronized (cell) {
                current = decayed(cell, now);
            }
            int sx = cell.center.getX() >> 4;
            int sy = cell.center.getY() >> 4;
            int sz = cell.center.getZ() >> 4;
            for (int[] d : DIRECTIONS) {
                BlockPos neighbour = openNeighbour(level, sx + d[0], sy + d[1], sz + d[2]);
                if (neighbour == null) continue;
                double other = get(level, neighbour);
                if (other >= current) continue;
                // a neighbour below the tracking threshold would become a new section, which the cap limits
                if (other < Settings.takeoverMinRad && room-- <= 0) continue;
                double flow = rate / 6.0D * (current - other);
                increment(level, neighbour, flow, Double.MAX_VALUE);
                increment(level, cell.center, -flow, Double.MAX_VALUE);
                current -= flow;
            }
        }
    }

    private static BlockPos openNeighbour(ServerLevel level, int sx, int sy, int sz) {
        if (sy < level.getMinSection() || sy >= level.getMaxSection()) return null;
        LevelChunk chunk = level.getChunkSource().getChunkNow(sx, sz);
        if (chunk == null) return null;
        BlockPos center = new BlockPos(sx * 16 + 8, sy * 16 + 8, sz * 16 + 8);
        BlockState state = chunk.getBlockState(center);
        return !state.isAir() && state.canOcclude() ? null : center;
    }

    private void decayBlocks(ServerLevel level, Map<Long, Cell> map, long now) {
        int budget = Settings.takeoverDecayBlocks;
        double minimum = Settings.takeoverDecayMinRad;
        RandomSource random = level.getRandom();
        for (Cell cell : map.values()) {
            if (budget <= 0) return;
            double value;
            synchronized (cell) {
                value = decayed(cell, now);
            }
            if (value < minimum) continue;
            budget -= decaySection(level, cell, random, Math.min(budget, 4 + (int) Math.min(12.0D, value / minimum)));
        }
    }

    private int decaySection(ServerLevel level, Cell cell, RandomSource random, int tries) {
        int chunkX = cell.center.getX() >> 4;
        int chunkZ = cell.center.getZ() >> 4;
        int baseY = (cell.center.getY() >> 4) << 4;
        LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
        if (chunk == null) return 0;
        int used = 0;
        for (int i = 0; i < tries; i++) {
            int localX = random.nextInt(16);
            int localZ = random.nextInt(16);
            int y = chunk.getHeight(Heightmap.Types.MOTION_BLOCKING, localX, localZ) - random.nextInt(2);
            if (y < baseY || y >= baseY + 16) continue;
            BlockPos pos = new BlockPos((chunkX << 4) + localX, y, (chunkZ << 4) + localZ);
            BlockState state = level.getBlockState(pos);
            used++;
            if (state.isAir()) continue;
            try {
                decayBlock.invoke(null, level, pos, state);
            } catch (ReflectiveOperationException e) {
                recordError(e);
                return used;
            }
        }
        return used;
    }

    private boolean removeSource(ServerLevel level, Cell cell) {
        if (cell.source == null) return false;
        try {
            nr.removeSource(level, cell.sourceId);
        } catch (ReflectiveOperationException e) {
            recordError(e);
        }
        cell.source = null;
        cell.sourceId = null;
        ledgerDirty = true;
        return true;
    }

    // levels go to disk first so a module that comes back later (or a restart) continues where it stopped
    private void suspend(MinecraftServer server) throws IOException {
        saveCells(server);
        clearAll(server, false);
        needsRestore = true;
    }

    private void restoreCells(MinecraftServer server) throws IOException {
        needsRestore = false;
        cells.clear();
        SourceLedger.forEachLine(server, CELLS, (level, f) -> {
            long key = Long.parseLong(f[1]);
            cells.computeIfAbsent(level.dimension(), k -> new ConcurrentHashMap<>()).put(key, newCell(level, key, Double.parseDouble(f[2])));
        }, 3);
        lastSave = server.getTickCount();
    }

    private void clearAll(MinecraftServer server, boolean keepLevels) throws IOException {
        for (Map.Entry<ResourceKey<Level>, Map<Long, Cell>> dimension : cells.entrySet()) {
            ServerLevel level = server.getLevel(dimension.getKey());
            for (Cell cell : dimension.getValue().values()) {
                synchronized (cell) {
                    if (level != null) removeSource(level, cell);
                    cell.source = null;
                    cell.sourceId = null;
                }
            }
        }
        if (!keepLevels) cells.clear();
        writeLedger(server);
    }

    private void saveCells(MinecraftServer server) throws IOException {
        lastSave = server.getTickCount();
        List<String> lines = new ArrayList<>();
        for (Map.Entry<ResourceKey<Level>, Map<Long, Cell>> dimension : cells.entrySet()) {
            ServerLevel level = server.getLevel(dimension.getKey());
            for (Map.Entry<Long, Cell> entry : dimension.getValue().entrySet()) {
                double value;
                synchronized (entry.getValue()) {
                    value = level == null ? entry.getValue().level : decayed(entry.getValue(), level.getGameTime());
                }
                if (value >= Settings.takeoverMinRad) lines.add(dimension.getKey().location() + "|" + entry.getKey() + "|" + value);
            }
        }
        SourceLedger.write(server, CELLS, lines);
    }

    private void writeLedger(MinecraftServer server) throws IOException {
        ledgerDirty = false;
        List<String> lines = new ArrayList<>();
        for (Map.Entry<ResourceKey<Level>, Map<Long, Cell>> dimension : cells.entrySet()) {
            for (Cell cell : dimension.getValue().values()) {
                if (cell.sourceId != null) lines.add(dimension.getKey().location() + "|" + cell.sourceId);
            }
        }
        SourceLedger.write(server, LEDGER, lines);
    }

    @Override
    public void onServerStarted(MinecraftServer server) {
        needsRestore = true;
        if (!isActive()) return;
        guarded(() -> {
            handshake(server);
            int purged = SourceLedger.purge(server, LEDGER, nr);
            if (purged > 0) NuclearRadiationCompatibility.LOGGER.info("Removed {} orphan radiation sources", purged);
            restoreCells(server);
        });
    }

    @Override
    public void onLevelSave(MinecraftServer server) {
        if (cells.isEmpty() || nr == null || !isActive()) return;
        guarded(() -> {
            writeLedger(server);
            saveCells(server);
        });
    }

    // one real HBM read must pass through our mixin, otherwise HBM changed and the takeover would silently do nothing
    private void handshake(MinecraftServer server) throws ReflectiveOperationException {
        ServerLevel level = server.overworld();
        long before = MixinLedger.hits("HbmRadiationSystemMixin");
        hbm.radAt(level, BlockPos.ZERO);
        if (MixinLedger.hits("HbmRadiationSystemMixin") <= before) throw new ApiMismatchException("HBM radiation read did not pass through the takeover mixin");
    }

    @Override
    public void onServerStopping(MinecraftServer server) {
        if (cells.isEmpty() || nr == null) return;
        guarded(() -> {
            saveCells(server);
            clearAll(server, false);
        });
    }

    public List<String> describeAround(net.minecraft.server.level.ServerPlayer player) {
        if (!isActive()) return List.of();
        try {
            ServerLevel level = player.serverLevel();
            double section = get(level, player.blockPosition());
            Cell cell = cell(level, player.blockPosition(), false);
            List<String> lines = new ArrayList<>();
            lines.add(String.format(java.util.Locale.ROOT, "Section radiation at you: %.2f RAD/s, NR source: %s", section,
                    cell == null || cell.source == null ? "none" : String.format(java.util.Locale.ROOT, "%.3e Bq", cell.sourceBq)));
            lines.add("HBM dose suppressed for you: true (Nuclear Radiation does the damage)");
            lines.addAll(me.thanhtnt2.nrcompat.core.nr.DoseCalibration.report("compat.hbm.bqPerHbmRad", section, Settings.hbmBqPerRad, nr.ambientSvPerHour(player)));
            return lines;
        } catch (ReflectiveOperationException e) {
            return List.of("error: " + e);
        }
    }

    public int sectionCount() {
        return cells.values().stream().mapToInt(Map::size).sum();
    }
}
