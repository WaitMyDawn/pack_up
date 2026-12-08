package yagen.waitmydawn.pack_up.storage;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class Pages {
    public static final int SIZE = 27;

    private final List<NonNullList<ItemStack>> pages = new ArrayList<>();

    public static NonNullList<ItemStack> emptyPage() {
        return NonNullList.withSize(SIZE, ItemStack.EMPTY);
    }

    public static boolean isEmpty(List<ItemStack> page) {
        return page.stream().allMatch(ItemStack::isEmpty);
    }

    public List<NonNullList<ItemStack>> entries() {
        return pages;
    }

    public void add(NonNullList<ItemStack> page) {
        if (!isEmpty(page)) pages.add(page);
    }
}
