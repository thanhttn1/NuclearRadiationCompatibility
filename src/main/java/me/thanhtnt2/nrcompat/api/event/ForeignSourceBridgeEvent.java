package me.thanhtnt2.nrcompat.api.event;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

public class ForeignSourceBridgeEvent extends Event implements ICancellableEvent {
    private final String sourceModId;
    private final ServerLevel level;
    private final Entity entity;
    private double amount;

    public ForeignSourceBridgeEvent(String sourceModId, ServerLevel level, Entity entity, double amount) {
        this.sourceModId = sourceModId;
        this.level = level;
        this.entity = entity;
        this.amount = amount;
    }

    public String getSourceModId() {
        return sourceModId;
    }

    public ServerLevel getLevel() {
        return level;
    }

    public Entity getEntity() {
        return entity;
    }

    /** Foreign radiation level before conversion, in the units of the source mod. Cancelling the event removes the player's mirror source. */
    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = Math.max(0.0D, amount);
    }
}
