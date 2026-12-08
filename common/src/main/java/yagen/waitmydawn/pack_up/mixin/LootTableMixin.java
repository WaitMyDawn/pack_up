package yagen.waitmydawn.pack_up.mixin;

import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.pack_up.loot.LootCapture;
import yagen.waitmydawn.pack_up.loot.LootOrigin;

@Mixin(LootTable.class)
abstract class LootTableMixin {
    @Inject(method = "fill", at = @At("RETURN"))
    private void packUp$recordGeneratedContents(Container source, LootParams params, long seed, CallbackInfo ci) {
        if (source instanceof RandomizableContainerBlockEntity block && source instanceof LootOrigin origin) {
            origin.packUp$origin().generated(LootCapture.contents(source));
            block.setChanged();
        }
    }
}
