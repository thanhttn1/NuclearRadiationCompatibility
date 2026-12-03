package me.thanhtnt2.nrcompat.compat.potr;

import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

import me.thanhtnt2.nrcompat.compat.adchimneys.ChimneyBridge;
import me.thanhtnt2.nrcompat.compat.burnt.BurntBridge;
import me.thanhtnt2.nrcompat.core.Log;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.ApiMismatchException;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import me.thanhtnt2.nrcompat.core.nr.ArmorGuards;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import me.thanhtnt2.nrcompat.core.nr.NrAccess;
import me.thanhtnt2.nrcompat.core.nr.NrArmor;
import me.thanhtnt2.nrcompat.core.nr.SourceLedger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;

public final class PotrFallout extends GuardedModule {
    public static final String ID = "potr_fallout";
    public static final PotrFallout INSTANCE = new PotrFallout();
    private static final String LEDGER = "potr_ledger";
    private static final String STATE = "potr_state";
    private static final String MODID = "adpother";
    private static final String PACKAGE = "com.endertech.minecraft.mods.adpother.";
    private static final List<String> RESPIRATORS = List.of("iron_respirator", "gold_respirator", "diamond_respirator");
    private static final int SAVE_EVERY_PASSES = 12;
    private static final double SOURCE_STEP = 0.1D;

    private record Key(ResourceKey<Level> dimension, long chunk) {}

    private static final class Cell {
        double air;
        double ground;
        double airY;
        Object airSource;
        UUID airId;
        double airShown;
        int airShownY;
        Object groundSource;
        UUID groundId;
        double groundShown;
        long lastTick;
    }

    private final Map<Key, Cell> cells = new HashMap<>();
    private final Map<Item, Double> itemActivity = new HashMap<>();
    private final Map<Item, Object> respiratorUnits = new ConcurrentHashMap<>();
    private long now;
    private NrAccess nr;
    private NrArmor armor;
    private Method profileOf;
    private Method totalActivity;
    private Field pollutantsField;
    private Method getInstance;
    private Method findByName;
    private Method motionFacing;
    private Method chunkPollutionAt;
    private Method infoFor;
    private Field respiratorsField;
    private Method respiratorGet;
    private Method respiratorFunctional;
    private String windName = "";
    private Object windPollutant;
    private Object sulfurPollutant;
    private boolean ledgerDirty;
    private int passes;

    private PotrFallout() {
        super(ID, new String[] {MODID, "nuclear_radiation"});
    }

    @Override
    protected boolean configEnabled() {
        return Settings.potrEnabled;
    }

    @Override
    protected List<String> requiredMixins() {
        return List.of("FalloutFurnaceMixin", "FalloutCampfireMixin", "FalloutFireMixin");
    }

    @Override
    protected String activeNote() {
        boolean wanted = Settings.potrRespirators && Settings.potrRespiratorFilter;
        return wanted && !MixinLedger.isApplied("ArmorGuardMixin") ? "respirator filter check inactive: " + MixinLedger.skipReason("ArmorGuardMixin") : "";
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of("nuclear_radiation", List.of("1.0."), MODID, List.of("9."));
    }

    @Override
    protected void probe() {
        Class<?> mod = Reflect.cls(PACKAGE + "AdPother");
        getInstance = Reflect.staticMethod(mod, "getInstance");
        try {
            pollutantsField = mod.getField("pollutants");
            respiratorsField = mod.getField("respirators");
        } catch (NoSuchFieldException e) {
            throw new ApiMismatchException("AdPother#pollutants or #respirators not found");
        }
        findByName = Reflect.method(pollutantsField.getType(), "findByName", String.class);
        respiratorGet = Reflect.method(respiratorsField.getType(), "get", ItemStack.class);
        respiratorFunctional = Reflect.method(Reflect.cls(PACKAGE + "init.Respirators$Respirator"), "isFunctional", ItemStack.class, LivingEntity.class);
        Class<?> pollutant = Reflect.cls(PACKAGE + "blocks.Pollutant");
        motionFacing = Reflect.method(pollutant, "getMotionFacing", LevelAccessor.class, BlockPos.class);
        chunkPollutionAt = Reflect.staticMethod(Reflect.cls(PACKAGE + "pollution.WorldData"), "getChunkPollution", Level.class, BlockPos.class);
        infoFor = Reflect.method(Reflect.cls(PACKAGE + "pollution.AbstractPollution"), "getInfoFor", pollutant);
        profileOf = Reflect.staticMethod(Reflect.cls("igentuman.nr.api.binding.RadiationBindings"), "of", ItemStack.class);
        totalActivity = Reflect.method(Reflect.cls("igentuman.nr.api.RadiationProfile"), "totalActivityBq");
        armor = new NrArmor();
        nr = new NrAccess(Settings.potrIsotope);
    }

    /** @return true when dust was released, so the mixin ledger only counts real work */
    public boolean onFurnace(Level level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity furnace) {
        if (!Settings.potrFurnaceSmoke || !isActive() || !(level instanceof ServerLevel server)) return false;
        if (!isLit(state) || (level.getGameTime() + pos.asLong()) % 20L != 0L) return false;
        double bq = activityOf(furnace.getItem(0));
        if (bq <= 0.0D) return false;
        emit(server, pos, bq * Settings.potrFurnaceShare);
        return true;
    }

    public boolean onCampfire(Level level, BlockPos pos, BlockState state, CampfireBlockEntity campfire) {
        if (!Settings.potrCampfireSmoke || !isActive() || !(level instanceof ServerLevel server)) return false;
        if (!isLit(state) || (level.getGameTime() + pos.asLong()) % 20L != 0L) return false;
        double bq = 0.0D;
        for (ItemStack stack : campfire.getItems()) bq += activityOf(stack);
        if (bq <= 0.0D) return false;
        emit(server, pos, bq * Settings.potrCampfireShare);
        return true;
    }

    // random ticks only reach loaded fires, a chunk lookup is all it costs
    public void onFire(ServerLevel level, BlockPos pos) {
        if (!Settings.potrFire || !isActive()) return;
        lift(level, pos, Settings.potrFireFraction * BurntBridge.INSTANCE.fireFactor());
    }

    /** Moves a share of the chunk's ground fallout back into the air. @return true when something was lifted */
    public boolean lift(ServerLevel level, BlockPos pos, double fraction) {
        if (!isActive() || fraction <= 0.0D) return false;
        Cell cell = cells.get(new Key(level.dimension(), ChunkPos.asLong(pos)));
        if (cell == null || cell.ground <= 0.0D) return false;
        double lifted = cell.ground * Math.min(1.0D, fraction);
        cell.ground -= lifted;
        addAir(cell, lifted, pos.getY());
        Log.verbose("[{}] fire lifted {} Bq at {}", ID, lifted, pos);
        return true;
    }

    private static boolean isLit(BlockState state) {
        return state.hasProperty(BlockStateProperties.LIT) && state.getValue(BlockStateProperties.LIT);
    }

    private double activityOf(ItemStack stack) {
        if (stack.isEmpty()) return 0.0D;
        Double single = itemActivity.get(stack.getItem());
        if (single == null) {
            single = readActivity(new ItemStack(stack.getItem()));
            itemActivity.put(stack.getItem(), single);
        }
        return single * stack.getCount();
    }

    private double readActivity(ItemStack single) {
        try {
            return ((Number) totalActivity.invoke(profileOf.invoke(null, single))).doubleValue();
        } catch (ReflectiveOperationException | RuntimeException e) {
            recordError(e);
            return 0.0D;
        }
    }

    public void emit(ServerLevel level, BlockPos origin, double bq) {
        if (!isActive() || bq <= 0.0D) return;
        BlockPos release = ChimneyBridge.INSTANCE.releasePoint(level, origin);
        Cell cell = cellAt(level, release);
        if (cell == null) return;
        addAir(cell, bq, release.getY());
        Log.verbose("[{}] {} Bq released at {}", ID, bq, release);
    }

    public void scrub(ServerLevel level, BlockPos from, double fraction, BlockPos moveTo) {
        if (!isActive()) return;
        Cell cell = cells.get(new Key(level.dimension(), ChunkPos.asLong(from)));
        if (cell == null || cell.air <= 0.0D) return;
        double removed = cell.air * Math.min(1.0D, fraction);
        double height = cell.airY;
        cell.air -= removed;
        if (moveTo == null) return;
        Cell target = cellAt(level, moveTo);
        if (target != null) addAir(target, removed, moveTo.getY());
        Log.verbose("[{}] pump moved {} Bq from {} to {} (was at y {})", ID, removed, from, moveTo, height);
    }

    private Cell cellAt(ServerLevel level, BlockPos pos) {
        Key key = new Key(level.dimension(), ChunkPos.asLong(pos));
        Cell cell = cells.get(key);
        if (cell != null) return cell;
        if (cells.size() >= Settings.potrMaxCells) return null;
        cell = new Cell();
        cell.lastTick = now;
        cells.put(key, cell);
        return cell;
    }

    private static void addAir(Cell cell, double bq, double y) {
        double total = cell.air + bq;
        cell.airY = total <= 0.0D ? y : (cell.airY * cell.air + y * bq) / total;
        cell.air = total;
    }

    @Override
    public void onServerTick(MinecraftServer server) {
        if (nr == null) return;
        now = server.overworld().getGameTime();
        if (!isActive()) {
            if (!cells.isEmpty()) guarded(() -> clear(server));
            return;
        }
        if (server.getTickCount() % Settings.potrPassTicks != 0) return;
        guarded(() -> pass(server));
    }

    private void pass(MinecraftServer server) throws Exception {
        Log.verbose("[{}] pass over {} chunks", ID, cells.size());
        Map<Key, double[]> drift = new HashMap<>();
        for (Map.Entry<Key, Cell> entry : new ArrayList<>(cells.entrySet())) {
            Cell cell = entry.getValue();
            decay(cell);
            ServerLevel level = server.getLevel(entry.getKey().dimension());
            ChunkPos chunk = new ChunkPos(entry.getKey().chunk());
            // unloaded chunks only decay, probing their surface would force them to load
            if (level == null || !level.hasChunk(chunk.x, chunk.z)) continue;
            BlockPos surface = surface(level, chunk);
            if (Settings.potrRain) rain(level, surface, cell);
            if (Settings.potrWind) wind(level, surface, entry.getKey(), chunk, cell, drift);
        }
        applyDrift(drift);
        refreshSources(server);
        if (++passes % SAVE_EVERY_PASSES == 0) saveState(server);
        if (ledgerDirty) writeLedger(server);
    }

    // decay follows elapsed game time, so a chunk that was unloaded for hours still cools down
    private void decay(Cell cell) {
        long elapsed = now - cell.lastTick;
        cell.lastTick = now;
        if (elapsed <= 0L) return;
        double seconds = elapsed / 20.0D;
        cell.air *= Math.pow(0.5D, seconds / Settings.potrAirHalfLife);
        cell.ground *= Math.pow(0.5D, seconds / Settings.potrGroundHalfLife);
    }

    private static BlockPos surface(ServerLevel level, ChunkPos chunk) {
        int x = chunk.getMiddleBlockX();
        int z = chunk.getMiddleBlockZ();
        return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z), z);
    }

    private void rain(ServerLevel level, BlockPos surface, Cell cell) throws ReflectiveOperationException {
        if (cell.air <= 0.0D || !level.isRainingAt(surface)) return;
        double share = Settings.potrRainout * (isAcidRain(level, surface) ? Settings.potrAcidMult : 1.0D);
        double deposited = cell.air * Math.min(1.0D, share);
        cell.air -= deposited;
        cell.ground += deposited;
        Log.verbose("[{}] rain deposited {} Bq at {}", ID, deposited, surface);
    }

    private boolean isAcidRain(ServerLevel level, BlockPos pos) throws ReflectiveOperationException {
        Object sulfur = sulfur();
        if (sulfur == null) return false;
        Object pollution = chunkPollutionAt.invoke(null, level, pos);
        return pollution != null && ((Optional<?>) infoFor.invoke(pollution, sulfur)).isPresent();
    }

    private void wind(ServerLevel level, BlockPos surface, Key key, ChunkPos chunk, Cell cell, Map<Key, double[]> drift) throws ReflectiveOperationException {
        if (cell.air < Settings.potrMinBq) return;
        BurntBridge.Wind wind = windAt(level, surface);
        if (wind == null) return;
        Direction direction = wind.direction();
        double moved = cell.air * Math.min(1.0D, Settings.potrWindShift * wind.strength());
        cell.air -= moved;
        Key next = new Key(key.dimension(), ChunkPos.asLong(chunk.x + direction.getStepX(), chunk.z + direction.getStepZ()));
        double[] slot = drift.computeIfAbsent(next, k -> new double[2]);
        slot[1] = slot[0] + moved <= 0.0D ? cell.airY : (slot[1] * slot[0] + cell.airY * moved) / (slot[0] + moved);
        slot[0] += moved;
    }

    private void applyDrift(Map<Key, double[]> drift) {
        drift.forEach((key, slot) -> {
            Cell cell = cells.get(key);
            if (cell == null) {
                if (cells.size() >= Settings.potrMaxCells) return;
                cell = new Cell();
                cell.lastTick = now;
                cells.put(key, cell);
            }
            addAir(cell, slot[0], slot[1]);
        });
    }

    private BurntBridge.Wind windAt(ServerLevel level, BlockPos pos) throws ReflectiveOperationException {
        BurntBridge.Wind burnt = BurntBridge.INSTANCE.windFor(level);
        if (burnt != null) return burnt.strength() <= 0.0D ? null : burnt;
        Object wind = wind();
        if (wind == null) return null;
        Optional<?> facing = (Optional<?>) motionFacing.invoke(wind, level, pos);
        if (facing.isEmpty()) return null;
        Direction direction = (Direction) facing.get();
        return direction.getAxis().isHorizontal() ? new BurntBridge.Wind(direction, 1.0D) : null;
    }

    // PotR builds its pollutants after our probe, so they are looked up on first use
    private Object wind() throws ReflectiveOperationException {
        if (!windName.equals(Settings.potrWindPollutant)) {
            windName = Settings.potrWindPollutant;
            windPollutant = null;
        }
        if (windPollutant == null) windPollutant = pollutant(windName);
        return windPollutant;
    }

    private Object sulfur() throws ReflectiveOperationException {
        if (sulfurPollutant == null) sulfurPollutant = pollutant("sulfur");
        return sulfurPollutant;
    }

    private Object pollutant(String name) throws ReflectiveOperationException {
        Object mod = getInstance.invoke(null);
        if (mod == null) return null;
        return ((Optional<?>) findByName.invoke(pollutantsField.get(mod), name)).orElse(null);
    }

    private void refreshSources(MinecraftServer server) throws ReflectiveOperationException {
        for (Map.Entry<Key, Cell> entry : new ArrayList<>(cells.entrySet())) {
            ServerLevel level = server.getLevel(entry.getKey().dimension());
            if (level == null) continue;
            Cell cell = entry.getValue();
            ChunkPos chunk = new ChunkPos(entry.getKey().chunk());
            if (cell.air < Settings.potrMinBq && cell.ground < Settings.potrMinBq) {
                dropSources(level, cell);
                cells.remove(entry.getKey());
                continue;
            }
            if (!level.hasChunk(chunk.x, chunk.z)) continue;
            int airY = (int) cell.airY + Settings.potrAirAltitude;
            updateAir(level, chunk, cell, airY);
            updateGround(level, chunk, cell);
        }
    }

    private void updateAir(ServerLevel level, ChunkPos chunk, Cell cell, int airY) throws ReflectiveOperationException {
        boolean wanted = cell.air >= Settings.potrMinBq;
        if (cell.airSource != null && (!wanted || Math.abs(airY - cell.airShownY) > 4)) {
            nr.removeSource(level, cell.airId);
            cell.airSource = null;
            ledgerDirty = true;
        }
        if (!wanted) return;
        if (cell.airSource == null) {
            Object source = nr.addSource(level, new BlockPos(chunk.getMiddleBlockX(), airY, chunk.getMiddleBlockZ()), cell.air);
            if (source == null) return;
            cell.airSource = source;
            cell.airId = nr.idOf(source);
            cell.airShown = cell.air;
            cell.airShownY = airY;
            ledgerDirty = true;
        } else if (changed(cell.air, cell.airShown)) {
            nr.updateSource(level, cell.airSource, cell.air);
            cell.airShown = cell.air;
        }
    }

    private void updateGround(ServerLevel level, ChunkPos chunk, Cell cell) throws ReflectiveOperationException {
        if (cell.ground < Settings.potrMinBq) {
            if (cell.groundSource == null) return;
            nr.removeSource(level, cell.groundId);
            cell.groundSource = null;
            ledgerDirty = true;
            return;
        }
        if (cell.groundSource == null) {
            Object source = nr.addSource(level, surface(level, chunk).above(), cell.ground);
            if (source == null) return;
            cell.groundSource = source;
            cell.groundId = nr.idOf(source);
            cell.groundShown = cell.ground;
            ledgerDirty = true;
        } else if (changed(cell.ground, cell.groundShown)) {
            nr.updateSource(level, cell.groundSource, cell.ground);
            cell.groundShown = cell.ground;
        }
    }

    private static boolean changed(double now, double shown) {
        return Math.abs(now - shown) > shown * SOURCE_STEP;
    }

    private void dropSources(ServerLevel level, Cell cell) throws ReflectiveOperationException {
        if (cell.airSource != null) nr.removeSource(level, cell.airId);
        if (cell.groundSource != null) nr.removeSource(level, cell.groundId);
        cell.airSource = null;
        cell.groundSource = null;
        ledgerDirty = true;
    }

    private void clear(MinecraftServer server) throws IOException, ReflectiveOperationException {
        for (Map.Entry<Key, Cell> entry : new ArrayList<>(cells.entrySet())) {
            ServerLevel level = server.getLevel(entry.getKey().dimension());
            if (level != null) dropSources(level, entry.getValue());
        }
        cells.clear();
        writeLedger(server);
        SourceLedger.write(server, STATE, List.of());
    }

    private void writeLedger(MinecraftServer server) throws IOException {
        ledgerDirty = false;
        List<String> lines = new ArrayList<>();
        cells.forEach((key, cell) -> {
            if (cell.airSource != null) lines.add(key.dimension().location() + "|" + cell.airId);
            if (cell.groundSource != null) lines.add(key.dimension().location() + "|" + cell.groundId);
        });
        SourceLedger.write(server, LEDGER, lines);
    }

    private void saveState(MinecraftServer server) throws IOException {
        List<String> lines = new ArrayList<>();
        cells.forEach((key, cell) -> lines.add(key.dimension().location() + "|" + key.chunk() + "|" + cell.air + "|" + cell.ground + "|" + cell.airY + "|" + cell.lastTick));
        SourceLedger.write(server, STATE, lines);
    }

    @Override
    public void onServerStarted(MinecraftServer server) {
        if (!isActive()) return;
        guarded(() -> {
            SourceLedger.purge(server, LEDGER, nr);
            cells.clear();
            now = server.overworld().getGameTime();
            SourceLedger.forEachLine(server, STATE, (level, fields) -> restore(level, fields), 5);
        });
        onDataLoaded(server);
    }

    private void restore(ServerLevel level, String[] fields) {
        try {
            Cell cell = new Cell();
            cell.air = Double.parseDouble(fields[2]);
            cell.ground = Double.parseDouble(fields[3]);
            cell.airY = Double.parseDouble(fields[4]);
            cell.lastTick = fields.length > 5 ? Long.parseLong(fields[5]) : now;
            cells.put(new Key(level.dimension(), Long.parseLong(fields[1])), cell);
        } catch (NumberFormatException e) {
            Log.debug("[{}] skipped a damaged state line", ID);
        }
    }

    // Nuclear Radiation wipes its armor table on every data reload, and item activity may have changed
    @Override
    public void onDataLoaded(MinecraftServer server) {
        itemActivity.clear();
        ArmorGuards.clear(ID);
        if (!isActive() || !Settings.potrRespirators) return;
        guarded(this::registerRespirators);
    }

    private void registerRespirators() throws ReflectiveOperationException {
        double particles = Settings.potrRespiratorParticles;
        Map<Item, Predicate<ItemStack>> guarded = new HashMap<>();
        for (String name : RESPIRATORS) {
            Item item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(MODID, name)).orElse(null);
            if (item == null) continue;
            armor.register(item, 0.0D, particles, particles, 0.0D, true);
            if (Settings.potrRespiratorFilter) guarded.put(item, stack -> !respiratorSpent(stack));
        }
        armor.rebuild();
        respiratorUnits.clear();
        ArmorGuards.set(ID, guarded);
        Log.debug("[{}] respirator protection registered, {} against particles", ID, particles);
    }

    // true when PotR counts the respirator as not working, so NR must treat it as no protection
    private boolean respiratorSpent(ItemStack stack) {
        if (!Settings.potrRespiratorFilter || !isActive()) return false;
        try {
            Object unit = respiratorUnit(stack);
            if (unit == null) return false;
            // the entity argument is unused by AdPother, only the stack decides
            return !((Boolean) respiratorFunctional.invoke(unit, stack, null));
        } catch (ReflectiveOperationException | RuntimeException e) {
            recordError(e);
            return false;
        }
    }

    private Object respiratorUnit(ItemStack stack) throws ReflectiveOperationException {
        Object cached = respiratorUnits.get(stack.getItem());
        if (cached != null) return cached;
        Object mod = getInstance.invoke(null);
        if (mod == null) return null;
        Optional<?> unit = (Optional<?>) respiratorGet.invoke(respiratorsField.get(mod), stack);
        if (unit.isEmpty()) return null;
        respiratorUnits.put(stack.getItem(), unit.get());
        return unit.get();
    }

    @Override
    public void onServerStopping(MinecraftServer server) {
        if (nr == null) return;
        guarded(() -> {
            if (isActive()) saveState(server);
            for (Map.Entry<Key, Cell> entry : cells.entrySet()) {
                ServerLevel level = server.getLevel(entry.getKey().dimension());
                if (level != null) dropSources(level, entry.getValue());
            }
            writeLedger(server);
        });
    }

    public List<String> describeAround(ServerPlayer player) {
        if (!isActive()) return List.of();
        Cell cell = cells.get(new Key(player.serverLevel().dimension(), ChunkPos.asLong(player.blockPosition())));
        String line = cell == null ? "no airborne or ground fallout in this chunk"
                : String.format("this chunk: air %.3e Bq at y %d, ground %.3e Bq", cell.air, (int) cell.airY + Settings.potrAirAltitude, cell.ground);
        return List.of("PotR fallout: " + line + ", " + cells.size() + " chunks tracked");
    }
}
