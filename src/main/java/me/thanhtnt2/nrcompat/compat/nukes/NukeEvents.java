package me.thanhtnt2.nrcompat.compat.nukes;

import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

@EventBusSubscriber(modid = NuclearRadiationCompatibility.MODID)
public final class NukeEvents {
    private NukeEvents() {}

    // an explosion that was merely loaded from disk went off already, only fresh ones count
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level)) return;
        NukeFalloutBridge.INSTANCE.onEntityJoin(event.getEntity(), level);
    }
}
