package me.thanhtnt2.nrcompat.api;

import net.minecraft.server.MinecraftServer;

public interface CompatModule {
    /** Stable lowercase id, used by /nrc and in the config. */
    String id();

    CompatStatus status();

    /** Human readable reason behind {@link #status()}, empty when active. */
    String statusDetail();

    default boolean isActive() {
        return status() == CompatStatus.ACTIVE;
    }

    /** Called once per server tick on the server thread. Must return fast when inactive. */
    default void onServerTick(MinecraftServer server) {}

    default void onServerStarted(MinecraftServer server) {}

    default void onServerStopping(MinecraftServer server) {}

    /** Called right before Nuclear Radiation saves the world, so ledgers cover every source it is about to persist. */
    default void onLevelSave(MinecraftServer server) {}

    /** Called after datapacks (re)load, the moment NR wipes its isotope registry. */
    default void onDataLoaded(MinecraftServer server) {}
}
