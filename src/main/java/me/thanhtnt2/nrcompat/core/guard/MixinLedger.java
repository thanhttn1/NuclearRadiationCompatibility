package me.thanhtnt2.nrcompat.core.guard;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

import me.thanhtnt2.nrcompat.core.Log;

public final class MixinLedger {
    private MixinLedger() {}

    private static final Set<String> APPLIED = ConcurrentHashMap.newKeySet();
    private static final Map<String, String> SKIPPED = new ConcurrentHashMap<>();
    private static final Map<String, AtomicLong> HITS = new ConcurrentHashMap<>();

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

    /** Called by a mixin handler every time it runs. */
    public static void hit(String mixin) {
        HITS.computeIfAbsent(mixin, k -> new AtomicLong()).incrementAndGet();
        Log.verbose("mixin {} ran", mixin);
    }

    public static long hits(String mixin) {
        AtomicLong counter = HITS.get(mixin);
        return counter == null ? 0L : counter.get();
    }
}
