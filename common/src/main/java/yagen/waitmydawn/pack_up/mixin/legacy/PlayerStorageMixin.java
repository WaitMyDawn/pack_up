package yagen.waitmydawn.pack_up.mixin.legacy;


import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;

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
    private void packUp$save(CompoundTag input, CallbackInfo ci) {
        input.put("pack_up_storage", StackData.writePages(packUp$storage.entries(), packUp$registries()));
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void packUp$load(CompoundTag input, CallbackInfo ci) {
        CompoundTag data = Platform.TAGS.compound(input, "pack_up_storage");
        if (!input.contains("pack_up_storage")) {
            data = Platform.TAGS.compound(Platform.TAGS.compound(input, "neoforge:attachments"), "pack_up:loot_data");
            if (data.isEmpty()) data = Platform.TAGS.compound(Platform.TAGS.compound(input, "ForgeCaps"), "pack_up:loot_data");
        }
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
