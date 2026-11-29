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
@Mixin(targets = "igentuman.nr.recipe.MutationRecipe", remap = false)
public abstract class NrMutationThrottleMixin {
    // each check serialises the entity to NBT, so most calls are answered with "no match"
    @Inject(method = "matchesEntity(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void nrc$throttle(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        MixinLedger.hit("NrMutationThrottleMixin");
        try {
            if (NrOptimizations.INSTANCE.skipMutationCheck(entity)) cir.setReturnValue(Boolean.FALSE);
        } catch (Throwable ignored) {
            // NR keeps its own check
        }
    }
}
