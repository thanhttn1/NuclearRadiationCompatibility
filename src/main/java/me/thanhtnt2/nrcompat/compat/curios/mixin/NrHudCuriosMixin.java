package me.thanhtnt2.nrcompat.compat.curios.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import me.thanhtnt2.nrcompat.compat.curios.CuriosAccess;
import me.thanhtnt2.nrcompat.core.config.Settings;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import net.minecraft.world.entity.player.Player;

@Pseudo
@Mixin(targets = "igentuman.nr.client.RadiationHudLayer", remap = false)
public abstract class NrHudCuriosMixin {
    @Inject(method = "isHeld", at = @At("RETURN"), cancellable = true, require = 0)
    private void nrc$geigerInCurios(Player player, Class<?> itemClass, CallbackInfoReturnable<Boolean> cir) {
        widen(player, itemClass, cir);
    }

    @Inject(method = "hasInInventory", at = @At("RETURN"), cancellable = true, require = 0)
    private void nrc$dosimeterInCurios(Player player, Class<?> itemClass, CallbackInfoReturnable<Boolean> cir) {
        widen(player, itemClass, cir);
    }

    private static void widen(Player player, Class<?> itemClass, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || !Settings.curiosEnabled) return;
        try {
            if (!CuriosAccess.hasEquippedCached(player, itemClass)) return;
            MixinLedger.hit("NrHudCuriosMixin");
            cir.setReturnValue(Boolean.TRUE);
        } catch (Throwable t) {
            // fail open: the HUD keeps its own answer
        }
    }
}
