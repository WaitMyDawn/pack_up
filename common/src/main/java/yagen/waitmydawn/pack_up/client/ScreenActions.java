package yagen.waitmydawn.pack_up.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import yagen.waitmydawn.pack_up.Platform;
import yagen.waitmydawn.pack_up.menu.LootMenu;
import yagen.waitmydawn.pack_up.menu.LootSort;
import yagen.waitmydawn.pack_up.network.ClientAction;

import java.util.List;
import java.util.Locale;

final class ScreenActions {
    private static LootSort sort = LootSort.REGISTRY;

    private ScreenActions() {}

    static MutableComponent label(String key) {
        return Component.translatable("menu.pack_up." + key);
    }

    static void send(LootMenu menu, int button) {
        Platform.send(new ClientAction(menu.containerId, button));
    }

    static String packageHint(LootMenu menu) {
        if (menu.selectionInventoryFull()) return "package_selection_full";
        if (menu.selectionFailed()) return "package_selection_failed";
        return menu.selectingPages() ? "package_selection" : "package_controls";
    }

    static LootSort sortMode() {
        return sort;
    }

    static void cycleSort() {
        sort = sort.next(JeiBookmarks.available());
    }

    static MutableComponent sortLabel() {
        return label("sort_" + sort.name().toLowerCase(Locale.ROOT));
    }

    static void sort(LootMenu menu, boolean all) {
        if (menu.total() == 0) return;
        var favorites = sort.favoritesFirst() ? JeiBookmarks.itemIds() : List.<String>of();
        Platform.send(new ClientAction(menu.containerId, sort.command(all), favorites));
    }

    static void jump(LootMenu menu, String value) {
        try {
            int page = Integer.parseInt(value);
            if (page > 0 && page <= menu.total()) send(menu, page - 1);
        } catch (NumberFormatException ignored) {
            // An empty, incomplete or out-of-range field does not change the selected page.
        }
    }
}
