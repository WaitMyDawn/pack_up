package yagen.waitmydawn.pack_up.mixin.legacy;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yagen.waitmydawn.pack_up.client.input.legacy.Controls;

@Mixin(AbstractContainerScreen.class)
abstract class ContainerInputMixin {
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void packUp$handleKeys(int key, int scan, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (Controls.key((AbstractContainerScreen<?>) (Object) this, key, scan, modifiers)) cir.setReturnValue(true);
    }
}
