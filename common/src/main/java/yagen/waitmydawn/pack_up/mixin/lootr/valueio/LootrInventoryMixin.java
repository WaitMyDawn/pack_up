package yagen.waitmydawn.pack_up.mixin.lootr.valueio;


import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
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
}
