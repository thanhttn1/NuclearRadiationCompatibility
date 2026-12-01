package me.thanhtnt2.nrcompat.compat.potr.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import me.thanhtnt2.nrcompat.compat.potr.PotrFallout;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

@Mixin(value = AbstractFurnaceBlockEntity.class, remap = false)
public abstract class FalloutFurnaceMixin {
    @Inject(method = "serverTick", at = @At("TAIL"), require = 0)
    private static void nrc$releaseDust(Level level, BlockPos pos, BlockState state, AbstractFurnaceBlockEntity furnace, CallbackInfo ci) {
        try {
            PotrFallout.INSTANCE.onFurnace(level, pos, state, furnace);
            MixinLedger.hit("FalloutFurnaceMixin");
        } catch (Throwable t) {
            PotrFallout.INSTANCE.recordError(t);
        }
    }
}
