package me.thanhtnt2.nrcompat.core.nr;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;

public final class SourceLedger {
    private SourceLedger() {}

    private static Path file(MinecraftServer server, String name) {
        return server.getWorldPath(LevelResource.ROOT).resolve("nuclearradiationcompatibility_" + name + ".txt");
    }

    /** Lines are "dimension|uuid". An empty list deletes the file. */
    public static void write(MinecraftServer server, String name, List<String> lines) throws IOException {
        Path file = file(server, name);
        if (lines.isEmpty()) Files.deleteIfExists(file);
        else Files.write(file, lines);
    }

    /** Removes every listed source from NR and deletes the file. @return number removed */
    public static int purge(MinecraftServer server, String name, NrAccess nr) throws IOException, ReflectiveOperationException {
        Path file = file(server, name);
        if (!Files.exists(file)) return 0;
        int removed = 0;
        for (String line : Files.readAllLines(file)) {
            String[] parts = line.split("\\|");
            if (parts.length != 2) continue;
            ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(parts[0])));
            if (level == null) continue;
            nr.removeSource(level, UUID.fromString(parts[1]));
            removed++;
        }
        Files.deleteIfExists(file);
        return removed;
    }

    /** Plain text storage for module state such as radiation levels. */
    public static List<String> readLines(MinecraftServer server, String name) throws IOException {
        Path file = file(server, name);
        return Files.exists(file) ? Files.readAllLines(file) : List.of();
    }

    public static void forEachLine(MinecraftServer server, String name, BiConsumer<ServerLevel, String[]> consumer, int minParts) throws IOException {
        for (String line : readLines(server, name)) {
            String[] fields = line.split("\\|");
            if (fields.length < minParts) continue;
            ServerLevel level = server.getLevel(ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(fields[0])));
            if (level != null) consumer.accept(level, fields);
        }
    }
}
