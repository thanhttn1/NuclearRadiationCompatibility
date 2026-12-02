package me.thanhtnt2.nrcompat.compat.nuclearradiation.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import me.thanhtnt2.nrcompat.compat.nuclearradiation.NrOptimizations;

@Pseudo
@Mixin(targets = "igentuman.nr.radiation.simulation.entity.EntityDoseProcessor", remap = false)
public abstract class NrNearbyRadiusCapMixin {
    @ModifyArg(method = "computeNearbyEntities(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;DDLigentuman/nr/api/shielding/ArmorProtectionRegistry$Protection;J)"
            + "Ligentuman/nr/radiation/simulation/entity/EntityDoseProcessor$Dose;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(D)Lnet/minecraft/world/phys/AABB;", remap = true),
            index = 0, require = 0, remap = false)
    private static double nrc$capRadius(double radius) {
        try {
            double capped = NrOptimizations.INSTANCE.cappedRadius(radius);
            if (capped < radius) MixinLedger.hit("NrNearbyRadiusCapMixin");
            return capped;
        } catch (Throwable t) {
            NrOptimizations.INSTANCE.recordError(t);
            return radius;
        }
    }
}
