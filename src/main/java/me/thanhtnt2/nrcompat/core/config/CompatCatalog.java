package me.thanhtnt2.nrcompat.core.config;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.neoforged.fml.ModList;

public final class CompatCatalog {
    /** One config group: the mods it needs, the modules it controls and whether its switch needs a restart. */
    public record Group(String id, String title, List<String> requiredMods, List<String> moduleIds, boolean needsRestart) {
        public List<String> missingMods() {
            List<String> missing = new ArrayList<>();
            for (String modId : requiredMods) {
                if (!ModList.get().isLoaded(modId)) missing.add(modId);
            }
            return missing;
        }

        public boolean installed() {
            return missingMods().isEmpty();
        }
    }

    private static final Map<String, Group> GROUPS = Map.ofEntries(
            entry("hbm", "HBM's Nuclear Tech (Continuum)", List.of("hbm"), List.of("hbm_content", "hbm_radiation_bridge", "hbm_radiation_takeover"), true),
            entry("ntm_space", "NTM Space", List.of("ntmspace", "hbm"), List.of("ntmspace_bridge"), false),
            entry("mekanism", "Mekanism", List.of("mekanism"), List.of("mekanism_bridge"), true),
            entry("create_nuclear", "Create Nuclear", List.of("createnuclear"), List.of("createnuclear_bridge"), false),
            entry("crowns", "Create: CROWNS", List.of("crowns"), List.of("crowns_bridge"), true),
            entry("gregtech", "GregTech (GTCEu Modern)", List.of("gtceu"), List.of("gregtech_bridge"), true),
            entry("curios", "Curios", List.of("curios"), List.of("curios_bridge"), true),
            entry("alexs_caves", "Alex's Caves", List.of("alexscaves"), List.of("alexscaves_bridge"), true),
            entry("potr", "Pollution of the Realms (fallout)", List.of("adpother"), List.of("potr_fallout"), true),
            entry("pollutant_pump", "Pollutant Pump", List.of("pollutantpumpreforgedunofficial", "adpother"), List.of("pollutant_pump_bridge"), false),
            entry("adchimneys", "Advanced Chimneys", List.of("adchimneys", "adpother"), List.of("adchimneys_bridge"), false),
            entry("burnt", "Burnt", List.of("burnt", "adpother"), List.of("burnt_bridge"), true),
            entry("burnt_additions", "Burnt Additions", List.of("burnt_additions", "burnt"), List.of("burnt_additions_bridge"), true),
            entry("detonations", "Alex's Caves nukes and Nuclear Bomb Bay", List.of("alexscaves"), List.of("nuke_fallout_bridge"), true),
            entry("kubejs", "KubeJS", List.of("kubejs"), List.of("kubejs_bridge"), false),
            entry("sq_nuclear", "SQ-Nuclear", List.of("nuclearsq"), List.of("sqnuclear_bridge"), true),
            entry("nr_optimizations", "Nuclear Radiation optimisations", List.of(), List.of("nr_optimizations"), true));

    private CompatCatalog() {}

    private static Map.Entry<String, Group> entry(String id, String title, List<String> mods, List<String> modules, boolean restart) {
        return Map.entry(id, new Group(id, title, mods, modules, restart));
    }

    public static Group of(String id) {
        return GROUPS.getOrDefault(id, new Group(id, id, List.of(), List.of(), false));
    }
}
