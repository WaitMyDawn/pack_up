package yagen.waitmydawn.pack_up.storage;


import com.mojang.serialization.Codec;
import net.minecraft.network.chat.ComponentSerialization;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.CustomData;
import yagen.waitmydawn.pack_up.Platform;
import yagen.waitmydawn.pack_up.network.SearchUpdate;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class StackData {
    public static void name(ItemStack stack, String name) {
        if (name.isEmpty()) stack.remove(DataComponents.CUSTOM_NAME);
        else stack.set(DataComponents.CUSTOM_NAME, Component.literal(name));
    }

    private static final Codec<List<ItemStack>> STACKS = ItemStack.CODEC.listOf();
    // Tooltip rendering can revisit the same immutable component every frame. Replacing bag data changes its identity.
    private static volatile CachedSummary lastSummary;

    private StackData() {}

    public static String encodeSearchName(Component name) {
        String json = ComponentSerialization.CODEC.encodeStart(JsonOps.INSTANCE, name).result()
                .map(Object::toString).orElse("");
        if (!json.isEmpty() && json.length() <= SearchUpdate.MAX_NAME_LENGTH) return json;
        String text = name.getString();
        return "!" + text.substring(0, Math.min(text.length(), SearchUpdate.MAX_NAME_LENGTH - 1));
    }

    public static String decodeSearchName(String value) {
        if (value.startsWith("!")) return value.substring(1);
        return ComponentSerialization.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(value)).result()
                .map(Component::getString).orElse("");
    }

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

    public static CompoundTag writeStorage(Pages storage, RegistryAccess registries) {
        return writePages(storage.entries(), registries, true);
    }

    public static CompoundTag writePages(List<Pages.Page> pages, RegistryAccess registries) {
        return writePages(pages, registries, false);
    }

    private static CompoundTag writePages(List<Pages.Page> pages, RegistryAccess registries, boolean includeAllowance) {
        var ops = registries.createSerializationContext(NbtOps.INSTANCE);
        CompoundTag root = new CompoundTag();
        ListTag encodedPages = new ListTag();
        for (Pages.Page page : pages) {
            ListTag encodedItems = new ListTag();
            for (int slot = 0; slot < Pages.SIZE; slot++) {
                ItemStack stack = page.items().get(slot);
                if (stack.isEmpty()) continue;
                CompoundTag item = (CompoundTag) ItemStack.CODEC.encodeStart(ops, stack).getOrThrow();
                item.putInt("Slot", slot);
                encodedItems.add(item);
            }
            CompoundTag encodedPage = new CompoundTag();
            encodedPage.put("Items", encodedItems);
            encodedPage.putInt("Size", Pages.SIZE);
            if (includeAllowance && page.needsSavedAllowance()) {
                encodedPage.put(Pages.ALLOWANCE_KEY, STACKS.encodeStart(ops, page.allowance()).getOrThrow());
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
            if (!keepAllowance) {
                pages.add(decoded, List.of());
                continue;
            }
            Tag allowance = page.get(Pages.ALLOWANCE_KEY);
            pages.add(decoded, allowance == null ? decoded : STACKS.parse(ops, allowance).result().orElse(decoded));
        }
        return pages;
    }
}
