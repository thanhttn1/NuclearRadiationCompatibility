package me.thanhtnt2.nrcompat.compat.detonation;

import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import me.thanhtnt2.nrcompat.api.tag.NrcTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

@EventBusSubscriber(modid = NuclearRadiationCompatibility.MODID)
public final class DetonationEvents {
    private DetonationEvents() {}

    // a detonation entity that was merely loaded from disk went off already, only fresh ones count
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk()) return;
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        Entity entity = event.getEntity();
        if (!entity.getType().is(NrcTags.EntityTypes.NUCLEAR_EXPLOSIONS)) return;
        DetonationBridge.INSTANCE.onExplosionEntity(entity, level);
    }
}
