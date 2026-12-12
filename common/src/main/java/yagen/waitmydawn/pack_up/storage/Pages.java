package yagen.waitmydawn.pack_up.storage;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class Pages {
    public static final int SIZE = 27;

    static final String ALLOWANCE_KEY = "Allowance";

    private final List<Page> pages = new ArrayList<>();

    public static NonNullList<ItemStack> emptyPage() {
        return NonNullList.withSize(SIZE, ItemStack.EMPTY);
    }

    public static boolean isEmpty(List<ItemStack> page) {
        return page.stream().allMatch(ItemStack::isEmpty);
    }

    public List<Page> entries() {
        return pages;
    }

    public void add(NonNullList<ItemStack> items) {
        add(items, items);
    }

    void add(NonNullList<ItemStack> items, List<ItemStack> allowance) {
        if (!isEmpty(items) || !isEmpty(allowance)) {
            pages.add(new Page(items, allowance));
        }
    }

    public static final class Page {
        private final NonNullList<ItemStack> items;
        private final List<ItemStack> allowance;

        private Page(NonNullList<ItemStack> items, List<ItemStack> allowance) {
            this.items = items;
            this.allowance = allowance.stream()
                    .filter(stack -> !stack.isEmpty())
                    .map(ItemStack::copy)
                    .toList();
        }

        public NonNullList<ItemStack> items() {
            return items;
        }

        List<ItemStack> allowance() {
            return allowance;
        }

        boolean needsSavedAllowance() {
            // On load, an omitted allowance uses the visible stacks. Ignore empty slots in this fast path.
            int index = 0;
            for (ItemStack stack : items) {
                if (stack.isEmpty()) continue;
                if (index == allowance.size()) return true;
                ItemStack original = allowance.get(index++);
                if (original.getCount() != stack.getCount() || !StackData.sameVariant(original, stack)) return true;
            }
            return index != allowance.size();
        }

        public boolean isEmpty() {
            return Pages.isEmpty(items);
        }

        public long remaining(ItemStack stack) {
            // The allowance is independent of slot order and the way a variant is split into stacks.
            long remaining = 0;
            for (ItemStack original : allowance) {
                if (StackData.sameVariant(original, stack)) remaining += original.getCount();
            }
            if (remaining == 0) return 0;
            for (ItemStack present : items) {
                if (!present.isEmpty() && StackData.sameVariant(present, stack)) remaining -= present.getCount();
            }
            return Math.max(0, remaining);
        }
    }
}
