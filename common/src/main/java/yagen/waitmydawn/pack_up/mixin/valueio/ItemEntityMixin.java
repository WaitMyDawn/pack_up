package yagen.waitmydawn.pack_up.mixin.valueio;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yagen.waitmydawn.pack_up.storage.LootPackage;

@Mixin(ItemEntity.class)
abstract class ItemEntityMixin {
    @Shadow public abstract ItemStack getItem();

    @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
    private void packUp$protectDroppedPackage(ServerLevel level, DamageSource source, float amount,
                                            CallbackInfoReturnable<Boolean> result) {
        if (LootPackage.resistsDropDamage(getItem(), source)) result.setReturnValue(false);
    }
}
