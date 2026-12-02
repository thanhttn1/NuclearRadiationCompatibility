package me.thanhtnt2.nrcompat.compat.pollutantpump;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import me.thanhtnt2.nrcompat.compat.potr.PotrFallout;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.Reflect;
import me.thanhtnt2.nrcompat.core.module.GuardedModule;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;

public final class PumpBridge extends GuardedModule {
    public static final String ID = "pollutant_pump_bridge";
    public static final PumpBridge INSTANCE = new PumpBridge();
    private static final String MODID = "pollutantpumpreforgedunofficial";
    private static final String EVENT = "thanhttn1.pollutantpump.reforged.api.event.PumpPollutantSuckedEvent";

    private Method level;
    private Method pollutantPos;
    private Method destinationPos;
    private Method amount;
    private Method destination;
    private boolean listening;

    private PumpBridge() {
        super(ID, new String[] {MODID, "adpother", "nuclear_radiation"}, PotrFallout.ID);
    }

    @Override
    protected boolean configEnabled() {
        return Settings.pumpEnabled;
    }

    @Override
    protected Map<String, List<String>> knownVersions() {
        return Map.of(MODID, List.of("1."));
    }

    @SuppressWarnings("unchecked")
    @Override
    protected void probe() {
        Class<?> base = Reflect.cls(EVENT);
        level = Reflect.method(base, "getLevel");
        pollutantPos = Reflect.method(base, "getPollutantPos");
        destinationPos = Reflect.method(base, "getDestinationPos");
        amount = Reflect.method(base, "getAmount");
        destination = Reflect.method(base, "getDestination");
        if (listening) return;
        NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, (Class<Event>) Reflect.cls(EVENT + "$Post"), this::onSucked);
        listening = true;
    }

    private void onSucked(Event event) {
        if (!isActive() || !PotrFallout.INSTANCE.isActive()) return;
        try {
            ServerLevel serverLevel = (ServerLevel) level.invoke(event);
            BlockPos from = (BlockPos) pollutantPos.invoke(event);
            boolean openAir = "OPEN_AIR".equals(((Enum<?>) destination.invoke(event)).name());
            BlockPos to = openAir && Settings.pumpMoveOpenAir ? (BlockPos) destinationPos.invoke(event) : null;
            PotrFallout.INSTANCE.scrub(serverLevel, from, ((Number) amount.invoke(event)).intValue() * Settings.pumpScrubPerUnit, to);
        } catch (ReflectiveOperationException | RuntimeException e) {
            recordError(e);
        }
    }
}
