package me.thanhtnt2.nrcompat.compat.sqnuclear;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import me.thanhtnt2.nrcompat.core.Log;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.ApiMismatchException;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import me.thanhtnt2.nrcompat.core.nr.ArmorGuards;
import me.thanhtnt2.nrcompat.core.nr.NrAccess;
import me.thanhtnt2.nrcompat.core.nr.NrArmor;
import me.thanhtnt2.nrcompat.core.nr.PlayerMirrors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class SqNuclearBridge extends GuardedModule {
    public static final String ID = "sqnuclear_bridge";
    public static final SqNuclearBridge INSTANCE = new SqNuclearBridge();
    private static final String LEDGER = "sqnuclear_ledger";
    private static final String MODID = "nuclearsq";
    private static final String PACKAGE = "com.sqc.nuclearsq.radiation.";
    private static final double RESPIRATOR_SUIT_SHARE = 0.5D;

    private Method rateAt;
    private Method carried;
    private Method medicineFactor;
    private Method shielding;
    private Method pieceWeight;
    private Method tier;
    private Method filterLeft;
    private Field shieldByTier;
    private Class<?> hazmatClass;
    private Class<?> respiratorClass;
    private NrAccess nr;
    private NrArmor armor;
    private PlayerMirrors mirrors;

    private SqNuclearBridge() {
        super(ID, new String[] {MODID, "nuclear_radiation"});
    }

    @Override
    protected boolean configEnabled() {
        return Settings.sqEnabled;
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of("nuclear_radiation", List.of("1.0."), MODID, List.of("0.99."));
    }

    // the sickness mixin is optional: without it the bridge still works, both mods just hurt
    @Override
    protected String activeNote() {
        boolean wantsSkip = "NR_ONLY".equals(Settings.sqMode);
        return wantsSkip && !MixinLedger.isApplied("SqSicknessMixin")
                ? "sickness skip inactive: " + MixinLedger.skipReason("SqSicknessMixin") : "";
    }

    @Override
    protected void probe() {
        Class<?> manager = Reflect.cls(PACKAGE + "RadiationManager");
        hazmatClass = Reflect.cls(PACKAGE + "HazmatArmorItem");
        respiratorClass = Reflect.cls(PACKAGE + "RespiratorItem");
        rateAt = Reflect.staticMethod(manager, "rateAt", ServerLevel.class, Vec3.class);
        carried = Reflect.staticMethod(manager, "carried", Player.class);
        medicineFactor = Reflect.staticMethod(manager, "medicineFactor", LivingEntity.class);
        shielding = Reflect.staticMethod(hazmatClass, "shielding", LivingEntity.class);
        pieceWeight = Reflect.staticMethod(hazmatClass, "weight", ArmorItem.Type.class);
        tier = Reflect.method(hazmatClass, "tier");
        filterLeft = Reflect.staticMethod(respiratorClass, "filterLeft", ItemStack.class);
        try {
            shieldByTier = hazmatClass.getField("SHIELD");
        } catch (NoSuchFieldException e) {
            throw new ApiMismatchException("HazmatArmorItem#SHIELD not found");
        }
        nr = new NrAccess(Settings.sqIsotope);
        armor = new NrArmor();
        mirrors = new PlayerMirrors(LEDGER, MODID, nr);
    }

    public boolean suppressesSickness(LivingEntity entity) {
        return isActive() && "NR_ONLY".equals(Settings.sqMode) && entity instanceof ServerPlayer;
    }

    @Override
    public void onServerStarted(MinecraftServer server) {
        if (!isActive()) return;
        guarded(() -> mirrors.purgeOrphans(server));
        onDataLoaded(server);
    }

    // Nuclear Radiation wipes its armor table on every data reload
    @Override
    public void onDataLoaded(MinecraftServer server) {
        ArmorGuards.clear(ID);
        if (!isActive() || !Settings.sqHazmat) return;
        guarded(this::registerGear);
    }

    private void registerGear() throws ReflectiveOperationException {
        double[] shieldByTierValues = (double[]) shieldByTier.get(null);
        Map<Item, Predicate<ItemStack>> guards = new HashMap<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (!MODID.equals(BuiltInRegistries.ITEM.getKey(item).getNamespace()) || !(item instanceof ArmorItem piece)) continue;
            boolean helmet = piece.getType() == ArmorItem.Type.HELMET;
            if (hazmatClass.isInstance(item)) {
                int tierIndex = Math.min(Math.max((Integer) tier.invoke(item) - 1, 0), shieldByTierValues.length - 1);
                double value = clamp((Double) pieceWeight.invoke(null, piece.getType()) * shieldByTierValues[tierIndex]);
                armor.register(item, value, value, value, value, helmet);
            } else if (respiratorClass.isInstance(item)) {
                double value = clamp((Double) pieceWeight.invoke(null, ArmorItem.Type.HELMET) * RESPIRATOR_SUIT_SHARE);
                armor.register(item, value, value, value, value, true);
                if (Settings.sqRespiratorFilter) guards.put(item, this::filterUsable);
            }
        }
        armor.rebuild();
        ArmorGuards.set(ID, guards);
        Log.debug("[{}] SQ-Nuclear suit protection registered", ID);
    }

    private static double clamp(double value) {
        return Math.min(Math.max(value, 0.0D), 1.0D);
    }

    private boolean filterUsable(ItemStack stack) {
        try {
            return (Integer) filterLeft.invoke(null, stack) > 0;
        } catch (ReflectiveOperationException | RuntimeException e) {
            recordError(e);
            return true;
        }
    }

    @Override
    public void onServerTick(MinecraftServer server) {
        if (mirrors == null) return;
        if (!isActive()) {
            if (mirrors.size() > 0) guarded(() -> mirrors.clear(server));
            return;
        }
        if (server.getTickCount() % Settings.sqInterval != 0) return;
        guarded(() -> pass(server));
    }

    private void pass(MinecraftServer server) throws Exception {
        mirrors.beginPass();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator()) continue;
            double rate = receivedRate(player);
            if (rate < Settings.sqMinSvh) continue;
            mirrors.apply(player.serverLevel(), player, rate, Settings.sqBqPerSvh);
            Log.verbose("[{}] {} receives {} Sv/h in SQ-Nuclear", ID, player.getGameProfile().getName(), rate);
        }
        mirrors.endPass(server);
    }

    // same formula SQ-Nuclear uses for its own dose, except that its suit is left to Nuclear Radiation when the suit is registered there
    public double receivedRate(ServerPlayer player) throws ReflectiveOperationException {
        Vec3 chest = player.position().add(0.0D, player.getBbHeight() * 0.5D, 0.0D);
        double outside = (Double) rateAt.invoke(null, player.serverLevel(), chest);
        double carriedRate = (Double) carried.invoke(null, player);
        double medicine = (Double) medicineFactor.invoke(null, player);
        double shield = Settings.sqHazmat ? 0.0D : (Double) shielding.invoke(null, player);
        return (outside * (1.0D - shield) + carriedRate) * medicine;
    }

    @Override
    public void onServerStopping(MinecraftServer server) {
        if (mirrors == null) return;
        guarded(() -> mirrors.clear(server));
    }

    public List<String> describeAround(ServerPlayer player) {
        if (!isActive() || nr == null) return List.of();
        List<String> lines = new ArrayList<>();
        try {
            double rate = receivedRate(player);
            double bq = mirrors.bqOf(player.getUUID());
            lines.add(String.format("SQ-Nuclear: %.3e Sv/h expected, source %s, mode %s", rate, bq > 0.0D ? String.format("%.3e Bq", bq) : "none", Settings.sqMode));
            double measured = nr.ambientSvPerHour(player);
            lines.add(String.format("Nuclear Radiation measures %.3e Sv/h. New compat.sq_nuclear.bqPerSvPerHour = %.3e x wanted Sv/h / measured Sv/h (now %.3e).", measured, Settings.sqBqPerSvh, Settings.sqBqPerSvh));
        } catch (ReflectiveOperationException e) {
            lines.add("error: " + e);
        }
        return lines;
    }
}
