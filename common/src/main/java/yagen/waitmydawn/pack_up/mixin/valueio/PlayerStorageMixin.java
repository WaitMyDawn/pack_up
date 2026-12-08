package yagen.waitmydawn.pack_up.mixin.valueio;


import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.pack_up.Platform;
import yagen.waitmydawn.pack_up.storage.Pages;
import yagen.waitmydawn.pack_up.storage.PlayerStorage;
import yagen.waitmydawn.pack_up.storage.StackData;

@Mixin(ServerPlayer.class)
abstract class PlayerStorageMixin implements PlayerStorage {
    @Unique private Pages packUp$storage = new Pages();

    @Override
    public Pages packUp$pages() {
        return packUp$storage;
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void packUp$save(ValueOutput input, CallbackInfo ci) {
        input.store("pack_up_storage", CompoundTag.CODEC, StackData.writePages(packUp$storage.entries(), packUp$registries()));
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void packUp$load(ValueInput input, CallbackInfo ci) {
        CompoundTag data = input.read("pack_up_storage", CompoundTag.CODEC)
                .orElseGet(() -> Platform.TAGS.compound(input.read("neoforge:attachments", CompoundTag.CODEC)
                        .orElseGet(CompoundTag::new), "pack_up:loot_data"));
        packUp$storage = StackData.readPages(data, packUp$registries());
    }

    @Inject(method = "restoreFrom", at = @At("TAIL"))
    private void packUp$restore(ServerPlayer previous, boolean alive, CallbackInfo ci) {
        packUp$storage = ((PlayerStorage) previous).packUp$pages();
    }

    @Unique
    private RegistryAccess packUp$registries() {
        return ((ServerPlayer) (Object) this).level().registryAccess();
    }
}
