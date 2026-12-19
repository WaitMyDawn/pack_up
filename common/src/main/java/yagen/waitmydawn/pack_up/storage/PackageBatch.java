package yagen.waitmydawn.pack_up.storage;


import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.item.ItemStack;
import yagen.waitmydawn.pack_up.Platform;

import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.List;

public final class PackageBatch {
    // Several packages can be synchronized together with the visible slots in one menu update.
    private static final int MAX_BYTES = 192 * 1024;

    private PackageBatch() {}

    public record Bundle(ItemStack item, int pages) {}

    public static List<Bundle> prepare(List<Pages.Page> pages, RegistryAccess registries) {
        return prepare(pages, registries, Integer.MAX_VALUE);
    }

    public static ItemStack prepareSingle(List<Pages.Page> pages, RegistryAccess registries) {
        List<Bundle> bundles = prepare(pages, registries, 1);
        return bundles.isEmpty() ? ItemStack.EMPTY : bundles.get(0).item();
    }

    private static List<Bundle> prepare(List<Pages.Page> pages, RegistryAccess registries, int maxBundles) {
        List<Bundle> bundles = new ArrayList<>();
        ListTag items = new ListTag();
        int bytes = 32;
        for (var page : pages) {
            if (page.isEmpty()) continue;
            TagSize counter = new TagSize();
            CompoundTag encoded = StackData.writePages(List.of(page), registries);
            try {
                NbtIo.write(encoded, new DataOutputStream(counter));
            } catch (IOException failure) {
                throw new IllegalStateException(failure);
            }
            if (counter.bytes + 32 > MAX_BYTES) return List.of();
            if (!items.isEmpty() && bytes + counter.bytes > MAX_BYTES) {
                if (bundles.size() + 1 >= maxBundles) return List.of();
                bundles.add(bundle(items));
                items = new ListTag();
                bytes = 32;
            }
            items.add(Platform.TAGS.list(encoded, "Pages").get(0));
            bytes += counter.bytes;
        }
        if (!items.isEmpty()) bundles.add(bundle(items));
        return bundles;
    }

    private static Bundle bundle(ListTag items) {
        CompoundTag root = new CompoundTag();
        root.put("Pages", items);
        return new Bundle(LootPackage.create(root), items.size());
    }

    private static final class TagSize extends OutputStream {
        private int bytes;

        @Override
        public void write(int value) {
            bytes++;
        }

        @Override
        public void write(byte[] data, int offset, int length) {
            bytes += length;
        }
    }
}
