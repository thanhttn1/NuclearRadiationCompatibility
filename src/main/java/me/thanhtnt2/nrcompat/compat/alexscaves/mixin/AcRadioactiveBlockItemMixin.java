package me.thanhtnt2.nrcompat.compat.alexscaves.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import me.thanhtnt2.nrcompat.compat.alexscaves.AlexsCavesBridge;
import me.thanhtnt2.nrcompat.core.guard.MixinLedger;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

@Pseudo
@Mixin(targets = "com.github.alexmodguy.alexscaves.server.item.RadioactiveBlockItem", remap = false)
public abstract class AcRadioactiveBlockItemMixin {
    // the random effect roll is replaced by the Nuclear Radiation binding of the item
    @Inject(method = "inventoryTick", at = @At("HEAD"), cancellable = true, require = 0)
    private void nrc$skipRandomRoll(ItemStack stack, Level level, Entity entity, int slot, boolean held, CallbackInfo ci) {
        MixinLedger.hit("AcRadioactiveBlockItemMixin");
        try {
            if (AlexsCavesBridge.INSTANCE.nrOnly()) ci.cancel();
        } catch (Throwable t) {
            AlexsCavesBridge.INSTANCE.recordError(t);
        }
    }
}
