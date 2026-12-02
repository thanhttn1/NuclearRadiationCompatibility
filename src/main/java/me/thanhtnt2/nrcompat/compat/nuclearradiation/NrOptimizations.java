package me.thanhtnt2.nrcompat.compat.nuclearradiation;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import me.thanhtnt2.nrcompat.api.tag.NrcTags;
import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class NrOptimizations extends GuardedModule {
    public static final String ID = "nr_optimizations";
    public static final NrOptimizations INSTANCE = new NrOptimizations();
    private static final List<String> MIXINS = List.of("NrNearbyRadiusCapMixin", "NrMutationThrottleMixin", "NrEntityIgnoreMixin");
    private static final int NR_DEFAULT_INTERVAL_TICKS = 5;
    private static final double NR_DEFAULT_RADIUS = 64.0D;

    private final Map<EntityType<?>, Boolean> skippedTypes = new HashMap<>();
    private int skippedTypesEpoch = -1;
    private volatile int nrIntervalTicks = NR_DEFAULT_INTERVAL_TICKS;

    private NrOptimizations() {
        super(ID, new String[] {"nuclear_radiation"});
    }

    @Override
    protected boolean configEnabled() {
        return Settings.optEnabled;
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of("nuclear_radiation", List.of("1.0."));
    }

    // the module is useful as long as one of its mixins is in place
    @Override
    protected String mixinProblem() {
        for (String mixin : MIXINS) {
            if (MixinLedger.isApplied(mixin)) return "";
        }
        return "none of the optimization mixins could be applied, e.g. " + MixinLedger.skipReason(MIXINS.get(0));
    }

    @Override
    protected String activeNote() {
        List<String> missing = new ArrayList<>();
        for (String mixin : MIXINS) {
            if (!MixinLedger.isApplied(mixin)) missing.add(mixin);
        }
        return missing.isEmpty() ? "" : "partly active, not applied: " + String.join(", ", missing);
    }

    @Override
    protected void probe() {
        nrIntervalTicks = readNrInterval();
        if (Settings.optRadiusCap < NR_DEFAULT_RADIUS) {
            NuclearRadiationCompatibility.LOGGER.info("[{}] entity radius capped at {} blocks (Nuclear Radiation default {})", ID, Settings.optRadiusCap, NR_DEFAULT_RADIUS);
        }
    }

    // NR config can only be read once its spec is loaded, so a failure just keeps the documented default
    private static int readNrInterval() {
        try {
            Object value = Reflect.cls("igentuman.nr.config.RadiationConfig").getField("ENTITY_SIM_INTERVAL_TICKS").get(null);
            Method get = Reflect.method(value.getClass(), "get");
            return Math.max(1, ((Number) get.invoke(value)).intValue());
        } catch (ReflectiveOperationException | RuntimeException e) {
            return NR_DEFAULT_INTERVAL_TICKS;
        }
    }

    @Override
    public void onDataLoaded(MinecraftServer server) {
        skippedTypes.clear();
        nrIntervalTicks = readNrInterval();
    }

    public double cappedRadius(double radius) {
        return isActive() ? Math.min(radius, Settings.optRadiusCap) : radius;
    }

    // NR calls tryMutate once per sample, so the counter advances per sample and entity ids spread the load
    public boolean skipMutationCheck(ServerLevel level, LivingEntity entity) {
        int every = Settings.optMutationNth;
        if (every <= 1 || !isActive()) return false;
        long sample = Math.floorDiv(level.getGameTime(), (long) nrIntervalTicks);
        return (sample + entity.getId()) % every != 0L;
    }

    public boolean skipEntity(LivingEntity entity) {
        if (entity instanceof Player || !isActive()) return false;
        if (skippedTypesEpoch != Settings.epoch) {
            skippedTypes.clear();
            skippedTypesEpoch = Settings.epoch;
        }
        EntityType<?> type = entity.getType();
        Boolean cached = skippedTypes.get(type);
        if (cached == null) {
            cached = type.is(NrcTags.EntityTypes.NR_SKIPPED)
                    || Settings.optSkippedNamespaceSet.contains(BuiltInRegistries.ENTITY_TYPE.getKey(type).getNamespace());
            skippedTypes.put(type, cached);
        }
        return cached;
    }
}
