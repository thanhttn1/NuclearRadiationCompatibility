package me.thanhtnt2.nrcompat.compat.sqnuclear.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import me.thanhtnt2.nrcompat.compat.sqnuclear.SqNuclearBridge;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

@Pseudo
@Mixin(targets = "com.sqc.nuclearsq.radiation.RadiationSickness", remap = false)
public abstract class SqSicknessMixin {
    // the dose is already fed to Nuclear Radiation, a second sickness from SQ-Nuclear would count it twice
    @Inject(method = "tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;DJ)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void nrc$skipSickness(ServerLevel level, LivingEntity entity, double doseSv, long now, CallbackInfo ci) {
        try {
            if (!SqNuclearBridge.INSTANCE.suppressesSickness(entity)) return;
            MixinLedger.hit("SqSicknessMixin");
            ci.cancel();
        } catch (Throwable t) {
            SqNuclearBridge.INSTANCE.recordError(t);
        }
    }
}
