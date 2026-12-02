package me.thanhtnt2.nrcompat.compat.nuclearradiation.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import me.thanhtnt2.nrcompat.compat.nuclearradiation.NrOptimizations;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

@Pseudo
@Mixin(targets = "igentuman.nr.radiation.simulation.entity.MutationProcessor", remap = false)
public abstract class NrMutationThrottleMixin {
    // every call walks all mutation recipes, so most samples are skipped before that loop starts
    @Inject(method = "tryMutate(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;Ligentuman/nr/radiation/storage/EntityRadiationData;)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void nrc$throttle(ServerLevel level, LivingEntity entity, @Coerce Object data, CallbackInfo ci) {
        try {
            if (!NrOptimizations.INSTANCE.skipMutationCheck(level, entity)) return;
            MixinLedger.hit("NrMutationThrottleMixin");
            ci.cancel();
        } catch (Throwable t) {
            NrOptimizations.INSTANCE.recordError(t);
        }
    }
}
