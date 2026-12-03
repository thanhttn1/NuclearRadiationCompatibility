package me.thanhtnt2.nrcompat.compat.burntadditions.mixin;

import me.thanhtnt2.nrcompat.compat.burntadditions.BurntAdditionsBridge;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {
        "net.pixelbank.burntadditions.block.SoulFireBlock",
        "net.pixelbank.burntadditions.block.FlamingTarBlock",
        "net.pixelbank.burntadditions.block.DevilFlamesBlock",
        "net.pixelbank.burntadditions.block.SoulFlamesGroundBlock"}, remap = false)
public abstract class BurntAdditionsFireMixin {
    @Inject(method = "tick(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/util/RandomSource;)V",
            at = @At("HEAD"), require = 0)
    private void nrc$liftFallout(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        try {
            BurntAdditionsBridge.INSTANCE.onFire(level, pos);
            MixinLedger.hit("BurntAdditionsFireMixin");
        } catch (Throwable t) {
            BurntAdditionsBridge.INSTANCE.recordError(t);
        }
    }
}
