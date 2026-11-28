package me.thanhtnt2.nrcompat.compat.hbm.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import me.thanhtnt2.nrcompat.compat.hbm.HbmImmunity;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import net.minecraft.world.entity.Entity;

@Pseudo
@Mixin(targets = "com.hbm.util.ContaminationUtil", remap = false)
public abstract class HbmRadImmuneMixin {
    // HBM asks isRadImmune before every radiation dose, one early return covers chunks, items and fire
    @Inject(method = "isRadImmune", at = @At("HEAD"), cancellable = true, require = 0)
    private static void nrc$nrAppliesDose(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        MixinLedger.hit("HbmRadImmuneMixin");
        try {
            if (HbmImmunity.suppressHbmDose(entity)) cir.setReturnValue(Boolean.TRUE);
        } catch (Throwable ignored) {
            // a failing check must never break HBM
        }
    }
}
