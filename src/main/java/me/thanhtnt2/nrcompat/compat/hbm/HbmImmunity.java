package me.thanhtnt2.nrcompat.compat.hbm;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class HbmImmunity {
    private HbmImmunity() {}

    public static boolean suppressHbmDose(Entity entity) {
        if (HbmRadiationTakeover.INSTANCE.isActive()) return entity instanceof LivingEntity;
        return HbmRadiationBridge.INSTANCE.suppressesDose(entity);
    }
}
