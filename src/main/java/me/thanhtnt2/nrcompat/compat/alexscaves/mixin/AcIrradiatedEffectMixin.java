package me.thanhtnt2.nrcompat.compat.alexscaves.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import me.thanhtnt2.nrcompat.compat.alexscaves.AlexsCavesBridge;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import net.minecraft.world.entity.LivingEntity;

@Pseudo
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.potion.IrradiatedEffect", remap = false)
public abstract class AcIrradiatedEffectMixin {
    // the effect stays as a status marker, the damage and exhaustion come from Nuclear Radiation instead
    @Inject(method = "applyEffectTick", at = @At("HEAD"), cancellable = true, require = 0)
    private void nrc$skipOwnDamage(LivingEntity entity, int amplifier, CallbackInfoReturnable<Boolean> cir) {
        MixinLedger.hit("AcIrradiatedEffectMixin");
        try {
            if (AlexsCavesBridge.INSTANCE.nrOnly()) cir.setReturnValue(true);
        } catch (Throwable t) {
            AlexsCavesBridge.INSTANCE.recordError(t);
        }
    }
}
