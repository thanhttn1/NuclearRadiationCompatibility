package me.thanhtnt2.nrcompat.compat.kubejs;

import me.thanhtnt2.nrcompat.api.event.ForeignSourceBridgeEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;

public final class ForeignSourceScript {
    private final ForeignSourceBridgeEvent event;

    ForeignSourceScript(ForeignSourceBridgeEvent event) {
        this.event = event;
    }

    public String getModId() {
        return event.getSourceModId();
    }

    public Entity getPlayer() {
        return event.getEntity();
    }

    public ServerLevel getLevel() {
        return event.getLevel();
    }

    /** The other mod's own number: effect level, Sv/h, RAD/s, depending on getModId(). */
    public double getAmount() {
        return event.getAmount();
    }

    /** Changes the other mod's number, the calibration of the config still turns it into Becquerel. */
    public void setAmount(double amount) {
        event.setAmount(amount);
    }

    /** Skips the calibration of the config: the player gets a source of exactly this many Becquerel. 0 or less takes the override back. */
    public void setBq(double bq) {
        event.setAbsoluteBq(bq);
    }

    /** The player gets no source from this mod this pass. */
    public void cancel() {
        event.setCanceled(true);
    }
}
