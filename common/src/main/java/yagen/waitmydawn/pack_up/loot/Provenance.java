package yagen.waitmydawn.pack_up.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import yagen.waitmydawn.pack_up.storage.StackData;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class Provenance {
    public static final String SNAPSHOT = "pack_up_snapshot";
    public static final String LEGACY_ELIGIBLE = "pack_up_eligible";
    public static final Codec<List<ItemStack>> STACKS = ItemStack.CODEC.listOf();
    private final List<ItemStack> allowance = new ArrayList<>();

    public void generated(List<ItemStack> contents) {
        allowance.clear();
        contents.stream().filter(stack -> !stack.isEmpty()).map(ItemStack::copy).forEach(allowance::add);
    }

    public boolean active() {
        return !allowance.isEmpty();
    }

    public List<ItemStack> snapshot() {
        return List.copyOf(allowance);
    }

    public void save(CompoundTag data, DynamicOps<Tag> ops) {
        if (active()) STACKS.encodeStart(ops, allowance).result().ifPresent(tag -> data.put(SNAPSHOT, tag));
    }

    public void load(CompoundTag data, DynamicOps<Tag> ops, boolean legacy, Supplier<List<ItemStack>> contents) {
        Tag snapshot = data.get(SNAPSHOT);
        generated(snapshot != null ? STACKS.parse(ops, snapshot).result().orElse(List.of())
                : legacy ? contents.get() : List.of());
    }

    public static boolean contains(List<Provenance> origins, List<ItemStack> contents) {
        Map<Item, List<ItemStack>> available = new IdentityHashMap<>();
        for (Provenance origin : origins) {
            for (ItemStack stack : origin.allowance) {
                available.computeIfAbsent(stack.getItem(), ignored -> new ArrayList<>()).add(stack.copy());
            }
        }
        for (ItemStack stack : contents) {
            if (stack.isEmpty()) continue;
            List<ItemStack> variants = available.get(stack.getItem());
            if (variants == null || spend(variants, stack, stack.getCount()) != 0) return false;
        }
        return true;
    }

    public static void packed(List<Provenance> origins, ItemStack stack) {
        // Quick packing spends the shared allowance even when the stack moved to another half.
        int remaining = stack.getCount();
        for (Provenance origin : origins) {
            remaining = spend(origin.allowance, stack, remaining);
            if (remaining == 0) return;
        }
    }

    private static int spend(List<ItemStack> allowed, ItemStack stack, int count) {
        var iterator = allowed.iterator();
        while (count > 0 && iterator.hasNext()) {
            ItemStack candidate = iterator.next();
            if (!StackData.sameVariant(stack, candidate)) continue;
            int matched = Math.min(count, candidate.getCount());
            candidate.shrink(matched);
            if (candidate.isEmpty()) iterator.remove();
            count -= matched;
        }
        return count;
    }
}
