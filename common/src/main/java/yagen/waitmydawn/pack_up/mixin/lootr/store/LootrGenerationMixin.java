package yagen.waitmydawn.pack_up.mixin.lootr.store;


import net.minecraft.world.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yagen.waitmydawn.pack_up.loot.LootCapture;
import yagen.waitmydawn.pack_up.loot.LootOrigin;

@Pseudo
@Mixin(targets = "noobanidus.mods.lootr.common.data.LootrInventoryStore", remap = false)
abstract class LootrGenerationMixin {
    @Inject(method = {"createInventory", "createInventoryRaw"}, at = @At("RETURN"))
    private void packUp$acceptGeneratedInventory(CallbackInfoReturnable<Object> cir) {
        if (cir.getReturnValue() instanceof Container inventory && inventory instanceof LootOrigin source) {
            source.packUp$origin().generated(LootCapture.contents(inventory));
        }
    }
}
