package yagen.waitmydawn.pack_up.mixin.lootr.store;

import com.mojang.serialization.Codec;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import yagen.waitmydawn.pack_up.compat.lootr.LootrEligibilityCodec;
import yagen.waitmydawn.pack_up.loot.LootrStore;

import java.util.Map;
import java.util.UUID;

@Pseudo
@Mixin(targets = "noobanidus.mods.lootr.common.data.LootrInventoryStore", remap = false)
abstract class LootrPersistenceMixin implements LootrStore {
    @Shadow @Final @Mutable private static Codec<?> CODEC;
    @Shadow @Final private Map<UUID, ?> inventories;

    @Override
    public Map<UUID, ?> packUp$inventories() {
        return inventories;
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void packUp$attachEligibility(CallbackInfo ci) {
        CODEC = new LootrEligibilityCodec(CODEC);
    }
}
