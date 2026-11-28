package me.thanhtnt2.nrcompat.compat.nuclearradiation;

import java.util.List;
import java.util.Map;

import me.thanhtnt2.nrcompat.api.tag.NrcTags;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class NrOptimizations extends GuardedModule {
    public static final String ID = "nr_optimizations";
    public static final NrOptimizations INSTANCE = new NrOptimizations();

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

    @Override
    protected void probe() {}

    public double cappedRadius(double radius) {
        return isActive() ? Math.min(radius, Settings.optRadiusCap) : radius;
    }

    // spread over entity ids so the skipped calls do not all land on the same tick
    public boolean skipMutationCheck(LivingEntity entity) {
        int every = Settings.optMutationNth;
        if (!isActive() || every <= 1 || entity.level().isClientSide) return false;
        return (entity.level().getGameTime() + entity.getId()) % every != 0;
    }

    public boolean skipEntity(LivingEntity entity) {
        if (!isActive() || entity instanceof Player) return false;
        if (entity.getType().is(NrcTags.EntityTypes.NR_SKIPPED)) return true;
        return Settings.optSkippedNamespaceSet.contains(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getNamespace());
    }
}
