package yagen.waitmydawn.pack_up.storage;


import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.item.component.CustomData;
import yagen.waitmydawn.pack_up.Platform;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class StackData {
    // Tooltip rendering can revisit the same immutable component every frame. Replacing bag data changes its identity.
    private static volatile CachedSummary lastSummary;

    private StackData() {}

    public static boolean sameVariant(ItemStack first, ItemStack second) {
        return ItemStack.isSameItemSameComponents(first, second);
    }

    public static CompoundTag readBag(ItemStack bag) {
        return bag.getOrDefault(Platform.pageData(), CustomData.EMPTY).copyTag();
    }

    static LootPackage.Summary summarizeBag(ItemStack bag) {
        CustomData data = bag.getOrDefault(Platform.pageData(), CustomData.EMPTY);
        CachedSummary cached = lastSummary;
        if (cached != null && cached.data() == data) return cached.summary();
        var summary = LootPackage.summarize(data.copyTag(), "count", 1);
        lastSummary = new CachedSummary(data, summary);
        return summary;
    }

    private record CachedSummary(CustomData data, LootPackage.Summary summary) {}

    public static void writeBag(ItemStack bag, CompoundTag data) {
        bag.set(Platform.pageData(), CustomData.of(data));
    }

    public static CompoundTag writePages(List<NonNullList<ItemStack>> pages, RegistryAccess registries) {
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        CompoundTag root = new CompoundTag();
        ListTag encodedPages = new ListTag();
        for (List<ItemStack> page : pages) {
            ListTag encodedItems = new ListTag();
            for (int slot = 0; slot < page.size(); slot++) {
                ItemStack stack = page.get(slot);
                if (stack.isEmpty()) continue;
                CompoundTag item = (CompoundTag) ItemStack.CODEC.encodeStart(ops, stack).getOrThrow();
                item.putInt("Slot", slot);
                encodedItems.add(item);
            }
            CompoundTag encodedPage = new CompoundTag();
            encodedPage.put("Items", encodedItems);
            encodedPage.putInt("Size", Pages.SIZE);
            encodedPages.add(encodedPage);
        }
        root.put("Pages", encodedPages);
        return root;
    }

    public static Pages readPages(CompoundTag data, RegistryAccess registries) {
        return readPages(data, registries, false);
    }

    static Pages readPages(CompoundTag data, RegistryAccess registries, boolean strict) {
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        Pages pages = new Pages();
        for (Tag pageTag : Platform.TAGS.list(data, "Pages")) {
            if (!(pageTag instanceof CompoundTag page)) continue;
            var decoded = Pages.emptyPage();
            for (Tag itemTag : Platform.TAGS.list(page, "Items")) {
                if (!(itemTag instanceof CompoundTag item)) continue;
                int slot = Platform.TAGS.number(item, "Slot", -1);
                if (slot >= 0 && slot < Pages.SIZE) {
                    var stack = ItemStack.CODEC.parse(ops, item).result();
                    if (stack.isEmpty() && strict) return new Pages();
                    decoded.set(slot, stack.orElse(ItemStack.EMPTY));
                }
            }
            pages.add(decoded);
        }
        return pages;
    }
}
