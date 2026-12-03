package me.thanhtnt2.nrcompat.compat.burntadditions;

import java.util.List;
import java.util.Map;

import me.thanhtnt2.nrcompat.compat.potr.PotrFallout;
import me.thanhtnt2.nrcompat.core.Log;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.ApiMismatchException;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import me.thanhtnt2.nrcompat.core.nr.NrArmor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class BurntAdditionsBridge extends GuardedModule {
    public static final String ID = "burnt_additions_bridge";
    public static final BurntAdditionsBridge INSTANCE = new BurntAdditionsBridge();
    private static final String MODID = "burnt_additions";
    private static final TagKey<Item> BREATHING_EQUIPMENT = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(MODID, "breathing_equipment"));

    private NrArmor armor;

    private BurntAdditionsBridge() {
        super(ID, new String[] {MODID, "burnt", "nuclear_radiation"});
    }

    @Override
    protected boolean configEnabled() {
        return Settings.baEnabled;
    }

    @Override
    protected List<String> requiredMixins() {
        return List.of();
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of(MODID, List.of("0.1."));
    }

    @Override
    protected void probe() {
        if (BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(MODID, "gas_mask")).isEmpty()) {
            throw new ApiMismatchException("item burnt_additions:gas_mask is not registered");
        }
        armor = new NrArmor();
    }

    // Nuclear Radiation wipes its armor table on every data reload
    @Override
    public void onDataLoaded(MinecraftServer server) {
        if (!isActive() || !Settings.baMask) return;
        guarded(this::registerBreathingEquipment);
    }

    @Override
    public void onServerStarted(MinecraftServer server) {
        onDataLoaded(server);
    }

    private void registerBreathingEquipment() throws ReflectiveOperationException {
        double filtered = Settings.baMaskProtection;
        int registered = 0;
        for (Item item : BuiltInRegistries.ITEM) {
            if (!(item instanceof ArmorItem helmet) || helmet.getEquipmentSlot() != EquipmentSlot.HEAD) continue;
            if (!new ItemStack(item).is(BREATHING_EQUIPMENT)) continue;
            armor.register(item, 0.0D, filtered, filtered, 0.0D, true);
            registered++;
        }
        if (registered > 0) armor.rebuild();
        Log.debug("[{}] {} breathing helmets registered, protection {}", ID, registered, filtered);
    }

    /** Burnt Additions' own fires lift ground fallout like vanilla fire does. */
    public void onFire(ServerLevel level, BlockPos pos) {
        if (!Settings.baFire || !isActive()) return;
        PotrFallout.INSTANCE.lift(level, pos, Settings.baFireShare);
    }

    public void onEruption(ServerLevel level, BlockPos pos) {
        if (!Settings.baEruption || !isActive()) return;
        PotrFallout.INSTANCE.lift(level, pos, Settings.baEruptionShare);
    }
}
