package yagen.waitmydawn.pack_up.storage;


import net.minecraft.network.chat.Component;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import net.minecraft.world.item.ItemStack;
import yagen.waitmydawn.pack_up.Platform;
import yagen.waitmydawn.pack_up.network.SearchUpdate;

import java.util.ArrayList;
import java.util.List;

public final class StackData {
    public static void name(ItemStack stack, String name) {
        if (name.isEmpty()) stack.resetHoverName();
        else stack.setHoverName(net.minecraft.network.chat.Component.literal(name));
    }

    private StackData() {}

    public static String encodeSearchName(Component name) {
        String json = Component.Serializer.toJson(name);
        if (!json.isEmpty() && json.length() <= SearchUpdate.MAX_NAME_LENGTH) return json;
        String text = name.getString();
        return "!" + text.substring(0, Math.min(text.length(), SearchUpdate.MAX_NAME_LENGTH - 1));
    }

    public static String decodeSearchName(String value) {
        if (value.startsWith("!")) return value.substring(1);
        return Component.Serializer.fromJson(value).getString();
    }

    public static boolean sameVariant(ItemStack first, ItemStack second) {
        return ItemStack.isSameItemSameTags(first, second);
    }

    public static CompoundTag readBag(ItemStack bag) {
        CompoundTag tag = bag.getTag();
        if (tag == null) return new CompoundTag();
        if (tag.contains("PackUpPages")) return Platform.TAGS.compound(tag, "PackUpPages");
        return tag;
    }

    static LootPackage.Summary summarizeBag(ItemStack bag) {
        return LootPackage.summarize(readBag(bag), "Count", 0);
    }

    public static void writeBag(ItemStack bag, CompoundTag data) {
        bag.getOrCreateTag().put("PackUpPages", data);
    }

    public static CompoundTag writeStorage(Pages storage, RegistryAccess registries) {
        return writePages(storage.entries(), true);
    }

    public static CompoundTag writePages(List<Pages.Page> pages, RegistryAccess registries) {
        return writePages(pages, false);
    }

    private static CompoundTag writePages(List<Pages.Page> pages, boolean includeAllowance) {
        CompoundTag root = new CompoundTag();
        ListTag encodedPages = new ListTag();
        for (Pages.Page page : pages) {
            ListTag encodedItems = new ListTag();
            for (int slot = 0; slot < Pages.SIZE; slot++) {
                ItemStack stack = page.items().get(slot);
                if (stack.isEmpty()) continue;
                CompoundTag item = stack.save(new CompoundTag());
                item.putInt("Slot", slot);
                encodedItems.add(item);
            }
            CompoundTag encodedPage = new CompoundTag();
            encodedPage.put("Items", encodedItems);
            encodedPage.putInt("Size", Pages.SIZE);
            if (includeAllowance && page.needsSavedAllowance()) {
                ListTag originals = new ListTag();
                for (ItemStack stack : page.allowance()) originals.add(stack.save(new CompoundTag()));
                encodedPage.put(Pages.ALLOWANCE_KEY, originals);
            }
            encodedPages.add(encodedPage);
        }
        root.put("Pages", encodedPages);
        return root;
    }

    public static Pages readPages(CompoundTag data, RegistryAccess registries) {
        return readPages(data, registries, false);
    }

    static Pages readPages(CompoundTag data, RegistryAccess registries, boolean strict) {
        return readPages(data, registries, strict, !strict);
    }

    static Pages readPages(CompoundTag data, RegistryAccess registries, boolean strict, boolean keepAllowance) {
        Pages pages = new Pages();
        for (Tag pageTag : Platform.TAGS.list(data, "Pages")) {
            if (!(pageTag instanceof CompoundTag page)) continue;
            var decoded = Pages.emptyPage();
            for (Tag itemTag : Platform.TAGS.list(page, "Items")) {
                if (!(itemTag instanceof CompoundTag item)) continue;
                int slot = Platform.TAGS.number(item, "Slot", -1);
                if (slot >= 0 && slot < Pages.SIZE) {
                    ItemStack stack = ItemStack.of(item);
                    if (stack.isEmpty() && strict) return new Pages();
                    decoded.set(slot, stack);
                }
            }
            if (!keepAllowance) {
                pages.add(decoded, List.of());
            } else if (page.contains(Pages.ALLOWANCE_KEY, Tag.TAG_LIST)) {
                List<ItemStack> originals = new ArrayList<>();
                for (Tag entry : Platform.TAGS.list(page, Pages.ALLOWANCE_KEY)) {
                    if (entry instanceof CompoundTag item) originals.add(ItemStack.of(item));
                }
                pages.add(decoded, originals);
            } else {
                pages.add(decoded);
            }
        }
        return pages;
    }
}
