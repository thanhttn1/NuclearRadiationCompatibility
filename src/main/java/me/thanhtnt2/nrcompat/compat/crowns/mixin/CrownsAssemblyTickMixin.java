package me.thanhtnt2.nrcompat.compat.crowns.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import me.thanhtnt2.nrcompat.compat.crowns.CrownsBridge;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import net.minecraft.world.level.block.entity.BlockEntity;

@Pseudo
@Mixin(targets = "com.rae.crowns.content.nuclear.fuel_assembly.AssemblyBlockEntity", remap = false)
public abstract class CrownsAssemblyTickMixin {
    @Inject(method = "tick()V", at = @At("TAIL"), require = 0)
    private void nrc$reportActivity(CallbackInfo ci) {
        MixinLedger.hit("CrownsAssemblyTickMixin");
        try {
            CrownsBridge.INSTANCE.onAssemblyTick((BlockEntity) (Object) this);
        } catch (Throwable t) {
            CrownsBridge.INSTANCE.recordError(t);
        }
    }
}
