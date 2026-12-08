package yagen.waitmydawn.pack_up.compat.lootr;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import yagen.waitmydawn.pack_up.loot.LootCapture;
import yagen.waitmydawn.pack_up.loot.LootOrigin;
import yagen.waitmydawn.pack_up.loot.LootrStore;
import yagen.waitmydawn.pack_up.loot.Provenance;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class LootrEligibilityCodec implements Codec<Object> {
    private static final Codec<List<String>> LEGACY_IDS = Codec.STRING.listOf();
    private static final Codec<Map<String, List<ItemStack>>> SNAPSHOTS = Codec.unboundedMap(Codec.STRING, Provenance.STACKS);
    private final Codec<Object> original;

    @SuppressWarnings("unchecked")
    public LootrEligibilityCodec(Codec<?> original) {
        this.original = (Codec<Object>) original;
    }

    @Override
    public <T> DataResult<T> encode(Object input, DynamicOps<T> ops, T prefix) {
        Map<String, List<ItemStack>> snapshots = new LinkedHashMap<>();
        ((LootrStore) input).packUp$inventories().forEach((id, inventory) -> {
            if (inventory instanceof LootOrigin origin && origin.packUp$origin().active()) {
                snapshots.put(id.toString(), origin.packUp$origin().snapshot());
            }
        });
        var encoded = original.encode(input, ops, prefix);
        if (snapshots.isEmpty()) return encoded;
        return encoded.flatMap(value -> SNAPSHOTS.encodeStart(ops, snapshots).flatMap(data ->
                ops.mergeToMap(value, ops.createString(Provenance.SNAPSHOT), data)));
    }

    @Override
    public <T> DataResult<Pair<Object, T>> decode(DynamicOps<T> ops, T input) {
        return original.decode(ops, input).map(decoded -> {
            var inventories = ((LootrStore) decoded.getFirst()).packUp$inventories();
            var snapshots = ops.get(input, Provenance.SNAPSHOT).flatMap(value -> SNAPSHOTS.parse(ops, value)).result().orElse(Map.of());
            var legacy = new java.util.HashSet<>(ops.get(input, Provenance.LEGACY_ELIGIBLE)
                    .flatMap(value -> LEGACY_IDS.parse(ops, value)).result().orElse(List.of()));
            inventories.forEach((id, inventory) -> {
                if (!(inventory instanceof Container container && inventory instanceof LootOrigin origin)) return;
                var snapshot = snapshots.get(id.toString());
                if (snapshot != null) origin.packUp$origin().generated(snapshot);
                else if (legacy.contains(id.toString())) origin.packUp$origin().generated(LootCapture.contents(container));
            });
            return decoded;
        });
    }
}
