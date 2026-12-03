package me.thanhtnt2.nrcompat.compat.mekanism;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.ApiMismatchException;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import me.thanhtnt2.nrcompat.core.guard.NativeChecks;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import me.thanhtnt2.nrcompat.core.nr.NrAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class MekanismBridge extends GuardedModule {
    public static final String ID = "mekanism_bridge";
    public static final MekanismBridge INSTANCE = new MekanismBridge();

    private NrAccess nr;
    private Constructor<?> levelAndMaxConstructor;
    private Method levelAccessor;
    private Method maxAccessor;

    private MekanismBridge() {
        super(ID, new String[] {"mekanism", "nuclear_radiation"});
    }

    @Override
    protected boolean configEnabled() {
        return Settings.mekEnabled;
    }

    @Override
    protected boolean nativeCompat() {
        return NativeChecks.mekanism();
    }

    @Override
    protected List<String> requiredMixins() {
        return List.of("MekRadiationLevelMixin");
    }

    @Override
    protected String activeNote() {
        return MixinLedger.isApplied("MekRadiationEntityMixin") ? "" : "Mekanism damage not suppressed, MekRadiationEntityMixin missing";
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of("nuclear_radiation", List.of("1.0."), "mekanism", List.of("10.7."));
    }

    @Override
    protected void probe() {
        nr = new NrAccess(Settings.mekIsotope);
        Class<?> record = Reflect.cls("mekanism.common.lib.radiation.LevelAndMaxMagnitude");
        try {
            levelAndMaxConstructor = record.getConstructor(double.class, double.class);
        } catch (NoSuchMethodException e) {
            throw new ApiMismatchException("LevelAndMaxMagnitude(double, double) not found");
        }
        levelAccessor = Reflect.method(record, "level");
        maxAccessor = Reflect.method(record, "maxMagnitude");
    }

    // what Nuclear Radiation measures on the entity, in the unit Mekanism uses
    public double nrLevel(Entity entity) {
        if (!isActive() || !(entity instanceof LivingEntity) || !(entity.level() instanceof ServerLevel)) return 0.0D;
        try {
            return nr.ambientSvPerHour(entity) * Settings.mekSvScale;
        } catch (Throwable t) {
            recordError(t);
            return 0.0D;
        }
    }

    public Object raise(Object original, double nrLevel) {
        if (nrLevel <= 0.0D || original == null) return original;
        try {
            double level = ((Number) levelAccessor.invoke(original)).doubleValue();
            double max = ((Number) maxAccessor.invoke(original)).doubleValue();
            if (nrLevel <= level) return original;
            return levelAndMaxConstructor.newInstance(nrLevel, Math.max(max, nrLevel));
        } catch (ReflectiveOperationException e) {
            recordError(e);
            return original;
        }
    }

    public boolean blocksMekanismDamage() {
        return isActive() && "NR_ONLY".equals(Settings.mekMode);
    }
}
