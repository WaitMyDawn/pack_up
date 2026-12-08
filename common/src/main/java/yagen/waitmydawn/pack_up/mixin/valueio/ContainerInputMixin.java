package yagen.waitmydawn.pack_up.mixin.valueio;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yagen.waitmydawn.pack_up.client.input.event.Controls;

@Mixin(AbstractContainerScreen.class)
abstract class ContainerInputMixin {
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void packUp$handleKeys(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (Controls.key((AbstractContainerScreen<?>) (Object) this, event)) cir.setReturnValue(true);
    }
}
