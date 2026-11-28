package me.thanhtnt2.nrcompat.core.guard;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class NativeCompatDetector {
    private static final String NR_MIXIN_CONFIG = "nuclear_radiation.mixins.json";
    private static final Pattern PACKAGE = Pattern.compile("\"package\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern NAME = Pattern.compile("\"([A-Za-z0-9_.]+Mixin)\"");

    private static List<String> nrMixinClasses;

    private NativeCompatDetector() {}

    /**
     * True when a Nuclear Radiation mixin mentions one of the needles. The Mekanism mixin NR ships today only
     * touches radiate(), so it is ignored by asking for the methods this mod hooks.
     */
    public static boolean nrMixinMentions(String... needles) {
        for (String mixinClass : nrMixins()) {
            for (String needle : needles) {
                if (TargetShape.referencesText(mixinClass, needle)) return true;
            }
        }
        return false;
    }

    /** True when a class of another mod mentions Nuclear Radiation, meaning that mod has its own bridge. */
    public static boolean classMentionsNr(String className) {
        return TargetShape.referencesText(className, "igentuman/nr") || TargetShape.referencesText(className, "nuclear_radiation");
    }

    private static synchronized List<String> nrMixins() {
        if (nrMixinClasses != null) return nrMixinClasses;
        List<String> result = new ArrayList<>();
        String json = readConfig();
        if (json != null) {
            Matcher pkg = PACKAGE.matcher(json);
            String base = pkg.find() ? pkg.group(1) : "";
            Matcher name = NAME.matcher(json);
            while (name.find()) result.add(base + "." + name.group(1));
        }
        nrMixinClasses = result;
        return result;
    }

    private static String readConfig() {
        for (ClassLoader loader : new ClassLoader[] {NativeCompatDetector.class.getClassLoader(), Thread.currentThread().getContextClassLoader()}) {
            if (loader == null) continue;
            try (InputStream in = loader.getResourceAsStream(NR_MIXIN_CONFIG)) {
                if (in != null) return new String(in.readAllBytes(), StandardCharsets.UTF_8);
            } catch (IOException ignored) {
                // try the next loader
            }
        }
        return null;
    }
}
