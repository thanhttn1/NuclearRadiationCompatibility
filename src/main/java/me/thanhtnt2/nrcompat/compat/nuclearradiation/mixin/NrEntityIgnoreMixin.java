package me.thanhtnt2.nrcompat.compat.nuclearradiation.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import me.thanhtnt2.nrcompat.compat.nuclearradiation.NrOptimizations;
import net.minecraft.world.entity.LivingEntity;

@Pseudo
@Mixin(targets = "igentuman.nr.radiation.simulation.entity.EntityIgnoreFilter", remap = false)
public abstract class NrEntityIgnoreMixin {
    @Inject(method = "shouldSkip", at = @At("HEAD"), cancellable = true, require = 0)
    private static void nrc$skipConfigured(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        try {
            if (!NrOptimizations.INSTANCE.skipEntity(entity)) return;
            MixinLedger.hit("NrEntityIgnoreMixin");
            cir.setReturnValue(Boolean.TRUE);
        } catch (Throwable t) {
            NrOptimizations.INSTANCE.recordError(t);
        }
    }
}
