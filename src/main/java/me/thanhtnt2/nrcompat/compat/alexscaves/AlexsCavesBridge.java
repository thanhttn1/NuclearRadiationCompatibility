package me.thanhtnt2.nrcompat.compat.alexscaves;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import me.thanhtnt2.nrcompat.core.Log;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.ApiMismatchException;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import me.thanhtnt2.nrcompat.core.nr.ContentCatalog;
import me.thanhtnt2.nrcompat.core.nr.ContentCatalog.Rule;
import me.thanhtnt2.nrcompat.core.nr.NrAccess;
import me.thanhtnt2.nrcompat.core.nr.PlayerMirrors;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class AlexsCavesBridge extends GuardedModule {
    public static final String ID = "alexscaves_bridge";
    public static final AlexsCavesBridge INSTANCE = new AlexsCavesBridge();
    private static final String LEDGER = "alexscaves_ledger";
    private static final String MODID = "alexscaves";
    private static final String CHANCE_FIELD = "randomChanceOfRadiation";
    private static final List<String> HAZMAT = List.of("hazmat_mask", "hazmat_chestplate", "hazmat_leggings", "hazmat_boots");

    private static final List<Rule> RULES = List.of(
            new Rule("uranium", "nr:u_238"), new Rule("fissile_core", "nr:pu_239"),
            new Rule("waste", "nr:cs_137"), new Rule("charred", "nr:cs_137"));

    private Holder<MobEffect> irradiated;
    private Class<?> radioactiveItem;
    private Class<?> radioactiveBlockItem;
    private Field itemChance;
    private Field blockItemChance;
    private Constructor<?> protectionConstructor;
    private Method registerProtection;
    private Method rebuildProtection;
    private NrAccess nr;
    private PlayerMirrors mirrors;

    private AlexsCavesBridge() {
        super(ID, new String[] {MODID, "nuclear_radiation"});
    }

    @Override
    protected boolean configEnabled() {
        return Settings.acEnabled;
    }

    @Override
    protected List<String> requiredMixins() {
        return List.of("AcIrradiatedEffectMixin");
    }

    @Override
    protected String activeNote() {
        List<String> missing = new ArrayList<>();
        for (String mixin : List.of("AcRadioactiveItemMixin", "AcRadioactiveBlockItemMixin")) {
            if (!MixinLedger.isApplied(mixin)) missing.add(mixin);
        }
        return missing.isEmpty() ? "" : "item radiation not mirrored, missing " + String.join(", ", missing);
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of("nuclear_radiation", List.of("1.0."), MODID, List.of("2."));
    }

    @Override
    protected void probe() {
        irradiated = BuiltInRegistries.MOB_EFFECT.getHolder(ResourceLocation.fromNamespaceAndPath(MODID, "irradiated"))
                .map(holder -> (Holder<MobEffect>) holder)
                .orElseThrow(() -> new ApiMismatchException("effect alexscaves:irradiated is not registered"));
        radioactiveItem = Reflect.cls("com.github.alexmodguy.alexscaves.server.item.RadioactiveItem");
        radioactiveBlockItem = Reflect.cls("com.github.alexmodguy.alexscaves.server.item.RadioactiveBlockItem");
        itemChance = chanceField(radioactiveItem);
        blockItemChance = chanceField(radioactiveBlockItem);
        Class<?> registry = Reflect.cls("igentuman.nr.api.shielding.ArmorProtectionRegistry");
        Class<?> protection = Reflect.cls("igentuman.nr.api.shielding.ArmorProtectionRegistry$Protection");
        try {
            protectionConstructor = protection.getConstructor(double.class, double.class, double.class, double.class, boolean.class);
        } catch (NoSuchMethodException e) {
            throw new ApiMismatchException("ArmorProtectionRegistry.Protection(double x4, boolean) not found");
        }
        registerProtection = Reflect.staticMethod(registry, "register", Item.class, protection);
        rebuildProtection = Reflect.staticMethod(registry, "rebuild");
        nr = new NrAccess(Settings.acIsotope);
        mirrors = new PlayerMirrors(LEDGER, MODID, nr);
    }

    private static Field chanceField(Class<?> owner) {
        try {
            Field field = owner.getDeclaredField(CHANCE_FIELD);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException | RuntimeException e) {
            throw new ApiMismatchException("field not found: " + owner.getName() + "#" + CHANCE_FIELD);
        }
    }

    public boolean nrOnly() {
        return isActive() && "NR_ONLY".equals(Settings.acMode);
    }

    @Override
    public void onServerStarted(MinecraftServer server) {
        if (!isActive()) return;
        guarded(() -> mirrors.purgeOrphans(server));
        onDataLoaded(server);
    }

    // Nuclear Radiation wipes its armor and binding tables on every data reload
    @Override
    public void onDataLoaded(MinecraftServer server) {
        if (!isActive()) return;
        if (Settings.acHazmat) guarded(this::registerHazmat);
        if (Settings.acItemBindings && nrOnly()) {
            guarded(() -> ContentCatalog.registerItemBindings(Set.of(MODID), this::chanceOf, Settings.acBqPerChance, Settings.acIsotope, RULES));
        }
    }

    private void registerHazmat() throws ReflectiveOperationException {
        double piece = Settings.acHazmatProtection;
        for (String name : HAZMAT) {
            Item item = BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(MODID, name)).orElse(null);
            if (item == null) continue;
            Object protection = protectionConstructor.newInstance(piece, piece, piece, piece, name.endsWith("mask"));
            registerProtection.invoke(null, item, protection);
        }
        rebuildProtection.invoke(null);
        Log.debug("[{}] hazmat protection registered, {} per piece", ID, piece);
    }

    private double chanceOf(ItemStack stack) {
        Item item = stack.getItem();
        try {
            if (radioactiveItem.isInstance(item)) return itemChance.getFloat(item);
            if (radioactiveBlockItem.isInstance(item)) return blockItemChance.getFloat(item);
        } catch (IllegalAccessException | RuntimeException e) {
            return 0.0D;
        }
        return 0.0D;
    }

    @Override
    public void onServerTick(MinecraftServer server) {
        if (mirrors == null) return;
        if (!isActive()) {
            if (mirrors.size() > 0) guarded(() -> mirrors.clear(server));
            return;
        }
        if (server.getTickCount() % Settings.acInterval != 0) return;
        guarded(() -> pass(server));
    }

    private void pass(MinecraftServer server) throws Exception {
        mirrors.beginPass();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator()) continue;
            int level = effectLevel(player);
            if (level <= 0) continue;
            mirrors.apply(player.serverLevel(), player, level, Settings.acBqPerLevel);
            Log.verbose("[{}] {} carries irradiated level {}", ID, player.getGameProfile().getName(), level);
        }
        mirrors.endPass(server);
    }

    public int effectLevel(ServerPlayer player) {
        MobEffectInstance effect = player.getEffect(irradiated);
        return effect == null ? 0 : effect.getAmplifier() + 1;
    }

    @Override
    public void onServerStopping(MinecraftServer server) {
        if (mirrors == null) return;
        guarded(() -> mirrors.clear(server));
    }

    public List<String> describeAround(ServerPlayer player) {
        if (!isActive() || nr == null) return List.of();
        List<String> lines = new ArrayList<>();
        int level = effectLevel(player);
        double bq = mirrors.bqOf(player.getUUID());
        lines.add("Alex's Caves irradiated level: " + level + ", source: " + (bq > 0.0D ? String.format("%.3e Bq", bq) : "none") + ", mode " + Settings.acMode);
        try {
            lines.add(String.format("Nuclear Radiation measures %.2f Sv/h at your feet (smoothed). Change compat.alexs_caves.bqPerEffectLevel to scale it.", nr.ambientSvPerHour(player)));
        } catch (ReflectiveOperationException e) {
            lines.add("error: " + e);
        }
        return lines;
    }
}
