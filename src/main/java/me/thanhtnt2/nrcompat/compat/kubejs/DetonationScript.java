package me.thanhtnt2.nrcompat.compat.kubejs;

import me.thanhtnt2.nrcompat.api.event.NuclearDetonationEvent;
import net.minecraft.server.level.ServerLevel;

public final class DetonationScript {
    private final NuclearDetonationEvent event;

    DetonationScript(NuclearDetonationEvent event) {
        this.event = event;
    }

    public String getSourceId() {
        return event.getSourceId();
    }

    public ServerLevel getLevel() {
        return event.getLevel();
    }

    public String getDimension() {
        return event.getLevel().dimension().location().toString();
    }

    public int getX() {
        return event.getGroundZero().getX();
    }

    public int getY() {
        return event.getGroundZero().getY();
    }

    public int getZ() {
        return event.getGroundZero().getZ();
    }

    public double getBlastRadius() {
        return event.getBlastRadius();
    }

    public void setBlastRadius(double blocks) {
        event.setBlastRadius(blocks);
    }

    public double getFalloutMultiplier() {
        return event.getFalloutMultiplier();
    }

    public void setFalloutMultiplier(double factor) {
        event.setFalloutMultiplier(factor);
    }

    /** No fallout at all for this detonation. */
    public void cancel() {
        event.setCanceled(true);
    }
}
