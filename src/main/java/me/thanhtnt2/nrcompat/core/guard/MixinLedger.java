package me.thanhtnt2.nrcompat.core.guard;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;

import me.thanhtnt2.nrcompat.core.Log;

public final class MixinLedger {
    private MixinLedger() {}

    private static final Set<String> APPLIED = ConcurrentHashMap.newKeySet();
    private static final Map<String, String> SKIPPED = new ConcurrentHashMap<>();
    private static final Map<String, LongAdder> HITS = new ConcurrentHashMap<>();

    static void applied(String mixin) {
        APPLIED.add(mixin);
        SKIPPED.remove(mixin);
    }

    static void skipped(String mixin, String reason) {
        if (!APPLIED.contains(mixin)) SKIPPED.put(mixin, reason);
    }

    public static boolean isApplied(String mixin) {
        return APPLIED.contains(mixin);
    }

    public static String skipReason(String mixin) {
        return SKIPPED.getOrDefault(mixin, "never offered to the mixin plugin");
    }

    /** Called by a mixin handler every time it runs, on hot paths too, so it must not allocate. */
    public static void hit(String mixin) {
        LongAdder counter = HITS.get(mixin);
        if (counter == null) counter = HITS.computeIfAbsent(mixin, k -> new LongAdder());
        counter.increment();
        if (Log.verboseOn()) Log.verbose("mixin {} ran", mixin);
    }

    public static long hits(String mixin) {
        LongAdder counter = HITS.get(mixin);
        return counter == null ? 0L : counter.sum();
    }
}
