package yagen.waitmydawn.pack_up.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yagen.waitmydawn.pack_up.loot.LootCapture;
import yagen.waitmydawn.pack_up.loot.LootOrigin;
import yagen.waitmydawn.pack_up.loot.Provenance;

@Mixin(BlockEntity.class)
abstract class LegacyBlockLootMixin implements LootOrigin {
    @Unique private Provenance packUp$loot;

    @Override
    public Provenance packUp$origin() {
        if (packUp$loot == null) packUp$loot = new Provenance();
        return packUp$loot;
    }

    @Inject(method = "loadStatic", at = @At("RETURN"))
    private static void packUp$read(BlockPos pos, BlockState state, CompoundTag input,
                                    CallbackInfoReturnable<BlockEntity> cir) {
        boolean legacy = input.getBoolean(Provenance.LEGACY_ELIGIBLE);
        if ((legacy || input.contains(Provenance.SNAPSHOT))
                && cir.getReturnValue() instanceof RandomizableContainerBlockEntity source && source instanceof LootOrigin origin) {
            origin.packUp$origin().load(input, NbtOps.INSTANCE, legacy, () -> LootCapture.contents(source));
        }
    }

    @Inject(method = "saveWithoutMetadata", at = @At("RETURN"))
    private void packUp$write(CallbackInfoReturnable<CompoundTag> cir) {
        if (packUp$loot != null) packUp$loot.save(cir.getReturnValue(), NbtOps.INSTANCE);
    }

}
