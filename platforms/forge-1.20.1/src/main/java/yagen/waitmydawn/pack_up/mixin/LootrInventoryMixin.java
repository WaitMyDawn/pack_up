package yagen.waitmydawn.pack_up.mixin;


import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yagen.waitmydawn.pack_up.loot.LootOrigin;
import yagen.waitmydawn.pack_up.loot.Provenance;

@Pseudo
@Mixin(targets = "noobanidus.mods.lootr.data.SpecialChestInventory", remap = false)
abstract class LootrInventoryMixin implements LootOrigin {
    @Shadow private NonNullList<ItemStack> contents;
    @Unique private final Provenance packUp$loot = new Provenance();

    @Override
    public Provenance packUp$origin() {
        return packUp$loot;
    }

    @Inject(method = "writeItems", at = @At("RETURN"))
    private void packUp$save(CallbackInfoReturnable<CompoundTag> cir) {
        packUp$loot.save(cir.getReturnValue(), NbtOps.INSTANCE);
    }

    @Inject(method = "<init>(Lnoobanidus/mods/lootr/data/ChestData;Lnet/minecraft/nbt/CompoundTag;Ljava/lang/String;)V",
            at = @At("RETURN"))
    private void packUp$load(@Coerce Object info, CompoundTag data, String name, CallbackInfo ci) {
        packUp$loot.load(data, NbtOps.INSTANCE, data.getBoolean(Provenance.LEGACY_ELIGIBLE), () -> contents);
    }
}
