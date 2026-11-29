package me.thanhtnt2.nrcompat.compat.createnuclear;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import me.thanhtnt2.nrcompat.core.Log;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.NativeChecks;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import me.thanhtnt2.nrcompat.core.nr.ContentCatalog;
import me.thanhtnt2.nrcompat.core.nr.ContentCatalog.Rule;
import me.thanhtnt2.nrcompat.core.nr.NrAccess;
import me.thanhtnt2.nrcompat.core.nr.PlayerMirrors;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;

public final class CreateNuclearBridge extends GuardedModule {
    public static final String ID = "createnuclear_bridge";
    public static final CreateNuclearBridge INSTANCE = new CreateNuclearBridge();
    private static final String LEDGER = "createnuclear_ledger";

    private static final List<Rule> RULES = List.of(
            new Rule("uranium", "nr:u_238"), new Rule("plutonium", "nr:pu_239"), new Rule("thorium", "nr:th_232"),
            new Rule("radium", "hbm:ra_226"), new Rule("polonium", "nr:po_210"), new Rule("cobalt", "nr:co_60"));

    private Method itemValue;
    private Method biomeValue;
    private NrAccess nr;
    private PlayerMirrors mirrors;

    private CreateNuclearBridge() {
        super(ID, new String[] {"createnuclear", "nuclear_radiation"});
    }

    @Override
    protected boolean configEnabled() {
        return Settings.cnEnabled;
    }

    @Override
    protected boolean nativeCompat() {
        return NativeChecks.createNuclear();
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of("nuclear_radiation", List.of("1.0."), "createnuclear", List.of("2."));
    }

    @Override
    protected void probe() {
        Class<?> registry = Reflect.cls("net.nuclearteam.createnuclear.api.radiation.RadiationRegistry");
        itemValue = Reflect.staticMethod(registry, "get", ItemStack.class);
        biomeValue = Reflect.staticMethod(registry, "get", ResourceKey.class);
        nr = new NrAccess(Settings.cnIsotope);
        mirrors = new PlayerMirrors(LEDGER, nr);
    }

    @Override
    public void onServerStarted(MinecraftServer server) {
        if (!isActive()) return;
        guarded(() -> mirrors.purgeOrphans(server));
        onDataLoaded(server);
    }

    @Override
    public void onDataLoaded(MinecraftServer server) {
        if (!isActive() || !Settings.cnItemBindings) return;
        guarded(() -> ContentCatalog.registerItemBindings(null, this::valueOfItem, Settings.cnItemBqPerValue, Settings.cnIsotope, RULES));
    }

    private double valueOfItem(ItemStack stack) {
        try {
            return ((Number) itemValue.invoke(null, stack)).doubleValue();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return 0.0D;
        }
    }

    // Create Nuclear's own value of the biome the player stands in, 0 outside irradiated biomes
    public double biomeValueAt(ServerLevel level, ServerPlayer player) throws ReflectiveOperationException {
        ResourceKey<Biome> key = level.getBiome(player.blockPosition()).unwrapKey().orElse(null);
        if (key == null) return 0.0D;
        return ((Number) biomeValue.invoke(null, key)).doubleValue();
    }

    @Override
    public void onServerTick(MinecraftServer server) {
        if (mirrors == null) return;
        if (!isActive() || !Settings.cnBiomeMirror) {
            if (mirrors.size() > 0) guarded(() -> mirrors.clear(server));
            return;
        }
        if (server.getTickCount() % Settings.cnInterval != 0) return;
        guarded(() -> pass(server));
    }

    private void pass(MinecraftServer server) throws Exception {
        Log.verbose("[createnuclear] pass at tick {}", server.getTickCount());
        mirrors.beginPass();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator()) continue;
            ServerLevel level = player.serverLevel();
            double value = biomeValueAt(level, player);
            if (value > 0.0D) mirrors.apply(level, player, value * Settings.cnBiomeBqPerValue);
        }
        mirrors.endPass(server);
    }

    @Override
    public void onServerStopping(MinecraftServer server) {
        if (mirrors == null) return;
        guarded(() -> mirrors.clear(server));
    }

    public List<String> describeAround(ServerPlayer player) {
        if (!isActive() || nr == null) return List.of();
        try {
            double value = biomeValueAt(player.serverLevel(), player);
            List<String> lines = new ArrayList<>();
            lines.add("Create Nuclear biome value here: " + value + ", mirror source: " + (mirrors.bqOf(player.getUUID()) > 0.0D ? String.format("%.3e Bq", mirrors.bqOf(player.getUUID())) : "none"));
            lines.add(String.format("Nuclear Radiation measures %.2f Sv/h at your feet (smoothed). Change compat.create_nuclear.biomeBqPerValue to scale it.", nr.ambientSvPerHour(player)));
            return lines;
        } catch (ReflectiveOperationException e) {
            return List.of("error: " + e);
        }
    }
}
