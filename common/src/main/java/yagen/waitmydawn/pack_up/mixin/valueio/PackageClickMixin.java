package yagen.waitmydawn.pack_up.mixin.valueio;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.pack_up.menu.LootMenu;

@Mixin(AbstractContainerMenu.class)
abstract class PackageClickMixin {
    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void packUp$protectPackageSlot(int slot, int button, ContainerInput action, Player player, CallbackInfo ci) {
        if ((Object) this instanceof LootMenu loot && loot.blocksClick(player, slot, action == ContainerInput.SWAP ? button : -1)) {
            ci.cancel();
        }
    }
}
