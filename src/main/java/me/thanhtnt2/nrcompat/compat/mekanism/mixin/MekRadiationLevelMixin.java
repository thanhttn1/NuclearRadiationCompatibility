package me.thanhtnt2.nrcompat.compat.mekanism.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import me.thanhtnt2.nrcompat.compat.mekanism.MekanismBridge;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import net.minecraft.world.entity.Entity;

@Pseudo
@Mixin(targets = "mekanism.common.lib.radiation.RadiationManager", remap = false)
public abstract class MekRadiationLevelMixin {
    @Inject(method = "getRadiationLevel(Lnet/minecraft/world/entity/Entity;)D", at = @At("RETURN"), cancellable = true, require = 0)
    private void nrc$level(Entity entity, CallbackInfoReturnable<Double> cir) {
        MixinLedger.hit("MekRadiationLevelMixin");
        try {
            double nrLevel = MekanismBridge.INSTANCE.nrLevel(entity);
            if (nrLevel > cir.getReturnValue()) cir.setReturnValue(nrLevel);
        } catch (Throwable ignored) {
            // Mekanism keeps its own value
        }
    }

    @Inject(method = "getRadiationLevelAndMaxMagnitude(Lnet/minecraft/world/entity/Entity;)Lmekanism/common/lib/radiation/LevelAndMaxMagnitude;",
            at = @At("RETURN"), cancellable = true, require = 0)
    private void nrc$levelAndMagnitude(Entity entity, CallbackInfoReturnable<Object> cir) {
        try {
            double nrLevel = MekanismBridge.INSTANCE.nrLevel(entity);
            cir.setReturnValue(MekanismBridge.INSTANCE.raise(cir.getReturnValue(), nrLevel));
        } catch (Throwable ignored) {
            // Mekanism keeps its own value
        }
    }
}
