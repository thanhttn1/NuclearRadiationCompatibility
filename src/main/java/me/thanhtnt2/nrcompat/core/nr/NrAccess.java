package me.thanhtnt2.nrcompat.core.nr;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

import me.thanhtnt2.nrcompat.core.guard.ApiMismatchException;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.attachment.AttachmentType;

public final class NrAccess {
    /** One NR source seen near a position. */
    public record SourceView(UUID id, BlockPos pos, double bq) {}

    private static final double LN2 = Math.log(2.0D);

    private static final int FREE_SPOT_TRIES = 4;

    private final Method registryGet;
    private final Method register;
    private final Method atBlock;
    private final Method remove;
    private final Method queryRadius;
    private final Method refresh;
    private final Method srcId;
    private final Method srcPos;
    private final Method srcBq;
    private final Method builderCreate;
    private final Method builderTimestamp;
    private final Method builderIsotope;
    private final Method builderBuild;
    private final Constructor<?> leftOverConstructor;
    private final Method svPerHourAmbient;
    private final Supplier<?> entityDataType;
    private final String isotopeId;
    private final double halfLifeSeconds;

    public NrAccess(String isotopeId) {
        this.isotopeId = isotopeId;
        Class<?> registry = Reflect.cls("igentuman.nr.radiation.source.WorldSourceRegistry");
        Class<?> worldSource = Reflect.cls("igentuman.nr.api.DecayGraph$WorldRadSource");
        Class<?> abstractSource = Reflect.cls("igentuman.nr.api.AbstractWorldRadSource");
        Class<?> radSource = Reflect.cls("igentuman.nr.api.shielding.IRadiationSource");
        Class<?> profile = Reflect.cls("igentuman.nr.api.RadiationProfile");
        Class<?> builder = Reflect.cls("igentuman.nr.api.RadiationProfileBuilder");
        Class<?> leftOver = Reflect.cls("igentuman.nr.radiation.source.LeftOverRadSource");
        Class<?> attachments = Reflect.cls("igentuman.nr.radiation.storage.NRAttachments");
        Class<?> entityData = Reflect.cls("igentuman.nr.radiation.storage.EntityRadiationData");

        registryGet = Reflect.staticMethod(registry, "get", ServerLevel.class);
        register = Reflect.method(registry, "register", worldSource);
        atBlock = Reflect.method(registry, "atBlock", BlockPos.class);
        remove = Reflect.method(registry, "remove", UUID.class);
        queryRadius = Reflect.method(registry, "queryRadius", Vec3.class, double.class);
        refresh = Reflect.method(abstractSource, "refresh", profile);
        srcId = Reflect.method(radSource, "getId");
        srcPos = Reflect.method(radSource, "getPosition");
        srcBq = Reflect.method(radSource, "activityBq");
        builderCreate = Reflect.staticMethod(builder, "create");
        builderTimestamp = Reflect.method(builder, "timestamp", long.class);
        builderIsotope = Reflect.method(builder, "isotope", String.class, double.class);
        builderBuild = Reflect.method(builder, "build");
        svPerHourAmbient = Reflect.method(entityData, "svPerHourAmbient");
        try {
            leftOverConstructor = leftOver.getConstructor(Level.class, BlockPos.class, profile, long.class, boolean.class);
            Object holder = attachments.getField("ENTITY_RADIATION").get(null);
            if (!(holder instanceof Supplier<?> supplier)) throw new ApiMismatchException("NRAttachments.ENTITY_RADIATION is not a Supplier");
            entityDataType = supplier;
        } catch (ReflectiveOperationException e) {
            throw new ApiMismatchException("NR source constructor or entity attachment not found: " + e);
        }
        this.halfLifeSeconds = readHalfLifeSeconds(isotopeId);
    }

    private static double readHalfLifeSeconds(String isotopeId) {
        Method get = Reflect.staticMethod(Reflect.cls("igentuman.nr.api.isotope.IsotopeRegistry"), "get", String.class);
        Method halfLife = Reflect.method(Reflect.cls("igentuman.nr.api.isotope.Isotope"), "halfLifeTicks");
        try {
            Object isotope = get.invoke(null, isotopeId);
            if (isotope == null) throw new ApiMismatchException("isotope not registered in Nuclear Radiation: " + isotopeId);
            return Math.max(1.0D, ((Number) halfLife.invoke(isotope)).longValue() / 20.0D);
        } catch (ReflectiveOperationException e) {
            throw new ApiMismatchException("cannot read isotope " + isotopeId + ": " + e);
        }
    }

    public String isotopeId() {
        return isotopeId;
    }

    /** Atoms of the mirror isotope that give {@code bq} becquerel right now. */
    private double atomsFor(double bq) {
        return Math.min(1.0E30D, bq * halfLifeSeconds / LN2);
    }

    private Object profile(ServerLevel level, double bq) throws ReflectiveOperationException {
        Object builder = builderCreate.invoke(null);
        builderTimestamp.invoke(builder, level.getGameTime());
        builderIsotope.invoke(builder, isotopeId, atomsFor(bq));
        return builderBuild.invoke(builder);
    }

    /**
     * Creates a non-contaminating source and returns the object NR really keeps, or null when NR did not keep one.
     * NR merges two leftover sources on the same block into the older one and drops sources below its minimum activity, so a spot that is taken is skipped by moving up.
     */
    public Object addSource(ServerLevel level, BlockPos pos, double bq) throws ReflectiveOperationException {
        Object registry = registryGet.invoke(null, level);
        BlockPos free = pos;
        for (int step = 0; step < FREE_SPOT_TRIES && atBlock.invoke(registry, free) != null; step++) free = free.above();
        if (atBlock.invoke(registry, free) != null) return null;
        Object source = leftOverConstructor.newInstance(level, free, profile(level, bq), level.getGameTime(), Boolean.FALSE);
        register.invoke(registry, source);
        return atBlock.invoke(registry, free) == source ? source : null;
    }

    public void updateSource(ServerLevel level, Object source, double bq) throws ReflectiveOperationException {
        refresh.invoke(source, profile(level, bq));
    }

    public void removeSource(ServerLevel level, UUID id) throws ReflectiveOperationException {
        remove.invoke(registryGet.invoke(null, level), id);
    }

    public UUID idOf(Object source) throws ReflectiveOperationException {
        return (UUID) srcId.invoke(source);
    }

    public List<SourceView> sourcesNear(ServerLevel level, Vec3 center, double range) throws ReflectiveOperationException {
        List<SourceView> views = new ArrayList<>();
        Object list = queryRadius.invoke(registryGet.invoke(null, level), center, range);
        if (!(list instanceof List<?> sources)) return views;
        for (Object source : sources) {
            views.add(new SourceView((UUID) srcId.invoke(source), (BlockPos) srcPos.invoke(source), ((Number) srcBq.invoke(source)).doubleValue()));
        }
        return views;
    }

    /** Smoothed external dose rate in Sv/h that Nuclear Radiation currently computes for the entity, 0 when it has no data. */
    public double ambientSvPerHour(Entity entity) throws ReflectiveOperationException {
        Object data = entity.getData((AttachmentType<?>) entityDataType.get());
        return data == null ? 0.0D : ((Number) svPerHourAmbient.invoke(data)).doubleValue();
    }
}
