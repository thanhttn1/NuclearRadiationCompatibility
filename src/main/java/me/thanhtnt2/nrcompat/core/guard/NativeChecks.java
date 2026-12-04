package me.thanhtnt2.nrcompat.core.guard;

public final class NativeChecks {
    private static final String HBM_RADIATION = "com.hbm.handler.radiation.RadiationSystemNT";
    private static final String NR_CREATE_NUCLEAR_HELPER = "igentuman.nr.integration.createnuclear.CreateNuclearHelper";

    private NativeChecks() {}

    public static boolean hbm() {
        return NativeCompatDetector.nrMixinMentions("com/hbm") || NativeCompatDetector.classMentionsNr(HBM_RADIATION);
    }

    public static boolean mekanism() {
        return NativeCompatDetector.nrMixinMentions("getRadiationLevelAndMaxMagnitude", "PlayerExposure", "RadiationEntity");
    }

    // NR cancels Create Nuclear's dose today, but never reads its radiation registry. The day it does, our feed is redundant.
    public static boolean createNuclear() {
        return NativeCompatDetector.nrMixinMentions("api/radiation/RadiationRegistry")
                || TargetShape.referencesText(NR_CREATE_NUCLEAR_HELPER, "api/radiation/RadiationRegistry");
    }

    public static boolean gregtech() {
        return NativeCompatDetector.nrMixinMentions("gtceu", "HazardProperty");
    }

    public static boolean crowns() {
        return NativeCompatDetector.nrMixinMentions("getRadioactiveActivity", "IAmRadioactiveSource");
    }
}
