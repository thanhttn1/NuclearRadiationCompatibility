package me.thanhtnt2.nrcompat.compat.burnt;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import me.thanhtnt2.nrcompat.compat.potr.PotrFallout;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.ApiMismatchException;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;

public final class BurntBridge extends GuardedModule {
    public static final String ID = "burnt_bridge";
    public static final BurntBridge INSTANCE = new BurntBridge();
    private static final String VARIABLES = "net.pixelbank.burnt.network.BurntModVariables$MapVariables";
    private static final String HOOKS_MIXIN = "BurntFireHooksMixin";

    /** Horizontal wind direction and how strongly it drives drift, 1.0 meaning the PotR default shift. */
    public record Wind(Direction direction, double strength) {}

    private Method mapVariables;
    private Field angleField;
    private Field speedField;
    private ResourceKey<Level> cachedDimension;
    private long cachedTick = Long.MIN_VALUE;
    private Wind cachedWind;

    private BurntBridge() {
        super(ID, new String[] {"burnt", "adpother", "nuclear_radiation"}, PotrFallout.ID);
    }

    @Override
    protected boolean configEnabled() {
        return Settings.burntEnabled;
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of("burnt", List.of("1."));
    }

    @Override
    protected void probe() {
        Reflect.cls("net.pixelbank.burnt.util.BurntTags");
        Class<?> variables = Reflect.cls(VARIABLES);
        mapVariables = Reflect.staticMethod(variables, "get", LevelAccessor.class);
        try {
            angleField = variables.getField("windAngle");
            speedField = variables.getField("windSpeed");
        } catch (NoSuchFieldException e) {
            throw new ApiMismatchException("Burnt wind fields not found");
        }
    }

    @Override
    protected String activeNote() {
        boolean wantsHooks = Settings.burntSmolder || Settings.burntIgnite;
        return wantsHooks && !MixinLedger.isApplied(HOOKS_MIXIN) ? "fire hooks inactive: " + MixinLedger.skipReason(HOOKS_MIXIN) : "";
    }

    public double fireFactor() {
        return isActive() ? Settings.burntFireMult : 1.0D;
    }

    /** @return the Burnt wind, or null when PotR's own wind should be used */
    public Wind windFor(ServerLevel level) {
        if (!Settings.burntWind || !isActive()) return null;
        long now = level.getGameTime();
        if (now == cachedTick && level.dimension().equals(cachedDimension)) return cachedWind;
        cachedTick = now;
        cachedDimension = level.dimension();
        cachedWind = readWind(level);
        return cachedWind;
    }

    private Wind readWind(ServerLevel level) {
        try {
            Object variables = mapVariables.invoke(null, level);
            if (variables == null) return null;
            double speed = speedField.getDouble(variables);
            double radians = Math.toRadians(angleField.getDouble(variables));
            double strength = Math.min(Math.max(speed / Settings.burntWindReference, 0.0D), Settings.burntWindMax);
            // same axes as Burnt's own wind procedures: x is -sin(angle), z is cos(angle)
            double dx = -Math.sin(radians);
            double dz = Math.cos(radians);
            Direction direction = Math.abs(dx) > Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST) : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
            return new Wind(direction, strength);
        } catch (ReflectiveOperationException | RuntimeException e) {
            recordError(e);
            return null;
        }
    }

    /** @return true when fallout was actually lifted */
    public boolean onSmoulder(LevelAccessor level, BlockPos pos) {
        if (!Settings.burntSmolder || !isActive() || !(level instanceof ServerLevel server)) return false;
        return PotrFallout.INSTANCE.lift(server, pos, Settings.burntSmolderShare);
    }

    public boolean onIgnite(LevelAccessor level, BlockPos pos) {
        if (!Settings.burntIgnite || !isActive() || !(level instanceof ServerLevel server)) return false;
        return PotrFallout.INSTANCE.lift(server, pos, Settings.burntIgniteShare);
    }
}
