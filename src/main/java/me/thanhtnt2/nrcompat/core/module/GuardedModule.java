package me.thanhtnt2.nrcompat.core.module;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import me.thanhtnt2.nrcompat.api.CompatModule;
import me.thanhtnt2.nrcompat.api.CompatStatus;
import me.thanhtnt2.nrcompat.core.Log;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.ApiMismatchException;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import net.neoforged.fml.ModList;

public abstract class GuardedModule implements CompatModule {
    @FunctionalInterface
    protected interface Action {
        void run() throws Exception;
    }

    private final String id;
    private final String[] requiredMods;
    private final String[] dependsOn;
    private final AtomicInteger errors = new AtomicInteger();
    private volatile long lastErrorNanos;
    private volatile CompatStatus status = CompatStatus.NOT_INITIALIZED;
    private volatile String detail = "";
    private volatile boolean probed = false;
    private String lastDetail = "";

    protected GuardedModule(String id, String[] requiredMods, String... dependsOn) {
        this.id = id;
        this.requiredMods = requiredMods;
        this.dependsOn = dependsOn;
    }

    @Override
    public final String id() {
        return id;
    }

    @Override
    public final CompatStatus status() {
        return status;
    }

    @Override
    public final String statusDetail() {
        return detail;
    }

    protected abstract boolean configEnabled();

    /** Looks up everything reflection needs. Throw {@link ApiMismatchException} when something is not as expected. */
    protected abstract void probe();

    /** True when the original mod already provides what this module adds. */
    protected boolean nativeCompat() {
        return false;
    }

    /** Simple names of mixins that must be applied for this module to make sense. */
    protected List<String> requiredMixins() {
        return List.of();
    }

    /** Empty when the mixins this module needs are in place, otherwise the reason. Override when only some of them are essential. */
    protected String mixinProblem() {
        for (String mixin : requiredMixins()) {
            if (!MixinLedger.isApplied(mixin)) return mixin + ": " + MixinLedger.skipReason(mixin);
        }
        return "";
    }

    /** Extra text shown next to the ACTIVE status, for example a mixin that is missing but not essential. */
    protected String activeNote() {
        return "";
    }

    /** Mod id to accepted version prefixes. Used by the version policy. */
    protected Map<String, List<String>> knownVersions() {
        return Map.of();
    }

    public final void refresh() {
        if (status == CompatStatus.AUTO_DISABLED) return;
        try {
            set(evaluate(), lastDetail);
        } catch (ApiMismatchException e) {
            set(CompatStatus.API_MISMATCH, e.getMessage());
        } catch (Throwable t) {
            set(CompatStatus.API_MISMATCH, t.toString());
        }
    }

    private CompatStatus evaluate() {
        lastDetail = "";
        if (!configEnabled()) return CompatStatus.DISABLED_BY_CONFIG;
        for (String mod : requiredMods) {
            if (ModList.get().isLoaded(mod)) continue;
            lastDetail = "not installed: " + mod;
            return CompatStatus.MISSING_MOD;
        }
        for (String dependency : dependsOn) {
            if (ModuleRegistry.find(dependency).map(CompatModule::isActive).orElse(false)) continue;
            lastDetail = "needs module " + dependency;
            return CompatStatus.DEPENDENCY_OFF;
        }
        String versionProblem = versionProblem();
        if (!versionProblem.isEmpty()) {
            lastDetail = versionProblem;
            return CompatStatus.VERSION_UNSUPPORTED;
        }
        if (nativeCompat()) return CompatStatus.NATIVE_COMPAT;
        String mixinProblem = mixinProblem();
        if (!mixinProblem.isEmpty()) {
            lastDetail = mixinProblem;
            return CompatStatus.MIXIN_MISSING;
        }
        if (!probed) {
            probe();
            probed = true;
        }
        lastDetail = activeNote();
        return CompatStatus.ACTIVE;
    }

    private String versionProblem() {
        String policy = Settings.versionPolicy;
        if ("SHAPE_ONLY".equals(policy)) return "";
        for (Map.Entry<String, List<String>> known : knownVersions().entrySet()) {
            Optional<String> version = ModList.get().getModContainerById(known.getKey()).map(c -> c.getModInfo().getVersion().toString());
            if (version.isEmpty() || known.getValue().stream().anyMatch(version.get()::startsWith)) continue;
            String message = known.getKey() + " " + version.get() + " is not one of " + known.getValue();
            if ("STRICT".equals(policy)) return message;
            NuclearRadiationCompatibility.LOGGER.warn("[{}] {}", id, message);
        }
        return "";
    }

    private void set(CompatStatus next, String reason) {
        CompatStatus before = status;
        Log.verbose("[{}] guard result {} {}", id, next, reason == null ? "" : reason);
        status = next;
        detail = reason == null ? "" : reason;
        if (before == next) return;
        if (next == CompatStatus.ACTIVE) NuclearRadiationCompatibility.LOGGER.info("[{}] active", id);
        else NuclearRadiationCompatibility.LOGGER.info("[{}] {}{}", id, next.description(), detail.isEmpty() ? "" : " (" + detail + ")");
    }

    /** Runs a piece of work and turns any failure into an error count instead of a crash. */
    protected final void guarded(Action action) {
        try {
            action.run();
        } catch (ApiMismatchException e) {
            probed = false;
            set(CompatStatus.API_MISMATCH, e.getMessage());
        } catch (Throwable t) {
            recordError(t);
        }
    }

    public final void recordError(Throwable t) {
        long now = System.nanoTime();
        if (now - lastErrorNanos > TimeUnit.MINUTES.toNanos(Settings.errorWindowMinutes)) errors.set(0);
        lastErrorNanos = now;
        int count = errors.incrementAndGet();
        if (Log.debugOn() || count == 1) NuclearRadiationCompatibility.LOGGER.warn("[{}] error {}/{}", id, count, Settings.errorLimit, t);
        if (count < Settings.errorLimit) return;
        set(CompatStatus.AUTO_DISABLED, "too many errors, last: " + t);
        NuclearRadiationCompatibility.LOGGER.error("[{}] switched off after {} errors. Use /nrc reenable {} after fixing the cause.", id, count, id);
    }

    public final void reenable() {
        errors.set(0);
        probed = false;
        status = CompatStatus.NOT_INITIALIZED;
        refresh();
    }
}
