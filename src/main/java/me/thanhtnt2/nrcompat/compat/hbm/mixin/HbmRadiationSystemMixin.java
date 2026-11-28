package me.thanhtnt2.nrcompat.compat.hbm.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import me.thanhtnt2.nrcompat.compat.hbm.HbmRadiationTakeover;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

@Pseudo
@Mixin(targets = "com.hbm.handler.radiation.RadiationSystemNT", remap = false)
public abstract class HbmRadiationSystemMixin {
    @Inject(method = "getRadForCoord", at = @At("HEAD"), cancellable = true, require = 0)
    private static void nrc$read(ServerLevel level, BlockPos pos, CallbackInfoReturnable<Double> cir) {
        MixinLedger.hit("HbmRadiationSystemMixin");
        try {
            HbmRadiationTakeover takeover = HbmRadiationTakeover.INSTANCE;
            if (takeover.isActive()) cir.setReturnValue(takeover.get(level, pos));
        } catch (Throwable t) {
            HbmRadiationTakeover.INSTANCE.recordError(t);
        }
    }

    @Inject(method = "setRadForCoord", at = @At("HEAD"), cancellable = true, require = 0)
    private static void nrc$set(ServerLevel level, BlockPos pos, double amount, CallbackInfo ci) {
        try {
            HbmRadiationTakeover takeover = HbmRadiationTakeover.INSTANCE;
            if (!takeover.isActive()) return;
            takeover.set(level, pos, amount);
            ci.cancel();
        } catch (Throwable t) {
            HbmRadiationTakeover.INSTANCE.recordError(t);
        }
    }

    @Inject(method = "incrementRad", at = @At("HEAD"), cancellable = true, require = 0)
    private static void nrc$increment(ServerLevel level, BlockPos pos, double amount, double max, CallbackInfo ci) {
        try {
            HbmRadiationTakeover takeover = HbmRadiationTakeover.INSTANCE;
            if (!takeover.isActive()) return;
            takeover.increment(level, pos, amount, max);
            ci.cancel();
        } catch (Throwable t) {
            HbmRadiationTakeover.INSTANCE.recordError(t);
        }
    }

    @Inject(method = "decrementRad", at = @At("HEAD"), cancellable = true, require = 0)
    private static void nrc$decrement(ServerLevel level, BlockPos pos, double amount, CallbackInfo ci) {
        try {
            HbmRadiationTakeover takeover = HbmRadiationTakeover.INSTANCE;
            if (!takeover.isActive()) return;
            takeover.increment(level, pos, -amount, Double.MAX_VALUE);
            ci.cancel();
        } catch (Throwable t) {
            HbmRadiationTakeover.INSTANCE.recordError(t);
        }
    }

    // HBM's whole simulation runs here, skipping it is the CPU saving of NR_ONLY mode
    @Inject(method = "tickServer", at = @At("HEAD"), cancellable = true, require = 0)
    private static void nrc$skipSimulation(MinecraftServer server, CallbackInfo ci) {
        try {
            if (HbmRadiationTakeover.INSTANCE.isActive()) ci.cancel();
        } catch (Throwable t) {
            HbmRadiationTakeover.INSTANCE.recordError(t);
        }
    }
}
