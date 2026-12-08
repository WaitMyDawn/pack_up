package yagen.waitmydawn.pack_up.mixin.legacy;


import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.core.HolderLookup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yagen.waitmydawn.pack_up.loot.LootCapture;
import yagen.waitmydawn.pack_up.loot.LootOrigin;
import yagen.waitmydawn.pack_up.loot.Provenance;

@Mixin(BlockEntity.class)
abstract class BlockLootMixin implements LootOrigin {
    @Unique private Provenance packUp$loot;

    @Override
    public Provenance packUp$origin() {
        if (packUp$loot == null) packUp$loot = new Provenance();
        return packUp$loot;
    }

    @Inject(method = "saveWithoutMetadata", at = @At("RETURN"))
    private void packUp$write(HolderLookup.Provider registries, CallbackInfoReturnable<CompoundTag> cir) {
        if (packUp$loot != null && packUp$loot.active()) {
            packUp$loot.save(cir.getReturnValue(), registries.createSerializationContext(NbtOps.INSTANCE));
        }
    }

    @Inject(method = "loadWithComponents", at = @At("TAIL"))
    private void packUp$read(CompoundTag input, HolderLookup.Provider registries, CallbackInfo ci) {
        boolean legacy = input.getBoolean(Provenance.LEGACY_ELIGIBLE);
        if ((packUp$loot != null || legacy || input.contains(Provenance.SNAPSHOT))
                && (Object) this instanceof RandomizableContainerBlockEntity source) {
            packUp$origin().load(input, registries.createSerializationContext(NbtOps.INSTANCE), legacy,
                    () -> LootCapture.contents(source));
        }
    }
}
