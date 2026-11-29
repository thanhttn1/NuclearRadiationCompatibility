package me.thanhtnt2.nrcompat.core.nr;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class DoseCalibration {
    // 1 RAD/s = 0.01 Gy/s = 36 Gy/h, quality factor 1 for the radiation HBM calls RAD
    public static final double SV_PER_HOUR_PER_RAD_PER_SECOND = 36.0D;

    private DoseCalibration() {}

    // NR smooths the dose over several seconds, so the report is only meaningful after standing still for a while
    public static List<String> report(String configKey, double foreignRad, double currentBqPerRad, double actualSvPerHour) {
        List<String> lines = new ArrayList<>();
        double expected = foreignRad * SV_PER_HOUR_PER_RAD_PER_SECOND;
        lines.add(String.format(Locale.ROOT, "Expected Nuclear Radiation dose at your feet: %.1f Sv/h (1 RAD/s = 36 Sv/h)", expected));
        lines.add(String.format(Locale.ROOT, "Nuclear Radiation measures: %.1f Sv/h (smoothed, stand still about 10 seconds first)", actualSvPerHour));
        if (expected <= 0.0D || actualSvPerHour <= 0.0D) return lines;
        double deviation = (actualSvPerHour - expected) / expected * 100.0D;
        lines.add(String.format(Locale.ROOT, "Deviation: %+.0f%%", deviation));
        if (Math.abs(deviation) < 15.0D) {
            lines.add(configKey + " looks right.");
            return lines;
        }
        lines.add(String.format(Locale.ROOT, "To match, set %s to about %.3e (now %.3e).", configKey, currentBqPerRad * expected / actualSvPerHour, currentBqPerRad));
        return lines;
    }
}
