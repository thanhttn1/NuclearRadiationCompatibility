package me.thanhtnt2.nrcompat.api.event;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

public class NuclearDetonationEvent extends Event implements ICancellableEvent {
    private final String sourceId;
    private final ServerLevel level;
    private final BlockPos groundZero;
    private double blastRadius;
    private double falloutMultiplier = 1.0D;

    public NuclearDetonationEvent(String sourceId, ServerLevel level, BlockPos groundZero, double blastRadius) {
        this.sourceId = sourceId;
        this.level = level;
        this.groundZero = groundZero;
        this.blastRadius = blastRadius;
    }

    /** Who reported the detonation: a mod id, an entity type id or a script name. */
    public String getSourceId() {
        return sourceId;
    }

    public ServerLevel getLevel() {
        return level;
    }

    public BlockPos getGroundZero() {
        return groundZero;
    }

    public double getBlastRadius() {
        return blastRadius;
    }

    public void setBlastRadius(double blastRadius) {
        this.blastRadius = Math.max(0.0D, blastRadius);
    }

    /** Factor on the total fallout, 1 = as calibrated in the config. */
    public double getFalloutMultiplier() {
        return falloutMultiplier;
    }

    public void setFalloutMultiplier(double falloutMultiplier) {
        this.falloutMultiplier = Math.max(0.0D, falloutMultiplier);
    }
}
