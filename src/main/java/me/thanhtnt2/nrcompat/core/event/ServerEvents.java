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
import net.neoforged.neoforge.server.ServerLifecycleHooks;

@EventBusSubscriber(modid = NuclearRadiationCompatibility.MODID)
public final class ServerEvents {
    private static volatile boolean serverRunning;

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
        ModuleRegistry.tick(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ModuleRegistry.stopping(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        serverRunning = false;
    }

    // Nuclear Radiation wipes its isotopes and bindings on every datapack reload, so our additions go in again
    @SubscribeEvent
    public static void onTagsUpdated(TagsUpdatedEvent event) {
        if (event.getUpdateCause() != TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD) return;
        if (!serverRunning || ServerLifecycleHooks.getCurrentServer() == null) return;
        ModuleRegistry.dataLoaded(ServerLifecycleHooks.getCurrentServer());
    }
}
