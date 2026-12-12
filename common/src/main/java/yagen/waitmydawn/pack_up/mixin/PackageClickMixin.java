package yagen.waitmydawn.pack_up.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.pack_up.menu.LootMenu;

@Mixin(AbstractContainerMenu.class)
abstract class PackageClickMixin {
    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void packUp$protectPackageSlot(int slot, int button, ClickType action, Player player, CallbackInfo ci) {
        if ((Object) this instanceof LootMenu loot && loot.blocksClick(player, slot, action == ClickType.SWAP ? button : -1)) {
            ci.cancel();
        }
    }
}
