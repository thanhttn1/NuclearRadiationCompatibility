package me.thanhtnt2.nrcompat.api;

import java.util.function.ToDoubleFunction;

import me.thanhtnt2.nrcompat.compat.detonation.DetonationBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class NuclearDetonations {
    private NuclearDetonations() {}

    /**
     * Reports a detonation. Nothing happens while the detonation module is not active.
     * @param blastRadius radius in blocks of the destroyed area, 0 or less uses the configured default
     * @param sourceId free text shown in logs and passed to listeners
     * @return true when fallout was created
     */
    public static boolean detonate(ServerLevel level, BlockPos groundZero, double blastRadius, String sourceId) {
        return DetonationBridge.INSTANCE.detonate(level, groundZero, blastRadius, sourceId);
    }

    /**
     * Tells the bridge how to read the blast radius from an explosion entity of the given type. The type still has to be in the entity tag
     * nuclearradiationcompatibility:nuclear_explosions. A reader returning 0 or less means "no fallout for this one".
     */
    public static void registerRadiusReader(EntityType<?> type, ToDoubleFunction<Entity> reader) {
        DetonationBridge.INSTANCE.registerReader(type, reader);
    }
}
