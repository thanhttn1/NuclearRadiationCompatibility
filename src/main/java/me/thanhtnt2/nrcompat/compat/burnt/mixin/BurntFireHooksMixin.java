package me.thanhtnt2.nrcompat.compat.burnt.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import me.thanhtnt2.nrcompat.compat.burnt.BurntBridge;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;

@Pseudo
@Mixin(targets = "net.pixelbank.burnt.compat.AdPotherBridge", remap = false)
public abstract class BurntFireHooksMixin {
    // Burnt already tells AdPother about smouldering blocks, the same moment is used to stir up ground fallout
    @Inject(method = "onSmolderingTick(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V",
            at = @At("HEAD"), require = 0)
    private static void nrc$smoulder(LevelAccessor level, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (!BurntBridge.INSTANCE.onSmoulder(level, pos)) return;
        MixinLedger.hit("BurntFireHooksMixin");
    }

    @Inject(method = "onBlockIgnited(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V",
            at = @At("HEAD"), require = 0)
    private static void nrc$ignite(LevelAccessor level, BlockPos pos, BlockState state, CallbackInfo ci) {
        if (!BurntBridge.INSTANCE.onIgnite(level, pos)) return;
        MixinLedger.hit("BurntFireHooksMixin");
    }
}
