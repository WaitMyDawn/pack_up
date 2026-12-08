package yagen.waitmydawn.pack_up.mixin.legacy;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.pack_up.client.input.legacy.Controls;

@Mixin(KeyboardHandler.class)
abstract class WorldInputMixin {
    @Shadow @Final private Minecraft minecraft;

    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void packUp$handleWorldKey(long window, int key, int scan, int action, int modifiers, CallbackInfo ci) {
        // Older clients dispatch each physical key to one mapping, including the vanilla social key on P.
        if (window == minecraft.getWindow().getWindow() && action == GLFW.GLFW_PRESS
                && Controls.worldKey(minecraft, key, scan)) {
            ci.cancel();
        }
    }
}
