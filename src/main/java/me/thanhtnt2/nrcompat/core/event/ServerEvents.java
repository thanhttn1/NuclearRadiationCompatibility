package me.thanhtnt2.nrcompat.core.event;

import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import me.thanhtnt2.nrcompat.core.module.ModuleRegistry;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid = NuclearRadiationCompatibility.MODID)
public final class ServerEvents {
    private static volatile boolean serverRunning;
    private static volatile boolean dataReloadPending;

    private ServerEvents() {}

    public static boolean isServerRunning() {
        return serverRunning;
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        serverRunning = true;
        ModuleRegistry.started(event.getServer());
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (dataReloadPending) {
            dataReloadPending = false;
            ModuleRegistry.dataLoaded(event.getServer());
        }
        ModuleRegistry.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ModuleRegistry.stopping(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        serverRunning = false;
        dataReloadPending = false;
    }

    /** Several reload hooks fire for one reload, so the work is done once on the next server tick. */
    public static void requestDataReload() {
        if (serverRunning) dataReloadPending = true;
    }

    // fallback for when Nuclear Radiation's own reload hooks are not available
    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() != TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) return;
        requestDataReload();
    }
}
