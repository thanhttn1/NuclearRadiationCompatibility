package me.thanhtnt2.nrcompat.compat.gregtech;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import me.thanhtnt2.nrcompat.compat.gregtech.guard.GtApi;
import me.thanhtnt2.nrcompat.compat.gregtech.guard.GtGuard;
import me.thanhtnt2.nrcompat.core.Log;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.NativeChecks;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import me.thanhtnt2.nrcompat.core.nr.ContentCatalog;
import me.thanhtnt2.nrcompat.core.nr.ContentCatalog.Rule;
import me.thanhtnt2.nrcompat.core.nr.NrArmor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class GregTechBridge extends GuardedModule {
    public static final String ID = "gregtech_bridge";
    public static final GregTechBridge INSTANCE = new GregTechBridge();
    private static final String MODID = "gtceu";

    // GregTech names its radioactive materials after the isotope, longer names first
    private static final List<Rule> RULES = List.of(
            new Rule("uranium235", "nr:u_235"), new Rule("uranium238", "nr:u_238"), new Rule("uranium233", "nr:u_233"),
            new Rule("plutonium241", "nr:pu_241"), new Rule("plutonium239", "nr:pu_239"), new Rule("plutonium238", "nr:pu_238"),
            new Rule("plutonium", "nr:pu_239"), new Rule("uranium", "nr:u_238"), new Rule("thorium", "nr:th_232"),
            new Rule("americium", "nr:am_241"), new Rule("neptunium", "nr:np_237"), new Rule("polonium", "nr:po_210"),
            new Rule("cobalt60", "nr:co_60"), new Rule("caesium", "nr:cs_137"), new Rule("strontium", "nr:sr_90"));

    private volatile GtApi api;
    private NrArmor armor;
    private int boundItems;
    private int protectedPieces;

    private GregTechBridge() {
        super(ID, new String[] {MODID, "nuclear_radiation"});
    }

    @Override
    protected boolean configEnabled() {
        return Settings.gtEnabled;
    }

    @Override
    protected boolean nativeCompat() {
        return NativeChecks.gregtech();
    }

    // only taking the carcinogen over needs the mixin, bindings and protection work without it
    @Override
    protected List<String> requiredMixins() {
        return "NR_ONLY".equals(Settings.gtMode) ? List.of("GtHazardMixin") : List.of();
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of("nuclear_radiation", List.of("1.0."), MODID, List.of("7."));
    }

    @Override
    protected void probe() {
        api = new GtApi();
        armor = new NrArmor();
    }

    @Override
    protected String activeNote() {
        GtApi current = api;
        if (current == null) return "";
        try {
            return current.hazardsEnabled() ? "" : "GregTech hazards are off in its config, nothing to take over";
        } catch (IllegalAccessException | RuntimeException e) {
            return "";
        }
    }

    public boolean nrOnly() {
        return isActive() && "NR_ONLY".equals(Settings.gtMode);
    }

    /** Called by the hazard mixin with GregTech's answer. Returns the null material when Nuclear Radiation takes over. */
    public Object hideRadioactive(Object material) {
        GtApi current = api;
        if (current == null || !nrOnly() || GtGuard.scanning()) return material;
        return GtGuard.radioactive(current, material) ? current.nullMaterial() : material;
    }

    @Override
    public void onServerStarted(MinecraftServer server) {
        onDataLoaded(server);
    }

    // Nuclear Radiation wipes its armor and binding tables on every data reload
    @Override
    public void onDataLoaded(MinecraftServer server) {
        if (!isActive()) return;
        GtGuard.forget();
        if (Settings.gtPpe) guarded(this::registerProtection);
        if (Settings.gtItemBindings) guarded(this::registerBindings);
    }

    private void registerBindings() throws Exception {
        GtApi current = api;
        if (!current.hazardsEnabled()) return;
        Set<String> namespaces = current.universalHazards() ? null : Set.of(MODID);
        boundItems = GtGuard.scan(() -> ContentCatalog.registerItemBindings(namespaces, stack -> hazardValue(current, stack), Settings.gtBqPerUnit, Settings.gtIsotope, RULES));
    }

    private double hazardValue(GtApi current, ItemStack stack) {
        try {
            Object material = current.hazardMaterialOf(stack);
            if (current.isNullMaterial(material)) return 0.0D;
            Object hazard = current.hazardOf(material);
            if (!current.isRadioactive(hazard)) return 0.0D;
            return current.multiplierOf(hazard) * current.unitsOf(stack, material);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.debug("[gregtech] {} could not be read: {}", stack.getItem(), e.toString());
            return 0.0D;
        }
    }

    private void registerProtection() throws Exception {
        GtApi current = api;
        double piece = Settings.gtPpeProtection;
        int count = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (!(item instanceof ArmorItem armorItem) || !isProtective(current, item)) continue;
            armor.register(item, piece, piece, piece, piece, armorItem.getType() == ArmorItem.Type.HELMET);
            count++;
        }
        if (count > 0) armor.rebuild();
        protectedPieces = count;
        Log.debug("[{}] protection registered for {} pieces, {} each", ID, count, piece);
    }

    private static boolean isProtective(GtApi current, Item item) {
        try {
            return current.isProtectiveArmor(new ItemStack(item));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    @Override
    public void onServerStopping(MinecraftServer server) {
        GtGuard.forget();
    }

    public int boundItemCount() {
        return boundItems;
    }

    public int protectedPieceCount() {
        return protectedPieces;
    }

    public List<String> describe() {
        List<String> lines = new ArrayList<>();
        lines.add(ID + ": " + status() + (statusDetail().isEmpty() ? "" : " (" + statusDetail() + ")") + ", mode " + Settings.gtMode
                + ", radioactive materials " + GtGuard.knownRadioactive() + ", new item bindings " + boundItems + ", protective pieces " + protectedPieces);
        lines.add(String.format(Locale.ROOT, "calibration %.2e Bq per hazard unit, fallback %s", Settings.gtBqPerUnit, Settings.gtIsotope));
        return lines;
    }
}
