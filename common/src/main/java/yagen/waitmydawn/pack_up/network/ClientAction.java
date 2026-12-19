package yagen.waitmydawn.pack_up.network;

import net.minecraft.network.FriendlyByteBuf;
import yagen.waitmydawn.pack_up.menu.LootSort;

import java.util.ArrayList;
import java.util.List;

public record ClientAction(int menuId, int button, List<String> favorites, String name, ReturnQuery query) {
    public static final int INPUT = Integer.MIN_VALUE;
    public static final int DIRECT_CAPTURE = INPUT + 1;
    public static final int RENAME = INPUT + 2;
    public static final int RETURN_PREVIEW = INPUT + 3;
    public static final int SEARCH_OPEN = INPUT + 4;
    public static final int SEARCH_CLOSE = INPUT + 5;
    public static final int MAX_NAME_LENGTH = 64;
    public static final int MAX_FAVORITES = 1024;
    public static final int MAX_FAVORITE_ID = 256;
    public static final int FAVORITE_ID_BUDGET = 24000;

    public ClientAction(int menuId, int button) {
        this(menuId, button, List.of());
    }

    public ClientAction(int menuId, int button, List<String> favorites) {
        this(menuId, button, favorites, "", null);
    }

    public static ClientAction rename(int menuId, String name) {
        return new ClientAction(menuId, RENAME, List.of(), name, null);
    }

    public static ClientAction preview(int menuId, ReturnQuery query) {
        return new ClientAction(menuId, RETURN_PREVIEW, List.of(), "", query);
    }

    public record ReturnQuery(int sequence, int page, int source, int target) {
        public static final int CURSOR = -1;
        public static final int OFF = -2;
    }

    public ClientAction {
        favorites = List.copyOf(favorites);
    }

    public static ClientAction read(FriendlyByteBuf buffer) {
        int menu = buffer.readInt();
        int button = buffer.readInt();
        if (button == RENAME) return rename(menu, buffer.readUtf(MAX_NAME_LENGTH));
        if (button == RETURN_PREVIEW) return preview(menu,
                new ReturnQuery(buffer.readVarInt(), buffer.readVarInt(), buffer.readByte(), buffer.readByte()));
        if (!usesFavorites(button)) return new ClientAction(menu, button);
        int count = buffer.readVarInt();
        if (count < 0 || count > MAX_FAVORITES) throw new IllegalArgumentException("Invalid bookmark count");
        List<String> favorites = new ArrayList<>(count);
        int remaining = FAVORITE_ID_BUDGET;
        for (int i = 0; i < count; i++) {
            int before = buffer.readerIndex();
            favorites.add(buffer.readUtf(MAX_FAVORITE_ID));
            remaining -= buffer.readerIndex() - before;
            if (remaining < 0) throw new IllegalArgumentException("Bookmark data exceeds its packet budget");
        }
        return new ClientAction(menu, button, favorites);
    }

    public void write(FriendlyByteBuf buffer) {
        buffer.writeInt(menuId);
        buffer.writeInt(button);
        if (button == RENAME) {
            buffer.writeUtf(name, MAX_NAME_LENGTH);
            return;
        }
        if (button == RETURN_PREVIEW) {
            buffer.writeVarInt(query.sequence());
            buffer.writeVarInt(query.page());
            buffer.writeByte(query.source());
            buffer.writeByte(query.target());
            return;
        }
        if (!usesFavorites(button)) return;
        buffer.writeVarInt(favorites.size());
        for (String id : favorites) buffer.writeUtf(id, MAX_FAVORITE_ID);
    }

    private static boolean usesFavorites(int command) {
        LootSort mode = LootSort.fromCommand(command);
        return mode != null && mode.favoritesFirst();
    }
}
