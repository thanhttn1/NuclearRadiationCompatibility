package me.thanhtnt2.nrcompat.compat.potr.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import me.thanhtnt2.nrcompat.compat.potr.PotrFallout;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;

@Mixin(value = FireBlock.class, remap = false)
public abstract class FalloutFireMixin {
    @Inject(method = "tick", at = @At("HEAD"), require = 0)
    private void nrc$liftFallout(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo ci) {
        try {
            PotrFallout.INSTANCE.onFire(level, pos);
            MixinLedger.hit("FalloutFireMixin");
        } catch (Throwable t) {
            PotrFallout.INSTANCE.recordError(t);
        }
    }
}
