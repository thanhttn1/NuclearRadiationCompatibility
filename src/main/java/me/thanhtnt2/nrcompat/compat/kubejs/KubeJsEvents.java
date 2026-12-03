package me.thanhtnt2.nrcompat.compat.kubejs;

import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import me.thanhtnt2.nrcompat.api.event.ForeignSourceBridgeEvent;
import me.thanhtnt2.nrcompat.api.event.NuclearDetonationEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

@EventBusSubscriber(modid = NuclearRadiationCompatibility.MODID)
public final class KubeJsEvents {
    private KubeJsEvents() {}

    @SubscribeEvent
    public static void onDetonation(NuclearDetonationEvent event) {
        NrcScripting.INSTANCE.fireDetonation(event);
    }

    @SubscribeEvent
    public static void onForeignSource(ForeignSourceBridgeEvent event) {
        NrcScripting.INSTANCE.fireForeignSource(event);
    }
}
