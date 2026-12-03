package me.thanhtnt2.nrcompat.compat.nukes;

public final class NukeOrigin {
    public static final String ALEXS_CAVES = "alexscaves";
    public static final String NUKE_BAY = "nuke_bay";

    // the explosion entity does not know who created it, so the Nuke Bay marks the thread for the duration of its boom()
    private static final ThreadLocal<String> CURRENT = new ThreadLocal<>();

    private NukeOrigin() {}

    public static void mark(String origin) {
        CURRENT.set(origin);
    }

    public static void clear() {
        CURRENT.remove();
    }

    /** Returns the marked origin and clears it, an unmarked explosion comes from Alex's Caves itself. */
    public static String take() {
        String origin = CURRENT.get();
        CURRENT.remove();
        return origin == null ? ALEXS_CAVES : origin;
    }
}
