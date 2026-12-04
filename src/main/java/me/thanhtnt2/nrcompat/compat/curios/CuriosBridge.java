package me.thanhtnt2.nrcompat.compat.curios;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class CuriosBridge extends GuardedModule {
    public static final String ID = "curios_bridge";
    public static final CuriosBridge INSTANCE = new CuriosBridge();
    private static final int REFRESH_TICKS = 20;

    private final Map<UUID, ItemStack> wornGeigers = new HashMap<>();
    private Class<?> geigerClass;

    private CuriosBridge() {
        super(ID, new String[] {"curios", "nuclear_radiation"});
    }

    @Override
    protected boolean configEnabled() {
        return Settings.curiosEnabled;
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of("nuclear_radiation", List.of("1.0."), "curios", List.of("9."));
    }

    @Override
    protected void probe() {
        geigerClass = Reflect.cls("igentuman.nr.items.GeigerCounterItem");
        Reflect.method(geigerClass, "inventoryTick", ItemStack.class, Level.class, Entity.class, int.class, boolean.class);
        CuriosAccess.verify();
    }

    @Override
    public void onServerTick(MinecraftServer server) {
        if (geigerClass == null) return;
        if (!isActive() || !Settings.curiosGeigerClicks) {
            if (!wornGeigers.isEmpty()) wornGeigers.clear();
            return;
        }
        boolean refresh = server.getTickCount() % REFRESH_TICKS == 0;
        if (refresh) guarded(() -> scan(server));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) click(player);
    }

    private void scan(MinecraftServer server) {
        wornGeigers.keySet().removeIf(id -> server.getPlayerList().getPlayer(id) == null);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ItemStack worn = player.isSpectator() ? ItemStack.EMPTY : CuriosAccess.findEquipped(player, geigerClass);
            if (worn.isEmpty()) wornGeigers.remove(player.getUUID());
            else wornGeigers.put(player.getUUID(), worn);
        }
    }

    // a Geiger Counter in a hand already clicks by itself, a second call would double the clicks
    private void click(ServerPlayer player) {
        ItemStack worn = wornGeigers.get(player.getUUID());
        if (worn == null || worn.isEmpty()) return;
        if (geigerClass.isInstance(player.getMainHandItem().getItem()) || geigerClass.isInstance(player.getOffhandItem().getItem())) return;
        ServerLevel level = player.serverLevel();
        guarded(() -> worn.getItem().inventoryTick(worn, level, player, -1, true));
    }

    public int wornCount() {
        return wornGeigers.size();
    }
}
