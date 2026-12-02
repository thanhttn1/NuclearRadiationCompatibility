package me.thanhtnt2.nrcompat.compat.potr.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import me.thanhtnt2.nrcompat.compat.potr.PotrFallout;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import net.minecraft.world.item.ItemStack;

@Pseudo
@Mixin(targets = "igentuman.nr.api.shielding.ArmorProtectionRegistry", remap = false)
public abstract class PotrRespiratorMixin {
    // NR only sees the item, so a respirator whose filter is used up must be hidden from it here
    @Inject(method = "get(Lnet/minecraft/world/item/ItemStack;)Ligentuman/nr/api/shielding/ArmorProtectionRegistry$Protection;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void nrc$denySpentFilter(ItemStack stack, CallbackInfoReturnable<Object> cir) {
        PotrFallout potr = PotrFallout.INSTANCE;
        if (!potr.respiratorBlocked(stack)) return;
        Object none = potr.noProtection();
        if (none == null) return;
        MixinLedger.hit("PotrRespiratorMixin");
        cir.setReturnValue(none);
    }
}
