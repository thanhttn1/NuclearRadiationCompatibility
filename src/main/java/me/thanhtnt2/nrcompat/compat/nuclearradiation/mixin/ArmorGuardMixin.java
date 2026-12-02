package me.thanhtnt2.nrcompat.compat.nuclearradiation.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import me.thanhtnt2.nrcompat.core.nr.ArmorGuards;
import net.minecraft.world.item.ItemStack;

@Pseudo
@Mixin(targets = "igentuman.nr.api.shielding.ArmorProtectionRegistry", remap = false)
public abstract class ArmorGuardMixin {
    // NR only sees the item, so gear whose filter or charge is used up has to be hidden from it here
    @Inject(method = "get(Lnet/minecraft/world/item/ItemStack;)Ligentuman/nr/api/shielding/ArmorProtectionRegistry$Protection;",
            at = @At("HEAD"), cancellable = true, require = 0)
    private static void nrc$denySpentGear(ItemStack stack, CallbackInfoReturnable<Object> cir) {
        if (!ArmorGuards.blocked(stack)) return;
        Object none = ArmorGuards.none();
        if (none == null) return;
        MixinLedger.hit("ArmorGuardMixin");
        cir.setReturnValue(none);
    }
}
