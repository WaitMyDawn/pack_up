package yagen.waitmydawn.pack_up.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import yagen.waitmydawn.pack_up.client.ReturnHighlight;

@Mixin(AbstractContainerScreen.class)
abstract class LootHoverMixin {
    @Shadow @Final protected AbstractContainerMenu menu;
    @Shadow protected Slot hoveredSlot;

    // Forge adds the overload with a highlight color outside the vanilla mappings.
    @Redirect(method = "render", at = @At(value = "INVOKE", remap = false, target =
            "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderSlotHighlight(Lnet/minecraft/client/gui/GuiGraphics;IIII)V"))
    private void packUp$replaceHover(GuiGraphics graphics, int x, int y, int depth, int color) {
        if (!ReturnHighlight.replacesVanilla(menu, hoveredSlot)) {
            AbstractContainerScreen.renderSlotHighlight(graphics, x, y, depth, color);
        }
    }
}
