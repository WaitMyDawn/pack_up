package yagen.waitmydawn.pack_up.mixin.lootr.nbt;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.Container;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yagen.waitmydawn.pack_up.loot.LootCapture;
import yagen.waitmydawn.pack_up.loot.LootOrigin;
import yagen.waitmydawn.pack_up.loot.LootrStore;
import yagen.waitmydawn.pack_up.loot.Provenance;
import yagen.waitmydawn.pack_up.Platform;

import java.util.Map;
import java.util.UUID;

@Pseudo
@Mixin(targets = "noobanidus.mods.lootr.common.data.LootrSavedData", remap = false)
abstract class LootrPersistenceMixin implements LootrStore {
    @Shadow @Final private Map<UUID, ?> inventories;

    @Override
    public Map<UUID, ?> packUp$inventories() {
        return inventories;
    }

    @Inject(method = "load", at = @At("RETURN"))
    private static void packUp$restore(CompoundTag data, HolderLookup.Provider registries, CallbackInfoReturnable<Object> cir) {
        var inventories = ((LootrStore) cir.getReturnValue()).packUp$inventories();
        for (var tag : Platform.TAGS.list(data, "inventories")) {
            if (!(tag instanceof CompoundTag entry) || !entry.hasUUID("uuid")) continue;
            CompoundTag chest = Platform.TAGS.compound(entry, "chest");
            if (inventories.get(entry.getUUID("uuid")) instanceof Container inventory && inventory instanceof LootOrigin origin) {
                origin.packUp$origin().load(chest, registries.createSerializationContext(NbtOps.INSTANCE),
                        chest.getBoolean(Provenance.LEGACY_ELIGIBLE), () -> LootCapture.contents(inventory));
            }
        }
    }
}
