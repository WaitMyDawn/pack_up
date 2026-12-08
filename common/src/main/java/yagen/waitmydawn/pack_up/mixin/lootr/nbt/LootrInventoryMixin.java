package yagen.waitmydawn.pack_up.mixin.lootr.nbt;


import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yagen.waitmydawn.pack_up.loot.LootOrigin;
import yagen.waitmydawn.pack_up.loot.Provenance;

@Pseudo
@Mixin(targets = "noobanidus.mods.lootr.common.data.LootrInventory", remap = false)
abstract class LootrInventoryMixin implements LootOrigin {
    @Unique private final Provenance packUp$loot = new Provenance();

    @Override
    public Provenance packUp$origin() {
        return packUp$loot;
    }

    @Inject(method = "saveToTag", at = @At("RETURN"))
    private void packUp$save(HolderLookup.Provider registries, CallbackInfoReturnable<CompoundTag> cir) {
        packUp$loot.save(cir.getReturnValue(), registries.createSerializationContext(NbtOps.INSTANCE));
    }
}
