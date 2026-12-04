package me.thanhtnt2.nrcompat.compat.gregtech.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import me.thanhtnt2.nrcompat.compat.gregtech.GregTechBridge;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import net.minecraft.world.item.ItemStack;

@Pseudo
@Mixin(targets = "com.gregtechceu.gtceu.api.material.material.properties.HazardProperty", remap = false)
public abstract class GtHazardMixin {
    @Inject(method = "getValidHazardMaterial", at = @At("RETURN"), cancellable = true, require = 0)
    private static void nrc$handOverRadiation(ItemStack stack, CallbackInfoReturnable<Object> cir) {
        try {
            Object current = cir.getReturnValue();
            Object replacement = GregTechBridge.INSTANCE.hideRadioactive(current);
            if (replacement == current) return;
            MixinLedger.hit("GtHazardMixin");
            cir.setReturnValue(replacement);
        } catch (Throwable t) {
            // fail open: on any error GregTech keeps its own behaviour
            GregTechBridge.INSTANCE.recordError(t);
        }
    }
}
