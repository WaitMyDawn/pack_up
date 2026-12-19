package yagen.waitmydawn.pack_up.menu;

import yagen.waitmydawn.pack_up.network.SearchUpdate;
import yagen.waitmydawn.pack_up.storage.Pages;
import yagen.waitmydawn.pack_up.storage.StackData;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.LinkedHashSet;
import java.util.List;

final class LootSearchSync {
    private final BitSet dirty = new BitSet();
    private int total = -1;
    private int nextPage;
    private int lastTick = Integer.MIN_VALUE;

    void markChanged(int page) {
        if (page >= 0 && page < nextPage) dirty.set(page);
    }

    SearchUpdate collect(int menuId, int tick, List<Pages.Page> pages) {
        if (tick == lastTick) return null;
        boolean reset = total != pages.size();
        if (reset) {
            total = pages.size();
            nextPage = 0;
            dirty.clear();
        }
        if (!reset && nextPage == total && dirty.isEmpty()) return null;
        lastTick = tick;
        List<SearchUpdate.Page> batch = new ArrayList<>(SearchUpdate.BATCH_SIZE);
        // Leave room for unread pages even if previously indexed pages keep changing.
        for (int i = dirty.nextSetBit(0); i >= 0 && batch.size() < SearchUpdate.BATCH_SIZE / 2; i = dirty.nextSetBit(i + 1)) {
            batch.add(describe(i, pages.get(i)));
            dirty.clear(i);
        }
        while (nextPage < total && batch.size() < SearchUpdate.BATCH_SIZE) {
            batch.add(describe(nextPage, pages.get(nextPage)));
            nextPage++;
        }
        return new SearchUpdate(menuId, reset, nextPage == total, batch);
    }

    private static SearchUpdate.Page describe(int index, Pages.Page page) {
        var entries = new LinkedHashSet<SearchUpdate.Entry>();
        for (var stack : page.items()) {
            if (stack.isEmpty()) continue;
            String id = LootSort.itemId(stack);
            entries.add(new SearchUpdate.Entry(id.substring(0, Math.min(id.length(), SearchUpdate.MAX_ID_LENGTH)),
                    StackData.encodeSearchName(stack.getHoverName())));
        }
        return new SearchUpdate.Page(index, List.copyOf(entries));
    }
}
