package yagen.waitmydawn.pack_up.menu;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import yagen.waitmydawn.pack_up.storage.Pages;
import yagen.waitmydawn.pack_up.storage.StackData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public enum LootSort {
    REGISTRY(false, false),
    COUNT(true, false),
    JEI_REGISTRY(false, true),
    JEI_COUNT(true, true);

    private static final int FIRST_COMMAND = -64;
    private static final LootSort[] MODES = values();
    private final boolean byCount;
    private final boolean favoritesFirst;

    LootSort(boolean byCount, boolean favoritesFirst) {
        this.byCount = byCount;
        this.favoritesFirst = favoritesFirst;
    }

    public boolean byCount() {
        return byCount;
    }

    public boolean favoritesFirst() {
        return favoritesFirst;
    }

    public LootSort next(boolean hasJei) {
        int count = hasJei ? MODES.length : 2;
        return MODES[(ordinal() + 1) % count];
    }

    public int command(boolean all) {
        return FIRST_COMMAND - 2 * ordinal() - (all ? 1 : 0);
    }

    public static LootSort fromCommand(int button) {
        if (button > FIRST_COMMAND || button < FIRST_COMMAND - 2 * MODES.length + 1) return null;
        return MODES[(FIRST_COMMAND - button) / 2];
    }

    public static boolean allPages(int button) {
        return (button & 1) != 0;
    }

    public static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    void apply(List<Pages.Page> pages, int currentPage, boolean all, Set<String> favorites, int slotLimit) {
        if (pages.isEmpty()) return;
        Comparator<Entry> order = Comparator.comparing(Entry::favorite).reversed();
        if (byCount) order = order.thenComparing(Comparator.comparingInt((Entry entry) -> entry.stack().getCount()).reversed());
        order = order.thenComparing(Entry::id);

        for (var page : all ? pages : List.of(pages.get(currentPage))) {
            sortPage(page.items(), order, favorites, slotLimit);
        }
    }

    private void sortPage(List<ItemStack> page, Comparator<Entry> order, Set<String> favorites, int slotLimit) {
        List<Entry> sorted = new ArrayList<>(page.size());
        for (ItemStack original : page) {
            if (original.isEmpty()) continue;
            ItemStack stack = original.copy();
            if (stack.isStackable()) mergeInto(sorted, stack, slotLimit);
            if (stack.isEmpty()) continue;
            String id = itemId(stack);
            sorted.add(new Entry(stack, id, favoritesFirst && favorites.contains(id)));
        }

        sorted.sort(order);
        for (int slot = 0; slot < page.size(); slot++) {
            page.set(slot, slot < sorted.size() ? sorted.get(slot).stack() : ItemStack.EMPTY);
        }
    }

    private static void mergeInto(List<Entry> entries, ItemStack source, int slotLimit) {
        for (Entry entry : entries) {
            ItemStack target = entry.stack();
            int room = Math.min(slotLimit, target.getMaxStackSize()) - target.getCount();
            if (room <= 0 || !StackData.sameVariant(target, source)) continue;
            int moved = Math.min(room, source.getCount());
            target.grow(moved);
            source.shrink(moved);
            if (source.isEmpty()) return;
        }
    }

    private record Entry(ItemStack stack, String id, boolean favorite) {}
}
