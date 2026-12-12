package yagen.waitmydawn.pack_up.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.storage.Pages;

@Mixin(AbstractContainerMenu.class)
abstract class LootSlotClickMixin {
    @Inject(method = "tryItemClickBehaviourOverride", at = @At("HEAD"), cancellable = true)
    private void packUp$useSlotRules(Player player, ClickAction action, Slot slot, ItemStack clicked, ItemStack carried,
                                      CallbackInfoReturnable<Boolean> cir) {
        // Item-specific click handlers can mutate components or bypass the slot's admission check.
        if ((Object) this instanceof LootMenu && slot.index < Pages.SIZE) cir.setReturnValue(false);
    }
}
