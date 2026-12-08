package yagen.waitmydawn.pack_up.network;

import net.minecraft.network.FriendlyByteBuf;
import yagen.waitmydawn.pack_up.menu.LootSort;

import java.util.ArrayList;
import java.util.List;

public record ClientAction(int menuId, int button, List<String> favorites) {
    public static final int INPUT = Integer.MIN_VALUE;
    public static final int MAX_FAVORITES = 1024;
    public static final int MAX_FAVORITE_ID = 256;
    public static final int FAVORITE_ID_BUDGET = 24000;

    public ClientAction(int menuId, int button) {
        this(menuId, button, List.of());
    }

    public ClientAction {
        favorites = List.copyOf(favorites);
    }

    public static ClientAction read(FriendlyByteBuf buffer) {
        int menu = buffer.readInt();
        int button = buffer.readInt();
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
        if (!usesFavorites(button)) return;
        buffer.writeVarInt(favorites.size());
        for (String id : favorites) buffer.writeUtf(id, MAX_FAVORITE_ID);
    }

    private static boolean usesFavorites(int command) {
        LootSort mode = LootSort.fromCommand(command);
        return mode != null && mode.favoritesFirst();
    }
}
