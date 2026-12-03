package me.thanhtnt2.nrcompat.compat.nukes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import me.thanhtnt2.nrcompat.compat.nukes.NukeOrigin;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;

@Pseudo
@Mixin(targets = "com.lorez.nuke_bay.neoforge.files.entity.bullet.TinyNuke", remap = false)
public abstract class NukeBayBoomMixin {
    // boom() adds the Alex's Caves explosion entity, which joins the level before this method returns
    @Inject(method = "boom", at = @At("HEAD"), require = 0)
    private void nrc$markOrigin(CallbackInfo ci) {
        MixinLedger.hit("NukeBayBoomMixin");
        NukeOrigin.mark(NukeOrigin.NUKE_BAY);
    }

    @Inject(method = "boom", at = @At("RETURN"), require = 0)
    private void nrc$clearOrigin(CallbackInfo ci) {
        NukeOrigin.clear();
    }
}
