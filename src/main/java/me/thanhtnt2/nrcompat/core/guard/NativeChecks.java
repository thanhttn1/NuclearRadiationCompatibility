package me.thanhtnt2.nrcompat.core.guard;

public final class NativeChecks {
    private static final String HBM_RADIATION = "com.hbm.handler.radiation.RadiationSystemNT";

    private NativeChecks() {}

    /** Nuclear Radiation mixes into HBM, or HBM refers to Nuclear Radiation. */
    public static boolean hbm() {
        return NativeCompatDetector.nrMixinMentions("com/hbm") || NativeCompatDetector.classMentionsNr(HBM_RADIATION);
    }

    /** Nuclear Radiation already feeds Mekanism's radiation levels or entity dose. */
    public static boolean mekanism() {
        return NativeCompatDetector.nrMixinMentions("getRadiationLevelAndMaxMagnitude", "PlayerExposure", "RadiationEntity");
    }
}
