package me.thanhtnt2.nrcompat.compat.mekanism.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import me.thanhtnt2.nrcompat.compat.mekanism.MekanismBridge;

@Pseudo
@Mixin(targets = "mekanism.common.lib.radiation.capability.RadiationEntity", remap = false)
public abstract class MekRadiationEntityMixin {
    // the dose is already fed from Nuclear Radiation, letting Mekanism hurt as well would count it twice
    @Inject(method = "update", at = @At("HEAD"), cancellable = true, require = 0)
    private void nrc$noSecondDamage(CallbackInfo ci) {
        MixinLedger.hit("MekRadiationEntityMixin");
        try {
            if (MekanismBridge.INSTANCE.blocksMekanismDamage()) ci.cancel();
        } catch (Throwable ignored) {
            // Mekanism keeps its own damage
        }
    }
}
