package yagen.waitmydawn.pack_up.mixin.valueio;


import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.pack_up.loot.LootCapture;
import yagen.waitmydawn.pack_up.loot.LootOrigin;
import yagen.waitmydawn.pack_up.loot.Provenance;

import java.util.List;

@Mixin(BlockEntity.class)
abstract class BlockLootMixin implements LootOrigin {
    @Unique private Provenance packUp$loot;

    @Override
    public Provenance packUp$origin() {
        if (packUp$loot == null) packUp$loot = new Provenance();
        return packUp$loot;
    }

    @Inject(method = "saveWithoutMetadata(Lnet/minecraft/world/level/storage/ValueOutput;)V", at = @At("TAIL"))
    private void packUp$write(ValueOutput output, CallbackInfo ci) {
        if (packUp$loot != null && packUp$loot.active()) {
            output.store(Provenance.SNAPSHOT, Provenance.STACKS, packUp$loot.snapshot());
        }
    }

    @Inject(method = "loadWithComponents", at = @At("TAIL"))
    private void packUp$read(ValueInput input, CallbackInfo ci) {
        if ((Object) this instanceof RandomizableContainerBlockEntity source) {
            var snapshot = input.read(Provenance.SNAPSHOT, Provenance.STACKS);
            boolean legacy = input.getBooleanOr(Provenance.LEGACY_ELIGIBLE, false);
            if (packUp$loot != null || legacy || snapshot.isPresent()) {
                packUp$origin().generated(snapshot.orElseGet(() -> legacy ? LootCapture.contents(source) : List.of()));
            }
        }
    }
}
